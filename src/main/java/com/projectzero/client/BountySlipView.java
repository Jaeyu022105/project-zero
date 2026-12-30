package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.association.HunterRank;
import com.projectzero.association.QuestService;
import com.projectzero.association.QuestTemplate;
import com.projectzero.association.board.BountyRules;
import com.projectzero.association.board.BountySlipItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws a held {@link BountySlipItem} face onto a 128x128 local-space paper quad in first person
 * (DESIGN-DOCUMENT.md §16c).
 * TODO(claude-art): paper face texture, header/rank badge, stamp mark, and target sketches under
 * {@code textures/gui/bounty/<target_path>.png}.
 */
public final class BountySlipView {
    private BountySlipView() {}

    // Placeholder paper palette (TODO(claude-art))
    private static final int PAPER_BG = 0xFFF2E6C9;
    private static final int PAPER_BORDER = 0xFF7D6648;
    private static final int FRAME_BG = 0xFFE5D4B0;
    private static final int FRAME_BORDER = 0xFF6B533B;
    private static final int INK_DARK = 0xFF231A12;
    private static final int INK_MUTED = 0xFF5D4D3D;
    private static final int INK_GOLD = 0xFF8A5B14;
    private static final int STAMP_RED = 0xFFB8322A;
    private static final int STAMP_CYAN = 0xFF278FB5;

    private static final Map<EntityType<?>, LivingEntity> PREVIEW_CACHE = new HashMap<>();
    private static Level previewCacheLevel = null;

    /**
     * Renders the bounty slip onto a 1x1 unit quad centered at (0, 0, 0) facing +Z toward the camera
     * (so X runs -0.5..+0.5 left-to-right and Y runs -0.5..+0.5 bottom-to-top).
     */
    public static void renderPaper(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;

        String questId = BountySlipItem.questId(stack);
        QuestTemplate q = questId == null ? null : QuestService.byId(questId);
        boolean stamped = BountySlipItem.isStamped(stack);

        pose.pushPose();
        // Map 128x128 top-left coordinates onto the [-0.5..0.5] x [-0.5..0.5] paper quad facing +Z.
        pose.translate(-0.5F, 0.5F, 0.0F);
        pose.scale(1.0F / 128.0F, -1.0F / 128.0F, 1.0F / 128.0F);

        // Pass 1: flat placeholder parchment, border, header divider, picture frame, and optional stamp badge.
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(BountyBoardArt.SOLID_WHITE));
        fillRect(solid, pose.last(), 0, 0, 128, 128, 0.0F, PAPER_BORDER, packedLight);
        fillRect(solid, pose.last(), 3, 3, 125, 125, 0.15F, PAPER_BG, packedLight);
        // Header rule
        fillRect(solid, pose.last(), 8, 22, 120, 23.5F, 0.25F, PAPER_BORDER, packedLight);
        // Target picture frame
        fillRect(solid, pose.last(), 22, 26, 106, 74, 0.25F, FRAME_BORDER, packedLight);
        fillRect(solid, pose.last(), 24, 28, 104, 72, 0.35F, FRAME_BG, packedLight);

        if (q != null && q.type() == QuestTemplate.Type.GATE_CLEAR && !hasCustomSketch(q)) {
            drawGateIcon(solid, pose.last(), q, packedLight);
        }

        if (stamped) {
            // Corner stamp badge (TODO(claude-art): Association wax seal sprite)
            fillRect(solid, pose.last(), 94, 102, 121, 120, 0.35F, STAMP_RED, packedLight);
            fillRect(solid, pose.last(), 96, 104, 119, 118, 0.45F, PAPER_BG, packedLight);
            fillRect(solid, pose.last(), 97, 105, 118, 117, 0.50F, STAMP_CYAN, packedLight);
        }

        // Pass 2: target picture (custom sketch texture, or entity model / item icon).
        if (q != null) {
            renderTargetPicture(q, pose, buffers, packedLight);
        }

        // Pass 3: crisp text in paper local space.
        pose.pushPose();
        pose.translate(0.0F, 0.0F, 0.8F);

        drawText(font, "BOUNTY", 9, 9, INK_DARK, 1.0F, pose, buffers, packedLight);
        if (q == null) {
            drawText(font, "Blank bounty slip", 14, 84, INK_MUTED, 0.85F, pose, buffers, packedLight);
            pose.popPose();
            pose.popPose();
            return;
        }

