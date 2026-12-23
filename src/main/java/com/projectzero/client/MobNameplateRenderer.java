package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.network.SyncNotesPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * System nameplates over ranked monsters, replacing the vanilla {@code [C · Lv 34] Zombie} name tag.
 *
 * <p>Layout, from the top: a threat chevron that bobs over the head (colored by the mob's level against
 * yours), then a slanted navy plate with a rank diamond on its left. The plate holds the name and level,
 * a segmented HP bar with a white "damage ghost" that drains after a hit, and a small line with the
 * creature kind (from your Hunter's Notes, "UNRECORDED" until you have studied it) and the HP numbers.
 * Bosses get a gold rim, a BOSS chip and a bigger plate. Plates fade out between 18 and 24 blocks.
 *
 * <p>The idea of a floating marker and bar above enemies is common to action RPGs; the shapes, colors
 * and layout here are Project Zero's own System look (system-ui-style skill).
 *
 * <p>The server still writes the name as {@code [Rank · Lv N] Type} (see {@code MobScaling}); the client
 * parses it, so no extra sync is needed and chat/death messages keep the readable form.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MobNameplateRenderer {
    private MobNameplateRenderer() {}

    private static final Pattern TAG = Pattern.compile("^\\[([EDCBAS]) · (BOSS · )?Lv (\\d+)\\] (.+)$");

    private static final float SCALE = 0.02F;
    private static final float FADE_START = 18F, MAX_DIST = 24F;

    private static final int PANEL = 0xD00A1220;
    private static final int PANEL_EDGE = 0xFF3FD0FF;
    private static final int BOSS_EDGE = 0xFFFFC94D;
    private static final int BAR_BG = 0xFF1A2A3A;
    private static final int GHOST = 0xD0FFFFFF;
    private static final int TICK = 0x900A1220;
    private static final int LABEL = 0xFF7FE8FF;
    private static final int VALUE = 0xFFFFFFFF;
    private static final int MUTED = 0xFF8090A0;
    private static final int HP_HIGH = 0xFF3FD0FF;
    private static final int HP_MID = 0xFFFFD34D;
    private static final int HP_LOW = 0xFFFF4D4D;

    private record Parsed(String raw, GateRank rank, boolean boss, int level, String name) {}

    /** Last parse per entity id, redone only when the name text changes. */
    private static final Map<Integer, Parsed> PARSED = new HashMap<>();
    /** Toggled by the nameplate key (H by default). Hidden plates also keep the vanilla tag off. */
    private static boolean shown = true;

    public static void toggle() {
        shown = !shown;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal("[System] ").withStyle(net.minecraft.ChatFormatting.AQUA)
                    .append(Component.literal(shown ? "Enemy nameplates shown." : "Enemy nameplates hidden.")
                            .withStyle(net.minecraft.ChatFormatting.WHITE)), true);
        }
    }
    private static final Map<Integer, Ghost> GHOST_STATE = new HashMap<>();

    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {
        if (!(event.getEntity() instanceof LivingEntity mob) || mob instanceof Player) return;
        Component custom = mob.getCustomName();
        Parsed p;
        if (custom != null) {
            p = parse(mob.getId(), custom.getString());
            if (p == null) return;
        } else if (mob instanceof net.minecraft.world.entity.monster.Enemy) {
            // Unranked hostiles (vanilla mobs and anything the server never gave a rank) still get the plate,
            // with a blank diamond and no level, so every enemy shows its name and HP (owner, 2026-12-21:
            // "nameplates arent visible").
            p = unranked(mob);
        } else {
            return;
        }

        // A figure on a screen or a body on the floor is drawn from a stand-in that is not in the world.
        if (mob.level().getEntity(mob.getId()) != mob) {
            event.setResult(Event.Result.DENY);
            return;
        }
        // The Umbral Monarch's shades are nobody's enemies: only their own name, when they show one.
        if (com.projectzero.den.shade.Shades.wearsShadow(mob.getId())) return;

        // Ours replaces the vanilla tag from here on, whether or not it is drawn this frame.
        event.setResult(Event.Result.DENY);

        Minecraft mc = Minecraft.getInstance();
        if (!shown || mc.player == null || mc.options.hideGui || mob.isInvisibleTo(mc.player)) return;
        // Not over your own mount or pets: riding a wyvern put the plate right in your face.
        if (mob.hasPassenger(mc.player) || mob instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame()) return;
        // Wyverns are Monsters that implement OwnableEntity: a tamed one keeps its gate name, so check the owner too.
        if (mob instanceof net.minecraft.world.entity.OwnableEntity o && o.getOwnerUUID() != null) return;
        double dist = Math.sqrt(mc.getEntityRenderDispatcher().distanceToSqr(mob));
        float distScale = Math.max(1.0F, anchorHeight(mob) / 3.0F);
        float fadeStart = FADE_START * distScale;
        float maxDist = MAX_DIST * distScale;
        float alpha = 1F - Mth.clamp((float) (dist - fadeStart) / (maxDist - fadeStart), 0F, 1F);
        if (mob.deathTime > 0) alpha *= 1F - Mth.clamp(mob.deathTime / 8F, 0F, 1F);
        if (alpha < 0.05F) return;

        draw(mc, mob, p, event.getPoseStack(), event.getMultiBufferSource(), event.getPartialTick(), alpha);
    }

    private static Parsed unranked(LivingEntity mob) {
        String raw = "?" + mob.getType().getDescriptionId();
        Parsed cached = PARSED.get(mob.getId());
        if (cached != null && cached.raw.equals(raw)) return cached;
        Parsed p = new Parsed(raw, null, false, 0, mob.getType().getDescription().getString());
        if (PARSED.size() > 512) PARSED.clear();
        PARSED.put(mob.getId(), p);
        return p;
    }

    private static Parsed parse(int id, String raw) {
        Parsed cached = PARSED.get(id);
        if (cached != null && cached.raw.equals(raw)) return cached;
        Matcher m = TAG.matcher(raw);
        Parsed p = null;
        if (m.matches()) {
            GateRank rank = GateRank.byName(m.group(1));
            if (rank != null) p = new Parsed(raw, rank, m.group(2) != null, Integer.parseInt(m.group(3)), m.group(4));
        }
        if (PARSED.size() > 512) PARSED.clear();
        PARSED.put(id, p);
        return p;
    }

    // ------------------------------------------------------------------ drawing

    private static void draw(Minecraft mc, LivingEntity mob, Parsed p, PoseStack pose, MultiBufferSource buffers,
                             float partialTick, float alpha) {
        Font font = mc.font;
        boolean targeted = mc.crosshairPickEntity == mob;
        float time = (mob.tickCount + partialTick);
        int light = LightTexture.FULL_BRIGHT;

        String name = font.plainSubstrByWidth(p.name.toUpperCase(), 96);
        String lv = p.rank == null ? "" : "LV " + p.level;
        int threat = p.rank == null ? MUTED : threatColor(p.level - ClientStatsCache.get().level());
        int edge = p.boss ? BOSS_EDGE : PANEL_EDGE;

        // Plate size in plate units (1 unit = SCALE blocks before the boss/target scale).
        int inner = Math.max(64, font.width(name) + 8 + font.width(lv));
        float px0 = 0, px1 = inner + 14; // panel, right of the rank diamond
        float total = 18 + px1;
        float ox = -total / 2F; // left edge of the whole plate
        float py0 = -30, py1 = 0;

        pose.pushPose();
        pose.translate(0, anchorHeight(mob) + 0.45F, 0);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        float s = SCALE * (p.boss ? 1.35F : 1F) * (targeted ? 1.08F : 1F);
        pose.scale(s, -s, s);
        Matrix4f m = pose.last().pose();
        MultiBufferSource vc = buffers;

        // --- threat chevron over the plate, bobbing gently
        float bob = Mth.sin(time * 0.15F) * 1.5F;
        float cy = py0 - 9 + bob;
        int chev = fade(threat, alpha);
        quad(vc, m, -6, cy - 4, -4, cy - 4, 0.5F, cy + 2, -0.5F, cy + 2, 0.6F, chev, light);
        quad(vc, m, 4, cy - 4, 6, cy - 4, 0.5F, cy + 2, -0.5F, cy + 2, 0.6F, chev, light);
        quad(vc, m, -2, cy - 4, 2, cy - 4, 0, cy - 1, 0, cy - 1, 0.6F, fade(threat & 0x80FFFFFF, alpha), light);

        // --- panel: slanted left edge, clipped bottom-right corner, bright top rim
        float l = ox + 18 + px0, r = ox + 18 + px1;
        quad(vc, m, l + 5, py0, r, py0, r, py1 - 4, l, py1, 0.9F, fade(PANEL, alpha), light);
        quad(vc, m, r, py1 - 4, r - 4, py1, l, py1, l, py1, 0.9F, fade(PANEL, alpha), light);
        quad(vc, m, l + 5, py0 - 1, r, py0 - 1, r, py0, l + 5 - 0.2F, py0, 0.7F, fade(edge, alpha), light);
        quad(vc, m, l, py1, r - 4, py1, r - 4, py1 + 0.6F, l, py1 + 0.6F, 0.7F,
                fade(edge & 0x80FFFFFF, alpha), light);
        if (targeted) {
            // A faint second rim when you are looking right at it.
            quad(vc, m, l + 5, py0 - 2.5F, r + 1.5F, py0 - 2.5F, r + 1.5F, py0 - 2, l + 5, py0 - 2, 0.7F,
                    fade(edge & 0x70FFFFFF, alpha), light);
        }

        // --- rank diamond on the left, overlapping the panel's slant
        float dcx = ox + 12, dcy = (py0 + py1) / 2F, dr = 10;
        int rankColor = p.rank == null ? MUTED : p.rank.argb();
        diamond(vc, m, dcx, dcy, dr, 0.6F, fade(rankColor, alpha), light);
        diamond(vc, m, dcx, dcy, dr - 1.5F, 0.5F, fade(0xF0060C16, alpha), light);
        diamond(vc, m, dcx, dcy, dr - 3F, 0.4F, fade(rankColor & 0x30FFFFFF, alpha), light);

        // --- HP bar: background, ghost, fill, then 10% ticks
        float hp = mob.getMaxHealth() > 0 ? Mth.clamp(mob.getHealth() / mob.getMaxHealth(), 0F, 1F) : 0F;
        float ghost = ghost(mob.getId(), hp);
        float bx0 = l + 4, bx1 = r - 4, by0 = -16, by1 = -12;
        float bw = bx1 - bx0;
        quad(vc, m, bx0 + 1, by0, bx1 + 1, by0, bx1, by1, bx0, by1, 0.6F, fade(BAR_BG, alpha), light);
        if (ghost > hp) {
            quad(vc, m, bx0 + 1 + bw * hp, by0, bx0 + 1 + bw * ghost, by0, bx0 + bw * ghost, by1, bx0 + bw * hp, by1,
                    0.45F, fade(GHOST, alpha), light);
        }
        if (hp > 0) {
            int fill = hp > 0.5F ? HP_HIGH : hp > 0.25F ? HP_MID : HP_LOW;
            quad(vc, m, bx0 + 1, by0, bx0 + 1 + bw * hp, by0, bx0 + bw * hp, by1, bx0, by1, 0.3F,
                    fade(fill, alpha), light);
            quad(vc, m, bx0 + 1, by0, bx0 + 1 + bw * hp, by0, bx0 + 1 + bw * hp, by0 + 1, bx0 + 1, by0 + 1, 0.2F,
                    fade(0x80FFFFFF, alpha), light);
        }
        for (int i = 1; i < 10; i++) {
            float tx = bx0 + bw * i / 10F;
            quad(vc, m, tx + 0.6F, by0, tx + 1.2F, by0, tx + 0.6F, by1, tx, by1, 0.15F, fade(TICK, alpha), light);
        }

        // --- text
        String rankText = p.rank == null ? "?" : p.rank.name();
        textAt(font, rankText, dcx - font.width(rankText) / 2F + 0.5F, dcy - 3.5F, fade(rankColor, alpha),
                m, buffers, light, 1F, pose);
        textAt(font, name, l + 7, py0 + 4, fade(p.boss ? BOSS_EDGE : VALUE, alpha), m, buffers, light, 1F, pose);
        textAt(font, lv, r - 4 - font.width(lv), py0 + 4, fade(threat, alpha), m, buffers, light, 1F, pose);

        SyncNotesPacket.Entry note = note(mob);
        String kind = note != null ? note.kind().toUpperCase() : "UNRECORDED";
        String hpText = Math.round(mob.getHealth()) + " / " + Math.round(mob.getMaxHealth());
        float small = 0.6F;
        textAt(font, kind, l + 6, -9.5F, fade(note != null ? LABEL : MUTED, alpha), m, buffers, light, small, pose);
        textAt(font, hpText, r - 5 - font.width(hpText) * small, -9.5F, fade(MUTED, alpha), m, buffers, light,
                small, pose);

        if (p.boss) {
            // BOSS chip riding the top-right of the panel.
            float cw = font.width("BOSS") * small + 6, cx1 = r - 2, cx0 = cx1 - cw;
            quad(vc, m, cx0 + 2, py0 - 8, cx1 + 2, py0 - 8, cx1, py0 - 1, cx0, py0 - 1, 0.6F,
                    fade(BOSS_EDGE, alpha), light);
            textAt(font, "BOSS", cx0 + 3.5F, py0 - 6.5F, fade(0xFF2A1A00, alpha), m, buffers, light, small, pose);
        }

        pose.popPose();
    }

    /**
     * Height of the plate above the feet. Mobs whose model outgrows a capped hitbox (wyverns: the model
     * scales with growth, the hitbox stops at 4 blocks) widen their culling box instead, so use the
     * taller of the hitbox and 80% of the culling box, or the plate ends up inside the model.
     */
    private static float anchorHeight(LivingEntity mob) {
        float box = mob.getBbHeight();
        double cull = mob.getBoundingBoxForCulling().maxY - mob.getY();
        return (float) Math.max(box, cull * 0.8);
    }

    private static void textAt(Font font, String text, float x, float y, int color, Matrix4f base,
                               MultiBufferSource buffers, int light, float scale, PoseStack pose) {
        if (((color >>> 24) & 0xFF) < 8) return;
        if (scale == 1F) {
            font.drawInBatch(text, x, y, color, false, base, buffers, Font.DisplayMode.NORMAL, 0, light);
            return;
        }
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1F);
        font.drawInBatch(text, 0, 0, color, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, light);
        pose.popPose();
    }

    /** Level gap to color: well below you is gray, near you cyan, above you gold, far above you red. */
    private static int threatColor(int gap) {
        if (gap <= -8) return MUTED;
        if (gap < 4) return HP_HIGH;
        if (gap < 10) return HP_MID;
        return HP_LOW;
    }

    private static SyncNotesPacket.Entry note(LivingEntity mob) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        for (SyncNotesPacket.Entry e : ClientNotesCache.entries()) {
            if (e.entityId().equals(id)) return e;
        }
        return null;
    }

    /** Per-entity damage-ghost state. Times are longs: millis do not fit a float (that bug grew the ghost forever). */
    private static final class Ghost {
        float ghost, lastHp;
        long holdUntil, lastSeen;
    }

    /** White "damage ghost": holds for 0.4 s after a hit, then drains toward the real HP. */
    private static float ghost(int id, float hp) {
        long now = System.currentTimeMillis();
        Ghost st = GHOST_STATE.get(id);
        if (st == null || now - st.lastSeen > 5000) {
            st = new Ghost();
            st.ghost = hp;
            st.lastHp = hp;
            st.lastSeen = now;
            if (GHOST_STATE.size() > 256) GHOST_STATE.clear();
            GHOST_STATE.put(id, st);
        }
        float dt = Mth.clamp((now - st.lastSeen) / 1000F, 0F, 0.1F);
        if (hp < st.lastHp - 0.0001F) st.holdUntil = now + 400;
        if (now > st.holdUntil) st.ghost -= dt * 0.7F;
        st.ghost = Mth.clamp(Math.max(st.ghost, hp), 0F, 1F);
        st.lastHp = hp;
        st.lastSeen = now;
        return st.ghost;
    }

    private static void diamond(MultiBufferSource vc, Matrix4f m, float cx, float cy, float r, float z, int argb, int light) {
        quad(vc, m, cx, cy - r, cx + r, cy, cx, cy + r, cx - r, cy, z, argb, light);
    }

    /** One quad in both windings, so it shows whatever way the plate's scale flips it. */
    private static void quad(MultiBufferSource buffers, Matrix4f m, float x1, float y1, float x2, float y2,
                             float x3, float y3, float x4, float y4, float z, int argb, int light) {
        // Fetch the buffer for every quad: drawing text in between hands the shared buffer to the
        // text render type, and writing to a stale consumer corrupted vertices (the stray white streak).
        VertexConsumer vc = buffers.getBuffer(RenderType.textBackground());
        // Layers sit behind the text (which is at z 0): larger layer number = further back.
        z = -z;
        int a = (argb >>> 24) & 0xFF, r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        v(vc, m, x1, y1, z, r, g, b, a, light);
        v(vc, m, x2, y2, z, r, g, b, a, light);
        v(vc, m, x3, y3, z, r, g, b, a, light);
        v(vc, m, x4, y4, z, r, g, b, a, light);
        v(vc, m, x4, y4, z, r, g, b, a, light);
        v(vc, m, x3, y3, z, r, g, b, a, light);
        v(vc, m, x2, y2, z, r, g, b, a, light);
        v(vc, m, x1, y1, z, r, g, b, a, light);
    }

    private static void v(VertexConsumer vc, Matrix4f m, float x, float y, float z, int r, int g, int b, int a, int light) {
        vc.addVertex(m, x, y, z).setColor(r, g, b, a).setLight(light);
    }

    private static int fade(int argb, float k) {
        int a = Math.round(((argb >>> 24) & 0xFF) * k);
        return (a << 24) | (argb & 0xFFFFFF);
    }
}
