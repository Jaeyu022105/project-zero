package com.projectzero.combat;

import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative shield balance numbers and bash cooldown tracking (DESIGN-DOCUMENT.md §12b, §10).
 */
public final class ShieldRules {
    private ShieldRules() {}

    public static final ResourceLocation RAISE_SLOW_ID = ProjectZero.id("shield_raise_slow");

    public record Stats(
            int durability,
            int parryWindowDelta,
            boolean canParry,
            float blockDamageMult,
            boolean blocksProjectiles,
            double raisedSpeedPenalty,
            float bashDamage,
            double bashKnockback,
            double bashPoiseDamage,
            int bashWindupTicks,
            int bashCooldownTicks
    ) {}

    private static final Map<UUID, Long> BASH_COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ACTIVE_BASH_TICK = new ConcurrentHashMap<>();

    public static void markBashHit(net.minecraft.world.entity.LivingEntity target, long tick) {
        ACTIVE_BASH_TICK.put(target.getUUID(), tick);
    }

    public static boolean isBashHitThisTick(net.minecraft.world.entity.LivingEntity target) {
        Long t = ACTIVE_BASH_TICK.get(target.getUUID());
        return t != null && t == target.level().getGameTime();
    }

    public static Stats stats(ShieldKind kind) {
        return switch (kind) {
            case BUCKLER -> new Stats(220, +2, true, 0.65F, false, 0.0, 2.0F, 0.45, 5.0, 2, 18);
            case ROUND -> new Stats(336, 0, true, 0.50F, true, 0.0, 3.0F, 0.65, 8.0, 3, 24);
            case KITE -> new Stats(480, -1, true, 0.30F, true, -0.05, 3.5F, 0.85, 11.0, 4, 28);
            case TOWER -> new Stats(720, 0, false, 0.10F, true, -0.25, 4.5F, 1.15, 16.0, 5, 34);
        };
    }

    /** Resolves the {@link ShieldKind} of {@code stack}, mapping vanilla {@link ShieldItem} to {@link ShieldKind#ROUND}. */
    public static @Nullable ShieldKind kindOf(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() instanceof HunterShieldItem hunterShield) return hunterShield.kind();
        if (stack.getItem() instanceof ShieldItem) return ShieldKind.ROUND;
        return null;
    }

    /** Returns the shield kind currently held by {@code player} (offhand preferred, then mainhand), or null. */
    public static @Nullable ShieldKind activeShieldKind(Player player) {
        ShieldKind off = kindOf(player.getOffhandItem());
        if (off != null) return off;
        return kindOf(player.getMainHandItem());
    }

    public static boolean isBashReady(Player player, long now) {
        Long until = BASH_COOLDOWN_UNTIL.get(player.getUUID());
        return until == null || now >= until;
    }

    public static void startBashCooldown(Player player, ShieldKind kind, long now) {
        BASH_COOLDOWN_UNTIL.put(player.getUUID(), now + stats(kind).bashCooldownTicks());
    }

    public static void clearAll() {
        BASH_COOLDOWN_UNTIL.clear();
        ACTIVE_BASH_TICK.clear();
    }

    public static void clear(Player player) {
        BASH_COOLDOWN_UNTIL.remove(player.getUUID());
    }
}