        // Large rank letter in top-right in rank color
        String rankStr = q.minimumRank().name();
        int rankCol = BountyBoardArt.rankColor(q.minimumRank());
        drawText(font, rankStr, 107, 6, rankCol, 1.6F, pose, buffers, packedLight);

        // Task summary below frame
        String summary = BountyRules.formatSummary(q);
        float sumScale = font.width(summary) > 108 ? 0.72F : 0.85F;
        drawText(font, summary, 9, 78, INK_DARK, sumScale, pose, buffers, packedLight);

        // Area hint
        drawText(font, "Area: Anywhere", 9, 89, INK_MUTED, 0.72F, pose, buffers, packedLight);

        // Reward
        String reward = q.rewardMarks() + " Marks · " + q.rewardXp() + " XP";
        drawText(font, reward, 9, 98, INK_GOLD, 0.74F, pose, buffers, packedLight);

        if (stamped) {
            String owner = BountySlipItem.ownerName(stack);
            if (owner == null || owner.isEmpty()) owner = "Hunter";
            drawText(font, owner, 9, 108, INK_DARK, 0.72F, pose, buffers, packedLight);

            int prog = q.id().equals(ClientAssociationCache.activeQuestId())
                    ? ClientAssociationCache.activeProgress() : 0;
            String progStr = prog + " / " + q.count();
            drawText(font, progStr, 9, 116, STAMP_CYAN, 0.75F, pose, buffers, packedLight);
            drawText(font, "OK", 102, 108, 0xFFFFFFFF, 0.8F, pose, buffers, packedLight);
        } else {
            drawText(font, "Take to the quest clerk", 9, 112, INK_MUTED, 0.72F, pose, buffers, packedLight);
        }

