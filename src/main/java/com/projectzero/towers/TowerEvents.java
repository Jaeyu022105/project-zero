package com.projectzero.towers;

import com.projectzero.ProjectZero;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.registry.ModNature;
import com.projectzero.towers.boss.BriarholdEntity;
import com.projectzero.towers.boss.FloorBossController;
import com.projectzero.worldgen.town.TownService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge event hooks for floor towers: JSON reload, commands, level tick, multi-bar boss
 * damage interception, tower block protection, Bramble Wall slash cutting, and story Thornkeep planning.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TowerEvents {
    private TowerEvents() {}

    static {
        // Ensure a guaranteed Thornkeep is planned north of the spawn Frontier Town (§21c).
        TownService.registerOnTownBuilt((level, town) -> {
            if (town.spawnTown()) {
                TowerService.planStoryThornkeep(level, town.center());
            }
        });
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(TowerRegistry.INSTANCE);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        TowerCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level instanceof ServerLevel sLevel) {
            TowerService.tickLevel(sLevel);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        TowerService.clearRuntimeCaches();
    }

    /** Intercepts killing blows on multi-bar floor bosses so each bar empties and transitions cleanly. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof Mob boss)) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

        FloorBossController ctrl = TowerService.controllerForBoss(boss.getUUID());
        if (ctrl == null) return;

        if (event.getSource().getEntity() instanceof ServerPlayer sp) {
            ctrl.recordParticipant(sp);
        }
        if (ctrl.interceptDamage((ServerLevel) boss.level(), boss, event.getAmount())) {
            event.setCanceled(true);
        }
    }

    /** Prevents non-creative players from digging through tower walls/floors (except Briarhold's cuttable Bramble Walls). */
    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sLevel)) return;
        if (event.getPlayer() != null && event.getPlayer().isCreative()) return;
        BlockPos pos = event.getPos();

        // Allow cutting Briarhold's temporary Bramble Wall blocks inside the tower!
        if (sLevel.getBlockState(pos).is(ModNature.THORNWOOD_THORNS.get()) && isActiveBriarholdBramble(sLevel, pos)) {
            return;
        }
        if (TowerService.isInsideTowerProtection(sLevel, pos)) {
            event.setCanceled(true);
        }
    }

    /** Prevents non-creative players from towering/building blocks past floor mechanics inside a tower. */
    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sLevel)) return;
        if (event.getEntity() instanceof ServerPlayer sp && !sp.isCreative()) {
            if (TowerService.isInsideTowerProtection(sLevel, event.getPos())) {
                event.setCanceled(true);
            }
        }
    }

    /** Lets slash weapons cleanly slice through Briarhold's temporary Bramble Wall on a single left-click swing. */
    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel sLevel = player.serverLevel();
        BlockPos pos = event.getPos();
        if (!sLevel.getBlockState(pos).is(ModNature.THORNWOOD_THORNS.get())) return;
        if (!isActiveBriarholdBramble(sLevel, pos)) return;

        WeaponClass wc = WeaponClassRules.classify(player.getMainHandItem(), WeaponFeelRules.attackSpeed(player));
        if (DamageTag.physicalFor(wc) != DamageTag.SLASH) return;

        // Cut a clean vertical gap (the clicked block + 1 above/below) so the player slices through the bramble wall.
        int cut = 0;
        for (int dy = -1; dy <= 1; dy++) {
            BlockPos p = pos.above(dy);
            if (sLevel.getBlockState(p).is(ModNature.THORNWOOD_THORNS.get()) && isActiveBriarholdBramble(sLevel, p)) {
                sLevel.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                sLevel.sendParticles(ParticleTypes.COMPOSTER,
                        p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.04);
                cut++;
            }
        }
        if (cut > 0) {
            sLevel.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.1F, 0.8F);
        }
    }

    private static boolean isActiveBriarholdBramble(ServerLevel level, BlockPos pos) {
        AABB box = new AABB(pos).inflate(28.0);
        for (BriarholdEntity b : level.getEntitiesOfClass(BriarholdEntity.class, box, BriarholdEntity::isAlive)) {
            if (b.isBrambleWallBlock(pos)) return true;
        }
        return false;
    }
}
