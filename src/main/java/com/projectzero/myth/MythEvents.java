package com.projectzero.myth;

import com.projectzero.ProjectZero;
import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.MobKind;
import com.projectzero.equipment.EquipmentService;
import com.projectzero.equipment.PlayerAccessories;
import com.projectzero.mobs.hobgoblin.CaptainsWarHornItem;
import com.projectzero.myth.marblewidow.MarblewidowEntity;
import com.projectzero.myth.mobs.AbstractStiffwalkerEntity;
import com.projectzero.myth.mobs.OnestiltEntity;
import com.projectzero.myth.mobs.ShrikeflockEntity;
import com.projectzero.myth.mobs.TarnmareEntity;
import com.projectzero.myth.wonders.LorehornEntity;
import com.projectzero.myth.wonders.LumenhoofEntity;
import com.projectzero.registry.ModItems;
import com.projectzero.sect.SectRank;
import com.projectzero.sect.SectService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared gameplay event hooks for Continent 1 myth beasts (§33e):
 * breath-hold tracking, noise scattering, water/frost grounding, wonder spawning,
 * Petrify rooting, Lumenhoof blessing/curse, and trophy accessory passives.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MythEvents {
    private MythEvents() {}

    private static final ResourceKey<Biome> SPIRIT_BAMBOO = ResourceKey.create(Registries.BIOME, ProjectZero.id("spirit_bamboo"));
    private static final ResourceKey<Biome> ELDERWOOD = ResourceKey.create(Registries.BIOME, ProjectZero.id("elderwood"));
    private static final ResourceKey<Biome> SKY_PILLARS = ResourceKey.create(Registries.BIOME, ProjectZero.id("sky_pillars"));

    private static final Map<UUID, Integer> SNEAK_STILL_TICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Vec3> LAST_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> PETRIFY_ROOT_TICKS = new ConcurrentHashMap<>();
    private static int wonderTickCounter = 0;

    /** True when {@code player} has been sneaking and essentially still for at least 1 second. */
    public static boolean isHoldingBreath(Player player) {
        return player.isShiftKeyDown() && SNEAK_STILL_TICKS.getOrDefault(player.getUUID(), 0) >= MythRules.BREATH_HOLD_TICKS;
    }

    public static void rootPetrified(ServerPlayer player, int ticks) {
        PETRIFY_ROOT_TICKS.put(player.getUUID(), Math.max(PETRIFY_ROOT_TICKS.getOrDefault(player.getUUID(), 0), ticks));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, true));
    }

    public static boolean isPetrifyRooted(Player player) {
        return PETRIFY_ROOT_TICKS.getOrDefault(player.getUUID(), 0) > 0;
    }

    public static boolean wearsAccessory(Player player, net.minecraft.world.item.Item item) {
        PlayerAccessories acc = EquipmentService.get(player);
        for (int i = 0; i < PlayerAccessories.ACTIVE_SLOTS; i++) {
            if (acc.get(i).is(item)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        var server = event.getServer();
        wonderTickCounter++;

        for (ServerLevel level : server.getAllLevels()) {
            LiftGrab.tickServer(level);
            MythWorldData.get(level).tick(level);
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            Vec3 cur = player.position();
            Vec3 prev = LAST_POS.put(id, cur);
            boolean still = prev != null && cur.distanceToSqr(prev) < 0.0025;
            if (player.isShiftKeyDown() && still) {
                SNEAK_STILL_TICKS.merge(id, 1, Integer::sum);
            } else {
                SNEAK_STILL_TICKS.put(id, 0);
            }

            // Widow's Mask accessory: Slowness resistance + Petrify immunity.
            if (wearsAccessory(player, ModItems.WIDOWS_MASK.get())) {
                PETRIFY_ROOT_TICKS.remove(id);
                if (player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
                    player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                }
            } else {
                Integer root = PETRIFY_ROOT_TICKS.get(id);
                if (root != null) {
                    if (root <= 1) {
                        PETRIFY_ROOT_TICKS.remove(id);
                    } else {
                        PETRIFY_ROOT_TICKS.put(id, root - 1);
                        player.setDeltaMovement(0.0, Math.min(0.0, player.getDeltaMovement().y), 0.0);
                        player.hurtMarked = true;
                        player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
                    }
                }
            }
        }

        if (wonderTickCounter >= MythRules.WONDER_CHECK_INTERVAL_TICKS) {
            wonderTickCounter = 0;
            ServerLevel overworld = server.overworld();
            if (overworld != null) {
                trySpawnWonders(overworld);
            }
        }
    }

    private static void trySpawnWonders(ServerLevel level) {
        long timeOfDay = level.getDayTime() % 24_000L;
        boolean dawn = timeOfDay >= 23_000L || timeOfDay <= 1_500L;
        boolean foggy = level.isRaining() || level.isThundering();

        for (ServerPlayer player : level.players()) {
            BlockPos pos = player.blockPosition();
            var biome = level.getBiome(pos);

            // Lumenhoof: rare dawn encounter in Spirit Bamboo Sea / Elderwood for players in good standing.
            if (dawn && (biome.is(SPIRIT_BAMBOO) || biome.is(ELDERWOOD))
                    && MythStanding.isGood(player)
                    && level.getRandom().nextFloat() < MythRules.LUMENHOOF_CHANCE
                    && level.getEntitiesOfClass(LumenhoofEntity.class, player.getBoundingBox().inflate(96)).isEmpty()) {
                BlockPos spot = pickSurfaceNear(level, pos, 14, 24);
                if (spot != null && MythSpawns.isOutsideTown(level, spot)) {
                    LumenhoofEntity entity = MythEntities.LUMENHOOF.get().create(level);
                    if (entity != null) {
                        entity.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
                        entity.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
                        entity.startWalkingWith(player);
                        level.addFreshEntity(entity);
                    }
                }
            }

            // Lorehorn: Sky Pillars tops in foggy/rainy weather for Sect rank Inner Disciple or higher.
            if (foggy && biome.is(SKY_PILLARS) && pos.getY() >= 96
                    && SectService.get(player).rank().atLeast(SectRank.INNER_DISCIPLE)
                    && level.getRandom().nextFloat() < MythRules.LOREHORN_SPAWN_CHANCE
                    && level.getEntitiesOfClass(LorehornEntity.class, player.getBoundingBox().inflate(96)).isEmpty()) {
                BlockPos spot = pickSurfaceNear(level, pos, 8, 18);
                if (spot != null && spot.getY() >= 96) {
                    LorehornEntity entity = MythEntities.LOREHORN.get().create(level);
                    if (entity != null) {
                        entity.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
                        entity.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
                        level.addFreshEntity(entity);
                    }
                }
            }
        }
    }

    private static BlockPos pickSurfaceNear(ServerLevel level, BlockPos around, int minR, int maxR) {
        var rng = level.getRandom();
        for (int i = 0; i < 6; i++) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            int r = minR + rng.nextInt(Math.max(1, maxR - minR));
            int x = around.getX() + (int) Math.round(Math.cos(ang) * r);
            int z = around.getZ() + (int) Math.round(Math.sin(ang) * r);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos p = new BlockPos(x, y, z);
            if (level.getBlockState(p.below()).isSolid() && level.isEmptyBlock(p) && level.isEmptyBlock(p.above())) {
                return p;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        Entity attacker = event.getSource().getEntity();

        // Tarnmare hit releases any trapped rider immediately.
        if (victim instanceof TarnmareEntity tarnmare) {
            tarnmare.onHitBreakHold();
        }
        // Stiffwalker hit breaks Binding Talisman freeze.
        if (victim instanceof AbstractStiffwalkerEntity walker) {
            walker.breakFreeze();
        }
        // Hookwing hit releases lifted victim.
        if (victim instanceof com.projectzero.myth.mobs.HookwingEntity) {
            LiftGrab.releaseGrabber((net.minecraft.world.entity.Mob) victim);
        }
        // Onestilt hit by Frost/freeze damage grounds it.
        if (victim instanceof OnestiltEntity onestilt
                && (event.getSource().is(DamageTypeTags.IS_FREEZING)
                || event.getSource().getMsgId().contains("frost"))) {
            onestilt.groundFor(MythRules.ONESTILT_GROUNDED_TICKS);
        }
        // Lumenhoof hurt: cancel damage, vanish, curse attacker for 3 days, drop all factions 1 band.
        if (victim instanceof LumenhoofEntity lumenhoof) {
            event.setCanceled(true);
            if (attacker == null) return;   // a cactus or a fall doesn't scare it off; only being attacked does
            if (attacker instanceof ServerPlayer sp) {
                sp.addEffect(new MobEffectInstance(
                        MythEffects.LUMEN_CURSE.getHolder().orElseThrow(),
                        MythRules.LUMEN_CURSE_DURATION_TICKS, 0, false, true));
                MythStanding.dropAllFactionsOneBand(sp);
                sp.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.projectzero.lumenhoof.cursed")
                        .withStyle(net.minecraft.ChatFormatting.DARK_RED));
            }
            lumenhoof.vanish();
            return;
        }
        // Lorehorn cannot be hurt except /kill.
        if (victim instanceof LorehornEntity && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            return;
        }

        // Trophy accessory passives on victim.
        if (victim instanceof ServerPlayer sp) {
            float dmg = event.getAmount();
            if (wearsAccessory(sp, ModItems.MISMANE_MANTLE.get()) && event.getSource().is(DamageTypeTags.IS_FIRE)) {
                dmg *= 0.75F;
            }
            if (wearsAccessory(sp, ModItems.THRICEMAW_COLLAR.get())) {
                String msg = event.getSource().getMsgId();
                if (event.getSource().is(DamageTypeTags.IS_FIRE)
                        || event.getSource().is(DamageTypeTags.IS_FREEZING)
                        || msg.contains("poison") || msg.contains("wither") || msg.contains("blight")) {
                    dmg *= 0.90F;
                }
            }
            event.setAmount(dmg);
        }

        // Mismane Mantle bonus: +5% damage against Beasts.
        if (attacker instanceof ServerPlayer sp && wearsAccessory(sp, ModItems.MISMANE_MANTLE.get())) {
            if (AffinityService.profileOf(victim).kind() == MobKind.BEAST) {
                event.setAmount(event.getAmount() * 1.05F);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingHeal(LivingHealEvent event) {
        if (event.getEntity().hasEffect(MythEffects.LUMEN_CURSE.getHolder().orElseThrow())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (isPetrifyRooted(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        BlockPos pos = event.getPos();
        var state = sl.getBlockState(pos);

        // Ringing a bell scatters nearby Shrikeflocks.
        if (state.is(Blocks.BELL)) {
            ShrikeflockEntity.scatterFromNoise(sl, Vec3.atCenterOf(pos), MythRules.SHRIKEFLOCK_SCATTER_RADIUS);
        }
        // Water bucket splash grounds nearby Onestilts.
        if (event.getItemStack().is(Items.WATER_BUCKET)) {
            double r = MythRules.ONESTILT_WATER_SPLASH_RADIUS;
            for (OnestiltEntity o : sl.getEntitiesOfClass(OnestiltEntity.class, new AABB(pos).inflate(r))) {
                o.groundFor(MythRules.ONESTILT_GROUNDED_TICKS);
            }
        }
        // Right-clicking a Snatchwing nest pops out stolen items.
        MythWorldData data = MythWorldData.get(sl);
        if (data.getNest(pos) != null) {
            int dropped = data.retrieveNestItems(sl, pos);
            if (dropped > 0) {
                event.getEntity().sendSystemMessage(
                        net.minecraft.network.chat.Component.translatable("message.projectzero.nest.retrieved", dropped)
                                .withStyle(net.minecraft.ChatFormatting.AQUA));
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        ItemStack stack = event.getItemStack();
        if (stack.is(Items.GOAT_HORN) || stack.is(Items.FIREWORK_ROCKET)
                || stack.getItem() instanceof CaptainsWarHornItem) {
            ShrikeflockEntity.scatterFromNoise(sl, event.getEntity().position(), MythRules.SHRIKEFLOCK_SCATTER_RADIUS);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        BlockPos pos = event.getPos();
        if (MythWorldData.get(sl).getNest(pos) != null) {
            MythWorldData.get(sl).destroyNest(sl, pos, false);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        MythStanding.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        SNEAK_STILL_TICKS.remove(id);
        LAST_POS.remove(id);
        PETRIFY_ROOT_TICKS.remove(id);
        LiftGrab.clearPlayer(id);
        MarblewidowEntity.clearPlayer(id);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        SNEAK_STILL_TICKS.clear();
        LAST_POS.clear();
        PETRIFY_ROOT_TICKS.clear();
        LiftGrab.clearAll();
        MarblewidowEntity.clearAll();
    }
}