        pose.popPose();
        pose.popPose();
    }

    /**
     * Single target picture hook: checks {@code textures/gui/bounty/<target_path>.png} first so
     * Claude can drop drawn sketches in later, then falls back to rendering the entity model,
     * gate emblem, or delivery item icon.
     */
    private static void renderTargetPicture(QuestTemplate q, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        String targetPath = targetPath(q.target());
        ResourceLocation sketch = BountyBoardArt.targetSketch(targetPath);
        if (Minecraft.getInstance().getResourceManager().getResource(sketch).isPresent()) {
            VertexConsumer buf = buffers.getBuffer(RenderType.entityCutoutNoCull(sketch));
            fillTextured(buf, pose.last(), 26, 30, 102, 70, 0.5F, packedLight);
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null) return;

        if (q.type() == QuestTemplate.Type.HUNT) {
            LivingEntity preview = resolveHuntPreview(q.target(), level);
            if (preview != null) {
                float maxDim = Math.max(preview.getBbWidth(), preview.getBbHeight());
                float scale = maxDim > 0.01F ? (34.0F / maxDim) : 18.0F;
                scale = Math.min(scale, 24.0F);
                pose.pushPose();
                pose.translate(64.0F, 68.0F, 1.5F);
                // Flatten Z so the posed entity sits cleanly on the paper without poking toward the camera.
                pose.scale(scale, -scale, 0.08F);
                pose.mulPose(Axis.YP.rotationDegrees(155.0F));
                preview.yBodyRot = 0.0F;
                preview.setYRot(0.0F);
                preview.yHeadRot = 0.0F;
                preview.yHeadRotO = 0.0F;
                EntityRenderDispatcher disp = mc.getEntityRenderDispatcher();
                disp.setRenderShadow(false);
                try {
                    disp.render(preview, 0.0, 0.0, 0.0, 0.0F, 1.0F, pose, buffers, packedLight);
                } finally {
                    disp.setRenderShadow(true);
                }
                pose.popPose();
            }
        } else if (q.type() != QuestTemplate.Type.GATE_CLEAR) {
            Item item = switch (q.type()) {
                case ESCORT -> net.minecraft.world.item.Items.LANTERN;
                case SURVEY -> net.minecraft.world.item.Items.SPYGLASS;
                case DISCOVER -> net.minecraft.world.item.Items.MAP;
                default -> ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(q.target()));
            };
            if (item != null) {
                ItemStack icon = new ItemStack(item);
                pose.pushPose();
                pose.translate(64.0F, 50.0F, 1.5F);
                pose.scale(30.0F, -30.0F, 0.25F);
                mc.getItemRenderer().renderStatic(icon, ItemDisplayContext.GUI, packedLight,
                        OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
                pose.popPose();
            }
        }
        // GATE_CLEAR placeholder emblem is drawn in Pass 1 via drawGateIcon to avoid buffer interleaving.
    }

    private static boolean hasCustomSketch(QuestTemplate q) {
        ResourceLocation sketch = BountyBoardArt.targetSketch(targetPath(q.target()));
        return Minecraft.getInstance().getResourceManager().getResource(sketch).isPresent();
    }

    private static String targetPath(String raw) {
        int colon = raw.indexOf(':');
        return (colon >= 0 ? raw.substring(colon + 1) : raw).toLowerCase();
    }

    private static void drawGateIcon(VertexConsumer solid, PoseStack.Pose mat, QuestTemplate q, int light) {
        HunterRank rank = HunterRank.E;
        try {
            rank = HunterRank.valueOf(q.target());
        } catch (IllegalArgumentException ignored) {}
        int col = BountyBoardArt.rankColor(rank);
        // Simple rank-colored portal ring around a dark throat (TODO(claude-art): gate sketch)
        fillRect(solid, mat, 46, 33, 82, 67, 0.45F, col, light);
        fillRect(solid, mat, 51, 38, 77, 62, 0.55F, 0xFF101622, light);
    }

    private static LivingEntity resolveHuntPreview(String tagRaw, Level level) {
        if (previewCacheLevel != level) {
            PREVIEW_CACHE.clear();
            previewCacheLevel = level;
        }
        ResourceLocation id = ResourceLocation.tryParse(tagRaw);
        if (id == null) return null;
        TagKey<EntityType<?>> tag = TagKey.create(Registries.ENTITY_TYPE, id);
        var opt = BuiltInRegistries.ENTITY_TYPE.getTag(tag);
        if (opt.isEmpty() || opt.get().size() == 0) return null;
        EntityType<?> type = opt.get().get(0).value();
        return PREVIEW_CACHE.computeIfAbsent(type, t -> {
            Entity e = t.create(level);
            return e instanceof LivingEntity living ? living : null;
        });
    }

    private static void drawText(Font font, String text, float x, float y, int color, float scale,
                                 PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.scale(scale, scale, 1.0F);
        font.drawInBatch(Component.literal(text), 0.0F, 0.0F, color, false,
                pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, light);
        pose.popPose();
    }

    private static void fillRect(VertexConsumer buf, PoseStack.Pose mat,
                                 float x0, float y0, float x1, float y1, float z,
                                 int argb, int light) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        buf.addVertex(mat, x0, y1, z).setColor(r, g, b, a).setUv(0.0F, 1.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(mat, 0.0F, 0.0F, 1.0F);
        buf.addVertex(mat, x1, y1, z).setColor(r, g, b, a).setUv(1.0F, 1.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(mat, 0.0F, 0.0F, 1.0F);
        buf.addVertex(mat, x1, y0, z).setColor(r, g, b, a).setUv(1.0F, 0.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(mat, 0.0F, 0.0F, 1.0F);
        buf.addVertex(mat, x0, y0, z).setColor(r, g, b, a).setUv(0.0F, 0.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(mat, 0.0F, 0.0F, 1.0F);
    }

    private static void fillTextured(VertexConsumer buf, PoseStack.Pose mat,
                                     float x0, float y0, float x1, float y1, float z, int light) {
        buf.addVertex(mat, x0, y1, z).setColor(255, 255, 255, 255).setUv(0.0F, 1.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(mat, 0.0F, 0.0F, 1.0F);
        buf.addVertex(mat, x1, y1, z).setColor(255, 255, 255, 255).setUv(1.0F, 1.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(mat, 0.0F, 0.0F, 1.0F);
        buf.addVertex(mat, x1, y0, z).setColor(255, 255, 255, 255).setUv(1.0F, 0.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(mat, 0.0F, 0.0F, 1.0F);
        buf.addVertex(mat, x0, y0, z).setColor(255, 255, 255, 255).setUv(0.0F, 0.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(mat, 0.0F, 0.0F, 1.0F);
    }
}
