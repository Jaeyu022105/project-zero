package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.association.HunterRank;
import com.projectzero.combat.BossAffinity;
import com.projectzero.fx.Fx;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateRules;
import com.projectzero.gates.GateService;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.MobScaling;
import com.projectzero.gates.SealedZoneService;
import com.projectzero.leveling.LevelingService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.registry.ModBlocks;
import com.projectzero.skills.SkillBehaviors;
import com.projectzero.skills.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mana control (MAGIC-COMBAT-PLAN §4): regen modifiers (calm bonus, mana veins, mana-dead areas),
 * Mana Veil with Ambush and Unveil, and the Mana Sense pulse.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ManaControl {
    private ManaControl() {}

    public static final ResourceLocation MANA_VEIL = ProjectZero.id("mana_veil");
    public static final ResourceLocation MANA_SENSE = ProjectZero.id("mana_sense");

    /** Last tick the player cast or was hit. */
    private static final Map<UUID, Long> LAST_COMBAT = new ConcurrentHashMap<>();
    /** Players whose cast is resolving as an Ambush right now. */
    private static final Set<UUID> AMBUSHING = ConcurrentHashMap.newKeySet();

    static void registerAll() {
        MagicSpells.register(MANA_VEIL, StanceService::toggle);
        SkillBehaviors.register(MANA_VEIL, (player, skill, params) -> false);
        MagicSpells.register(MANA_SENSE, ManaControl::manaSense);
        SkillBehaviors.register(MANA_SENSE, (player, skill, params) -> false);
    }

    // ---- regen (§4a) ----

    public static void markCombat(ServerPlayer p) {
        LAST_COMBAT.put(p.getUUID(), p.serverLevel().getGameTime());
    }

    /** True after 5 s without casting or being hit (also gates core swaps). */
    public static boolean calm(ServerPlayer p) {
        Long last = LAST_COMBAT.get(p.getUUID());
        return last == null || p.serverLevel().getGameTime() - last >= MagicRules.CALM_TICKS;
    }

    /** Mana regen multiplier for this second: calm ×2, vein ×1.5, mana-dead ×0.5 (they stack). */
    public static double regenMult(ServerPlayer p) {
        double mult = 1.0;
        Long last = LAST_COMBAT.get(p.getUUID());
        if (last == null || p.serverLevel().getGameTime() - last >= MagicRules.CALM_TICKS) mult *= MagicRules.CALM_REGEN_MULT;
        if (onVein(p)) mult *= MagicRules.VEIN_REGEN_MULT;
        if (manaDead(p)) mult *= MagicRules.DEAD_REGEN_MULT;
        return mult * com.projectzero.magic.armor.MageArmor.regenMult(p);
    }

    /** Surface vein chunks: a fixed, rare scatter by world seed (seen with Mana Sense). */
    public static boolean isVeinChunk(ServerLevel level, int chunkX, int chunkZ) {
        if (!com.projectzero.worldgen.continent.Continent.isContinent(level)) return false;
        long h = level.getSeed() ^ 0x5DEECE66DL;
        h = h * 31 + chunkX * 341873128712L;
        h = h * 31 + chunkZ * 132897987541L;
        h ^= (h >>> 29);
        return Math.floorMod(h, MagicRules.VEIN_CHUNK_ODDS) == 0;
    }

    public static boolean onVein(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos pos = p.blockPosition();
        if (level.dimension() == GateService.DUNGEON) {
            DungeonSavedData.DungeonRecord r = DungeonSavedData.get(level).record(
                    Math.round((float) pos.getX() / GateRules.DUNGEON_SLOT_STRIDE));
            return r != null && r.rank.ordinal() >= GateRank.C.ordinal();
        }
        if (isVeinChunk(level, pos.getX() >> 4, pos.getZ() >> 4)) return true;
        int r = MagicRules.VEIN_CRYSTAL_RADIUS;
        for (BlockPos b : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
            BlockState st = level.getBlockState(b);
            if (st.is(ModBlocks.AWAKENING_CRYSTAL.get()) || st.is(ModBlocks.AWAKENING_CRYSTAL_DEEP.get())) return true;
        }
        return false;
    }

    /** Mana-dead: inside a sealed zone (red gates join when they exist). */
    public static boolean manaDead(ServerPlayer p) {
        // TODO(red gates): red-gate interiors are mana-dead too once red gates exist.
        return SealedZoneService.isTrappedInSealedZone(p);
    }

    // ---- Mana Veil, Ambush, Unveil (§4b) ----

    public static boolean veiled(ServerPlayer p) {
        return StanceService.isActive(p, MANA_VEIL);
    }

    /** Spell damage factor from the veil: Ambush ×1.4 on the first spell, otherwise capped at 70%. */
    public static double veilDamageMult(ServerPlayer p) {
        if (AMBUSHING.contains(p.getUUID())) return MagicRules.AMBUSH_DAMAGE;
        return veiled(p) ? MagicRules.VEIL_POWER_CAP : 1.0;
    }

    public static double poiseMult(ServerPlayer p) {
        return AMBUSHING.contains(p.getUUID()) ? MagicRules.AMBUSH_POISE : 1.0;
    }

    /** Called just before a spell fires; true if this is an Ambush. */
    static boolean beginAmbush(ServerPlayer p, ResourceLocation skill) {
        if (!veiled(p) || MANA_VEIL.equals(skill)) return false;
        AMBUSHING.add(p.getUUID());
        return true;
    }

    /** The Ambush spell resolved (projectiles keep the damage they were given). The veil drops quietly. */
    static void endAmbush(ServerPlayer p, boolean fired) {
        AMBUSHING.remove(p.getUUID());
        if (!fired) return;
        StanceService.end(p, false);
        p.displayClientMessage(Component.translatable("magic.projectzero.ambush").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    /**
     * Dropping the veil on purpose: the full mana shows in a burst sized by max mana. Mobs two or
     * more hunter ranks below flee for 3 s; bosses only recoil; players are never scared (§17 PvP).
     */
    static void unveil(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        int max = SkillService.maxMana(p);
        double radius = MagicRules.unveilRadius(max);
        MagicElement el = CastService.catalyst(p).stack().getItem() instanceof TestWandItem tw ? tw.element() : MagicElement.ARCANE;
        int rgb = el.edge;
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, p.getX(), p.getY(), p.getZ(),
                0, 0, 0, (float) radius, rgb, 18, 50));
        for (int i = 0; i < 24; i++) {
            level.sendParticles(Fx.streak(rgb, 1.2F), p.getX(), p.getY() + 0.2 + i * 0.15, p.getZ(), 2, 0.35, 0.05, 0.35, 0.02);
        }
        // TODO(sound): our own aura flare.
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
        HunterRank mine = HunterRank.rankFor(LevelingService.get(p).level());
        for (Mob mob : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(radius),
                m -> m instanceof Enemy && m.isAlive() && m.distanceToSqr(p) <= radius * radius)) {
            if (BossAffinity.isBoss(mob)) {
                mob.knockback(0.4, p.getX() - mob.getX(), p.getZ() - mob.getZ());
                continue;
            }
            int mobRank = mobRank(mob);
            if (mine.ordinal() - mobRank < MagicRules.UNVEIL_RANK_GAP) continue;
            if (mob instanceof PathfinderMob pm) flee(pm, p, MagicRules.UNVEIL_FLEE_TICKS);
        }
        p.displayClientMessage(Component.translatable("magic.projectzero.unveil").withStyle(ChatFormatting.AQUA), true);
    }

    private static int mobRank(Mob mob) {
        GateRank r = MobScaling.getRank(mob);
        if (r != null) return r.ordinal();
        return HunterRank.rankFor(MobScaling.effectiveLevel(mob)).ordinal();
    }

    private static void flee(PathfinderMob mob, ServerPlayer from, int ticks) {
        mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0, false, false));
        for (int t = 0; t < ticks; t += 20) {
            MagicScheduler.later(t, () -> {
                if (!mob.isAlive()) return;
                mob.setTarget(null);
                Vec3 away = DefaultRandomPos.getPosAway(mob, 12, 5, from.position());
                if (away != null) mob.getNavigation().moveTo(away.x, away.y, away.z, 1.4);
            });
        }
    }

    /** Hostile mobs notice a veiled player from 60% of their normal range. */
    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && event.getLookingEntity() instanceof Enemy && veiled(p)) {
            event.modifyVisibility(MagicRules.VEIL_NOTICE * com.projectzero.magic.armor.MageArmor.veilVisibility(p));
        }
    }

    // ---- Mana Sense pulse (§4c) ----

    /**
     * A soft ring and a screen-edge shimmer; for 4 s veiled or invisible creatures in range glow and
     * nearby mana veins show as rising motes. Range scales with Sense.
     */
    private static boolean manaSense(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double range = MagicRules.SENSE_RANGE_BASE + MagicRules.sensePoints(p) * MagicRules.SENSE_RANGE_PER_POINT;
        int rgb = MagicElement.ARCANE.edge;
        ModNetwork.sendToPlayer(p, new SpellFxPacket(SpellFxPacket.KIND_RING, p.getX(), p.getY(), p.getZ(),
                0, 0, 0, (float) range, rgb, 24, 100));
        ModNetwork.sendToPlayer(p, new SpellFxPacket(SpellFxPacket.KIND_FLASH, p.getX(), p.getY(), p.getZ(),
                0, 0, 0, 0.12F, rgb, 16, 0));
        // TODO(sound): our own sense chime.
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.7F);
        com.projectzero.magic.tower.CircleTrialService.onManaSense(p);
        com.projectzero.mobs.magus.RiftMagusEntity.sensed(p, range);
        int found = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range),
                e -> e != p && e.isAlive() && e.distanceToSqr(p) <= range * range)) {
            boolean hidden = e.isInvisible() || (e instanceof ServerPlayer other && veiled(other));
            if (!hidden) continue;
            if (e instanceof Player other && !p.canHarmPlayer(other) && !p.isAlliedTo(other)) continue;
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, MagicRules.SENSE_PULSE_TICKS, 0, false, false));
            found++;
        }
        // Mana veins in reach glow as rising motes for the pulse's length (only the caster sees them).
        int cr = Math.max(1, (int) Math.ceil(range / 16.0));
        int cx = p.blockPosition().getX() >> 4, cz = p.blockPosition().getZ() >> 4;
        for (int dx = -cr; dx <= cr; dx++) {
            for (int dz = -cr; dz <= cr; dz++) {
                if (!isVeinChunk(level, cx + dx, cz + dz)) continue;
                int x = ((cx + dx) << 4) + 8, z = ((cz + dz) << 4) + 8;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                for (int t = 0; t < MagicRules.SENSE_PULSE_TICKS; t += 10) {
                    MagicScheduler.later(t, () -> level.sendParticles(p, Fx.mote(0x7FD8FF, 1.2F), true,
                            x + 0.5, y + 0.5, z + 0.5, 6, 3.0, 1.2, 3.0, 0.02));
                }
                found++;
            }
        }
        // TODO(§21e): passive mana tier in the mob info panel once that panel exists.
        // TODO(hidden ruins): hidden seals hum when they exist.
        if (found == 0) {
            p.displayClientMessage(Component.translatable("magic.projectzero.sense.quiet").withStyle(ChatFormatting.GRAY), true);
        }
        return true;
    }

    public static void clear(ServerPlayer p) {
        LAST_COMBAT.remove(p.getUUID());
        AMBUSHING.remove(p.getUUID());
    }

    public static void clearAll() {
        LAST_COMBAT.clear();
        AMBUSHING.clear();
    }
}
