package com.projectzero.gates.red;

import com.projectzero.ProjectZero;
import com.projectzero.towers.boss.FloorBossController;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Forge bus events for Red Gate Worlds (§9, Red gate rules v2):
 * reload listener, commands, Magistrate multi-bar interception, dimension &amp; lifecycle ticks,
 * overworld time dilation, escape/command blocking, 2× hunger + lethal starvation, scarce mob food drops,
 * red-gate break surge tracking, and death return.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RedGateEvents {
    private static final String DIED_IN_RED_GATE_KEY = ProjectZero.MOD_ID + ":died_in_red_gate";
    private static final Map<UUID, Float> LAST_EXHAUSTION = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> STARVE_TICKS = new ConcurrentHashMap<>();

    private RedGateEvents() {}

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new RedWorldRegistry());
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        RedGateCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        RedGateService.clearRuntimeState();
        LAST_EXHAUSTION.clear();
        STARVE_TICKS.clear();
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel sLevel)) return;
        if (sLevel.dimension().equals(Level.OVERWORLD)) {
            RedTimeDilation.onOverworldTick(sLevel);
            RedGateService.tickRedGateLifecycle(sLevel.getServer());
        } else if (sLevel.dimension().equals(RedGateService.RED_GATE)) {
            RedGateService.tickRedGateDimension(sLevel);
        }
    }

    /** Blocks unauthorized dimension escape while trapped inside an uncleared red gate. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTravelToDimension(EntityTravelToDimensionEvent event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        if (entity instanceof ServerPlayer sp && RedGateService.isTrapped(sp)) {
            if (!sp.hasPermissions(2) && !sp.isCreative()) {
                event.setCanceled(true);
                SystemNotices.system(sp, NoticeType.WARNING, Component.literal("RED GATE SEALED"),
                        Component.translatable("message.projectzero.red_gate.escape_blocked").withStyle(ChatFormatting.RED), null);
            }
        }
    }

    /** Blocks non-op /pz travel commands while trapped inside an uncleared red gate. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onCommand(CommandEvent event) {
        var source = event.getParseResults().getContext().getSource();
        if (!(source.getEntity() instanceof ServerPlayer sp)) return;
        if (sp.hasPermissions(2) || !RedGateService.isTrapped(sp)) return;
        String raw = event.getParseResults().getReader().getString().trim().toLowerCase(Locale.ROOT);
        if (raw.startsWith("/")) raw = raw.substring(1);
        if (raw.startsWith("pz ")) {
            if (raw.contains(" tp") || raw.contains(" leave") || raw.contains(" shed")
                    || raw.contains(" domain") || raw.contains(" travel") || raw.contains(" return")) {
                event.setCanceled(true);
                SystemNotices.system(sp, NoticeType.WARNING, Component.literal("RED GATE SEALED"),
                        Component.translatable("message.projectzero.red_gate.escape_blocked").withStyle(ChatFormatting.RED), null);
            }
        }
    }

    /** Guards against anything skipping the red-gate night via sleeping. */
    @SubscribeEvent
    public static void onSleepFinished(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel sLevel && sLevel.dimension().equals(RedGateService.RED_GATE)) {
            event.setTimeAddition(sLevel.getDayTime());
        }
    }

    /** Hunger drains ~2× faster inside red gates, and starvation can kill on ANY difficulty. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer sp)) return;
        UUID id = sp.getUUID();
        if (!sp.serverLevel().dimension().equals(RedGateService.RED_GATE) || sp.isCreative() || sp.isSpectator() || !sp.isAlive()) {
            LAST_EXHAUSTION.remove(id);
            STARVE_TICKS.remove(id);
            return;
        }

        // 1. Double hunger exhaustion inside red gates
        float curExh = sp.getFoodData().getExhaustionLevel();
        Float prev = LAST_EXHAUSTION.put(id, curExh);
        if (prev != null && curExh > prev) {
            float delta = curExh - prev;
            if (delta < 4.0F) {
                float extra = (float) (delta * (RedGateRules.HUNGER_MULTIPLIER - 1.0));
                sp.causeFoodExhaustion(extra);
                LAST_EXHAUSTION.put(id, sp.getFoodData().getExhaustionLevel());
            }
        }
        // Subtle baseline survival attrition so sitting idle still uses food over inside days
        if (sp.tickCount % 20 == 0) {
            sp.causeFoodExhaustion(0.05F);
            LAST_EXHAUSTION.put(id, sp.getFoodData().getExhaustionLevel());
        }

        // 2. Lethal starvation on ANY difficulty (vanilla Easy stops at 10 HP, Normal stops at 1 HP)
        if (sp.getFoodData().getFoodLevel() <= 0) {
            Difficulty diff = sp.level().getDifficulty();
            boolean vanillaStopped = (diff == Difficulty.PEACEFUL)
                    || (diff == Difficulty.EASY && sp.getHealth() <= 10.0F)
                    || (diff == Difficulty.NORMAL && sp.getHealth() <= 1.0F);
            if (vanillaStopped) {
                int ticks = STARVE_TICKS.merge(id, 1, Integer::sum);
                if (ticks >= 80) {
                    STARVE_TICKS.put(id, 0);
                    sp.hurt(sp.damageSources().starve(), 1.0F);
                }
            } else {
                STARVE_TICKS.remove(id);
            }
        } else {
            STARVE_TICKS.remove(id);
        }
    }

    /** Monsters inside red gates drop almost no food (keep fish/aquatic drops intact for fishing). */
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel sLevel)) return;
        if (!sLevel.dimension().equals(RedGateService.RED_GATE)) return;
        if (event.getEntity() instanceof ServerPlayer || event.getEntity() instanceof WaterAnimal) return;

        event.getDrops().removeIf(itemEntity -> {
            var stack = itemEntity.getItem();
            if (stack.has(DataComponents.FOOD)) {
                return sLevel.getRandom().nextFloat() < 0.95F; // 95% stripped -> almost no food drops
            }
            return false;
        });
    }

    /** Routes damage on The Last Magistrate through its 3-bar FloorBossController. */
    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof Mob boss) || !(boss.level() instanceof ServerLevel sLevel)) return;
        FloorBossController ctrl = RedGateService.controllerForBoss(boss.getUUID());
        if (ctrl == null) return;
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            ctrl.recordParticipant(attacker);
        }
        if (ctrl.interceptDamage(sLevel, boss, event.getAmount())) {
            event.setCanceled(true);
        }
    }

    /** Tracks hunter deaths inside a red gate (raid loss) and break surge mob kills outside. */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel sLevel)) return;
        if (event.getEntity() instanceof ServerPlayer sp && sLevel.dimension().equals(RedGateService.RED_GATE)) {
            RedGateService.onHunterDiedInside(sp);
            return;
        }
        if (sLevel.dimension().equals(RedGateService.RED_GATE)) RedGateService.onRulerSlain(sLevel, event.getEntity());
        RedGateService.onRedBreakMobKilled(sLevel, event.getEntity());
    }

    /** Re-syncs the red-gate clock on login/dimension change so HUD and sky always match immediately. */
    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        syncIfInsideOrClear(sp);
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        syncIfInsideOrClear(sp);
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_EXHAUSTION.remove(event.getEntity().getUUID());
        STARVE_TICKS.remove(event.getEntity().getUUID());
        RedHazards.forget(event.getEntity().getUUID());
    }

    private static void syncIfInsideOrClear(ServerPlayer sp) {
        if (sp.serverLevel().dimension().equals(RedGateService.RED_GATE)) {
            RedGateSavedData.RedGateRecord rec = RedGateSavedData.get(sp.serverLevel()).findContaining(sp.blockPosition());
            if (rec != null) {
                RedGateService.syncClockToPlayer(sp, rec, RedWorldRegistry.byId(rec.worldId));
                return;
            }
        }
        RedHazards.forget(sp.getUUID());
        com.projectzero.network.ModNetwork.sendToPlayer(sp,
                com.projectzero.network.SyncRedGateClockPacket.inactive());
    }

    /** Preserves red-gate return coordinates across death so dying returns the player outside the sealed gate. */
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        CompoundTag oldData = event.getOriginal().getPersistentData();
        if (event.getOriginal().level().dimension().equals(RedGateService.RED_GATE)
                && oldData.contains(ProjectZero.MOD_ID + ":red_gate_return")) {
            event.getEntity().getPersistentData().put(ProjectZero.MOD_ID + ":red_gate_return",
                    oldData.getCompound(ProjectZero.MOD_ID + ":red_gate_return").copy());
            if (oldData.contains(RedGateService.ACTIVE_RED_SLOT_KEY)) {
                event.getEntity().getPersistentData().putInt(RedGateService.ACTIVE_RED_SLOT_KEY,
                        oldData.getInt(RedGateService.ACTIVE_RED_SLOT_KEY));
            }
            event.getEntity().getPersistentData().putBoolean(DIED_IN_RED_GATE_KEY, true);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && sp.getPersistentData().getBoolean(DIED_IN_RED_GATE_KEY)) {
            sp.getPersistentData().remove(DIED_IN_RED_GATE_KEY);
            RedGateService.returnFromRedGate(sp);
        }
    }
}
