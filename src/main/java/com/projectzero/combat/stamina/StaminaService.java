package com.projectzero.combat.stamina;

import com.projectzero.combat.ParryService;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.dodge.DodgeService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncStaminaPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative player stamina pool, spending, sprint drain, guard-break on empty,
 * regeneration, and network sync (DESIGN-DOCUMENT.md §26a, Task 4).
 */
public final class StaminaService {
    private StaminaService() {}

    private static final Map<UUID, PlayerStamina> CACHE = new ConcurrentHashMap<>();
    private static final Map<UUID, float[]> LAST_SYNCED = new ConcurrentHashMap<>();

    public static PlayerStamina get(Player player) {
        PlayerStamina st = CACHE.computeIfAbsent(player.getUUID(), id -> {
            CompoundTag data = player.getPersistentData();
            if (data.contains(PlayerStamina.NBT_KEY, CompoundTag.TAG_COMPOUND)) {
                return PlayerStamina.load(data.getCompound(PlayerStamina.NBT_KEY));
            }
            PlayerStamina fresh = new PlayerStamina();
            float max = StaminaRules.maxStamina(player);
            fresh.setMax(max);
            fresh.setCurrent(max);
            return fresh;
        });
        st.setMax(StaminaRules.maxStamina(player));
        return st;
    }

    public static void save(Player player, PlayerStamina st) {
        player.getPersistentData().put(PlayerStamina.NBT_KEY, st.save());
    }

    public static void copy(Player original, Player clone, boolean wasDeath) {
        PlayerStamina st = get(original);
        float max = StaminaRules.maxStamina(clone);
        st.setMax(max);
        if (wasDeath) {
            st.setCurrent(max);
            st.setExhausted(false);
        }
        CACHE.put(clone.getUUID(), st);
        save(clone, st);
    }

    public static void clear(UUID playerId) {
        CACHE.remove(playerId);
        LAST_SYNCED.remove(playerId);
    }

    public static void clearAll() {
        CACHE.clear();
        LAST_SYNCED.clear();
    }

    /** True if {@code player} is not exhausted and has at least the armor-scaled {@code baseCost}. */
    public static boolean canAfford(ServerPlayer player, float baseCost) {
        if (player.getAbilities().instabuild) return true;
        PlayerStamina st = get(player);
        if (st.exhausted()) return false;
        float cost = StaminaRules.scaledCost(player, baseCost);
        return st.current() >= cost;
    }

    /** Attempts to spend armor-scaled {@code baseCost}; returns false without spending if unaffordable or exhausted. */
    public static boolean trySpend(ServerPlayer player, float baseCost) {
        if (player.getAbilities().instabuild) return true;
        PlayerStamina st = get(player);
        if (st.exhausted()) return false;
        float cost = StaminaRules.scaledCost(player, baseCost);
        if (st.current() < cost) return false;
        applySpend(player, st, cost);
        return true;
    }

    /** Gives back armor-scaled {@code baseCost}. Doesn't lift exhaustion or restart the regeneration delay. */
    public static void refund(ServerPlayer player, float baseCost) {
        if (player.getAbilities().instabuild) return;
        PlayerStamina st = get(player);
        st.setCurrent(st.current() + StaminaRules.scaledCost(player, baseCost));
        save(player, st);
        sync(player, true);
    }

