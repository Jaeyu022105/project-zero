package com.projectzero.standing;

import com.projectzero.ProjectZero;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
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
 * Forge event wiring for faction standing (DESIGN-DOCUMENT.md §22i):
 * data reload, client sync, combat-assist rewards, sneak-gifting non-dialogue NPCs,
 * container stealing penalties, and {@code /pz standing} command registration.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StandingEvents {
    private StandingEvents() {}

    private record RecentAggro(String factionId, long expiresAt) {}

    /** Tracks hostile mobs that recently hurt a faction member so killing them awards combat-assist standing. */
    private static final Map<UUID, RecentAggro> RECENT_FACTION_ATTACKERS = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(FactionRegistry.INSTANCE);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        StandingCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StandingService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StandingService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StandingService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        StandingService.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        RECENT_FACTION_ATTACKERS.clear();
    }

    /** Records when a hostile mob hurts a faction member so rescuing them awards standing. */
    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        FactionDefinition victimFaction = FactionRegistry.factionOf(event.getEntity());
        if (victimFaction == null) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof Mob hostile && !(attacker instanceof ServerPlayer)) {
            long expires = event.getEntity().level().getGameTime() + StandingRules.COMBAT_ASSIST_MEMORY_TICKS;
            RECENT_FACTION_ATTACKERS.put(hostile.getUUID(), new RecentAggro(victimFaction.id(), expires));
        }
    }

    /** Awards combat-assist standing when a player kills a mob that was attacking a faction member. */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        Entity dead = event.getEntity();

        String assistedFaction = null;
        if (dead instanceof Mob mob && mob.getTarget() != null) {
            FactionDefinition targetFaction = FactionRegistry.factionOf(mob.getTarget());
            if (targetFaction != null) assistedFaction = targetFaction.id();
        }
        RecentAggro recent = RECENT_FACTION_ATTACKERS.remove(dead.getUUID());
        if (assistedFaction == null && recent != null && dead.level().getGameTime() <= recent.expiresAt()) {
            assistedFaction = recent.factionId();
        }
        if (assistedFaction != null) {
            StandingService.addStanding(killer, assistedFaction, StandingRules.COMBAT_ASSIST_GAIN);
            FactionDefinition def = FactionRegistry.get(assistedFaction);
            Component fname = def != null ? def.displayName() : Component.literal(assistedFaction);
            killer.displayClientMessage(Component.translatable("message.projectzero.standing.combat_assist",
                    fname, StandingRules.COMBAT_ASSIST_GAIN), true);
        }
    }

    /** Sneak-right-clicking a non-dialogue faction member (e.g. Townsfolk) with a gift item offers the gift directly. */
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Entity target = event.getTarget();
        FactionDefinition def = FactionRegistry.factionOf(target);
        if (def == null) return;
        StandingService.markMet(player, def.id());

        // Dialogue speakers get their gift option in the dialogue box; non-speakers accept sneak-right-click gifts directly.
        if (!(target instanceof DialogueSpeaker) && player.isShiftKeyDown()) {
            if (StandingService.tryGiveGift(player, def.id(), player.getMainHandItem())) {
                event.setCanceled(true);
            }
        }
    }

    /** Detects looting containers near faction NPCs (Association, Frontier Towns, Sect). */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isCreative()) return;
        Block block = event.getLevel().getBlockState(event.getPos()).getBlock();
        if (!isStealableContainer(block)) return;
        checkWitnessedTheft(player, event.getPos());
    }

    /** Detects breaking containers near faction NPCs. */
    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel) || !(event.getPlayer() instanceof ServerPlayer player)) return;
        if (player.isCreative()) return;
        Block block = event.getState().getBlock();
        if (!isStealableContainer(block)) return;
        checkWitnessedTheft(player, event.getPos());
    }

    private static boolean isStealableContainer(Block block) {
        return block instanceof ChestBlock || block instanceof BarrelBlock || block instanceof ShulkerBoxBlock;
    }

    private static void checkWitnessedTheft(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        AABB box = new AABB(pos).inflate(StandingRules.STEAL_DETECT_RADIUS);
        for (Entity witness : level.getEntities(player, box, Entity::isAlive)) {
            FactionDefinition def = FactionRegistry.factionOf(witness);
            if (def != null) {
                StandingService.onContainerSteal(player, def.id());
                return;
            }
        }
    }
}
