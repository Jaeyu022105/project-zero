package com.projectzero.sea;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModItems;
import com.projectzero.sea.mobs.MoorbackEntity;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server events and {@code /pz sea zone} command for sea depth zones, breath drain/bonus,
 * Lampsnuffer snuff duration, Moorback block-place protection, and {@link SeaGrab} ticking
 * (DESIGN-DOCUMENT.md §33a, §33b).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SeaEvents {
    private SeaEvents() {}

    private static final Map<UUID, Long> SNUFFED_UNTIL = new ConcurrentHashMap<>();

    public static void markSnuffed(ServerPlayer player, long untilTick) {
        SNUFFED_UNTIL.put(player.getUUID(), untilTick);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("sea")
                        .then(Commands.literal("zone")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    BlockPos feet = player.blockPosition();
                                    SeaZone zone = SeaZone.of(player.level(), feet);
                                    int depth = SeaZone.waterDepthAbove(player.level(), feet);
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "Sea zone: " + zone.displayName() + " (" + zone.name() + "), water above: " + depth), false);
                                    return 1;
                                }))));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();

        // Lampsnuffer light snuff (6 s): keep Night Vision & Conduit Power off.
        Long snuff = SNUFFED_UNTIL.get(player.getUUID());
        if (snuff != null) {
            if (now < snuff) {
                if (player.hasEffect(MobEffects.NIGHT_VISION)) player.removeEffect(MobEffects.NIGHT_VISION);
                if (player.hasEffect(MobEffects.CONDUIT_POWER)) player.removeEffect(MobEffects.CONDUIT_POWER);
            } else {
                SNUFFED_UNTIL.remove(player.getUUID(), snuff);
            }
        }

        if (player.isCreative() || player.isSpectator() || !player.isEyeInFluid(FluidTags.WATER)) return;
        if (player.hasEffect(MobEffects.WATER_BREATHING) || player.hasEffect(MobEffects.CONDUIT_POWER)) return;

        // Tideglass Helm: refund 1 air on 2 of every 3 ticks (~45 s underwater vs vanilla 15 s = +30 s air).
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.TIDEGLASS_HELM.get())) {
            int air = player.getAirSupply();
            if (air < player.getMaxAirSupply() && (now % SeaRules.TIDEGLASS_AIR_REFUND_MOD) != 0) {
                player.setAirSupply(air + 1);
            }
        }

        // Frozen Reaches: cold water drains breath 1.5x unless open air is within 2 blocks above the head.
        BlockPos head = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        if (SeaZone.of(level, head) == SeaZone.FROZEN_REACHES) {
            boolean airHoleAbove = level.getBlockState(head.above()).isAir()
                    || level.getBlockState(head.above(SeaRules.FROZEN_AIR_HOLE_CHECK)).isAir();
            if (!airHoleAbove && (now % SeaRules.FROZEN_EXTRA_DRAIN_PERIOD) == 0) {
                int air = player.getAirSupply();
                if (air > 0) player.setAirSupply(air - 1);
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level instanceof ServerLevel sl) {
            SeaGrab.tickServer(sl);
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        BlockPos placed = event.getPos();
        AABB check = new AABB(placed).inflate(SeaRules.MOORBACK_DECK_HALF_LENGTH + 4.0);
        for (MoorbackEntity mb : sl.getEntitiesOfClass(MoorbackEntity.class, check)) {
            if (mb.backDeckBox().inflate(1.0, 4.0, 1.0).contains(placed.getCenter())) {
                event.setCanceled(true);
                if (event.getEntity() instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.literal("You cannot build on a Moorback's back."), true);
                }
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SeaGrab.clearPlayer(event.getEntity().getUUID());
        SNUFFED_UNTIL.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        SeaGrab.clearAll();
        SeaZone.clearCache();
        SNUFFED_UNTIL.clear();
    }
}