    /**
     * Drains stamina for a blocked hit while guarding. If stamina reaches 0, breaks guard and
     * triggers guard-break stagger on the player (Task 4). Returns true if guard broke.
     */
    public static boolean drainGuardHit(ServerPlayer player, float blockedDamage) {
        if (player.getAbilities().instabuild) return false;
        PlayerStamina st = get(player);
        float cost = StaminaRules.guardHitCost(player, blockedDamage);
        applySpend(player, st, cost);
        if (st.current() <= 0.001F) {
            st.setCurrent(0.0F);
            st.setExhausted(true);
            ParryService.forceBreakGuard(player);
            PoiseService.forceStaggerPlayer(player, StaminaRules.GUARD_BREAK_STAGGER_TICKS);
            ServerLevel level = player.serverLevel();
            level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                    SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 0.9F, 0.85F);
            level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.0, player.getZ(),
                    14, 0.35, 0.35, 0.35, 0.25);
            save(player, st);
            sync(player, true);
            return true;
        }
        return false;
    }

    private static void applySpend(ServerPlayer player, PlayerStamina st, float scaledCost) {
        if (scaledCost <= 0.0F) return;
        st.setCurrent(st.current() - scaledCost);
        st.setLastSpendTick(player.serverLevel().getGameTime());
        if (st.current() <= 0.001F) {
            st.setCurrent(0.0F);
            st.setExhausted(true);
            player.setSprinting(false);
        }
        save(player, st);
        sync(player, false);
    }

    public static void tickPlayer(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        PlayerStamina st = get(player);
        long now = player.serverLevel().getGameTime();
        boolean creative = player.getAbilities().instabuild;

        if (creative) {
            if (st.current() < st.max() || st.exhausted()) {
                st.setCurrent(st.max());
                st.setExhausted(false);
                sync(player, false);
            }
            return;
        }

        // Sprint drain: 2/s (scaled by armor weight); cannot sprint while exhausted or at 0.
        boolean sprinting = player.isSprinting() && !player.isPassenger() && !player.getAbilities().flying;
        if (sprinting) {
            float sprintTickCost = StaminaRules.scaledCost(player, StaminaRules.SPRINT_COST_PER_TICK)
                    * com.projectzero.continent.HostileTraits.sprintCost(player);
            if (st.exhausted() || st.current() < sprintTickCost) {
                player.setSprinting(false);
                sprinting = false;
            } else {
                st.setCurrent(st.current() - sprintTickCost);
                st.setLastSpendTick(now);
                if (st.current() <= 0.001F) {
                    st.setCurrent(0.0F);
                    st.setExhausted(true);
                    player.setSprinting(false);
                    sprinting = false;
                }
            }
        }

        // Regeneration: 30/s after 0.6 s without spending; half while guarding, none while sprinting or rolling.
        boolean rolling = DodgeService.isRolling(player);
        if (!sprinting && !rolling && st.current() < st.max()
                && now - st.lastSpendTick() >= StaminaRules.REGEN_DELAY_TICKS) {
            boolean guarding = ParryService.isGuarding(player) || player.isBlocking();
            float regen = StaminaRules.REGEN_PER_TICK * (guarding ? StaminaRules.GUARD_REGEN_MULT : 1.0F)
                    * com.projectzero.continent.HostileTraits.staminaRegen(player);
            st.setCurrent(st.current() + regen);
            if (st.exhausted() && st.current() >= st.max() * StaminaRules.EXHAUSTED_RECOVERY_FRACTION) {
                st.setExhausted(false);
            }
        }

        if (now % 20L == 0L) {
            save(player, st);
        }
        sync(player, false);
    }

    public static void sync(ServerPlayer player, boolean force) {
        PlayerStamina st = get(player);
        float[] prev = LAST_SYNCED.get(player.getUUID());
        float exh = st.exhausted() ? 1.0F : 0.0F;
        if (!force && prev != null
                && Math.abs(prev[0] - st.current()) < 0.45F
                && Math.abs(prev[1] - st.max()) < 0.1F
                && prev[2] == exh
                && !(st.current() >= st.max() && prev[0] < st.max())
                && !(st.current() <= 0.0F && prev[0] > 0.0F)) {
            return;
        }
        LAST_SYNCED.put(player.getUUID(), new float[]{st.current(), st.max(), exh});
        ModNetwork.sendToPlayer(player, new SyncStaminaPacket(st.current(), st.max(), st.exhausted()));
    }
}
