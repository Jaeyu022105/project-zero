package com.projectzero.continent;

import com.projectzero.ProjectZero;
import com.projectzero.leveling.KillCredit;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * No skipping ahead (DESIGN-DOCUMENT §16g): who has not earned a continent cannot bring its mythical bosses below half
 * their health, nor break their stance. Everyone who has earned it and struck the boss shares in its defeat.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BossLock {
    private BossLock() {}

    private static final int NOTICE_EVERY = 20 * 8;
    private static final Map<UUID, Set<UUID>> FOUGHT = new HashMap<>();
    private static final Map<UUID, Long> TOLD = new HashMap<>();

    private static @Nullable ContinentRules locked(LivingEntity boss) {
        if (!(boss.level() instanceof ServerLevel level) || !level.getGameRules().getBoolean(ContinentRules.RULE_SEALS)) return null;
        ContinentRules r = ContinentRules.ofBoss(boss.getType());
        return r == null || r == ContinentRules.ONE ? null : r;
    }

    /** The player behind a blow: their own hand, their arrow or spell, or something that serves them. */
    private static @Nullable ServerPlayer behind(@Nullable Entity attacker) {
        if (attacker instanceof ServerPlayer p) return p;
        return attacker instanceof OwnableEntity o && o.getOwner() instanceof ServerPlayer p ? p : null;
    }

    /** Whether {@code source} is held off from staggering this boss. */
    public static boolean holdsStance(LivingEntity boss, @Nullable ServerPlayer source) {
        if (source == null || source.isCreative()) return false;
        ContinentRules r = locked(boss);
        return r != null && !ContinentProgress.open(source, r.number());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity boss = event.getEntity();
        if (boss.level().isClientSide() || ContinentRules.ofBoss(boss.getType()) == null) return;
        ServerPlayer by = behind(event.getSource().getEntity());
        if (by != null) FOUGHT.computeIfAbsent(boss.getUUID(), k -> new HashSet<>()).add(by.getUUID());
        ContinentRules r = locked(boss);
        if (r == null || by != null && by.isCreative()) return;
        if (by != null ? ContinentProgress.open(by, r.number()) : keyedNear(boss, r)) return;
        float room = Math.max(0, boss.getHealth() - boss.getMaxHealth() * ContinentRules.LOCKED_HEALTH);
        if (event.getAmount() <= room) return;
        event.setAmount(room);
        if (by == null) return;
        long now = boss.level().getGameTime();
        Long told = TOLD.get(by.getUUID());
        if (told != null && now - told < NOTICE_EVERY && now >= told) return;
        TOLD.put(by.getUUID(), now);
        SystemNotices.system(by, NoticeType.WARNING, Component.translatable("notice.projectzero.seal.boss_locked",
                boss.getType().getDescription(), ContinentRules.byNumber(r.number() - 1).title()));
        boss.level().playSound(null, boss.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.5F, 0.6F);
    }

    /** Fire, falls and other creatures only finish a boss while somebody who may is there. */
    private static boolean keyedNear(LivingEntity boss, ContinentRules r) {
        for (ServerPlayer p : ((ServerLevel) boss.level()).players()) {
            if (!p.isSpectator() && p.distanceToSqr(boss) < 96 * 96 && ContinentProgress.open(p, r.number())) return true;
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity boss = event.getEntity();
        if (!(boss.level() instanceof ServerLevel level)) return;
        ContinentRules r = ContinentRules.ofBoss(boss.getType());
        if (r == null) return;
        Set<UUID> fought = FOUGHT.remove(boss.getUUID());
        ServerPlayer killer = KillCredit.of(event);
        if (killer == null) killer = behind(event.getSource().getEntity());
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            boolean shares = p == killer || fought != null && fought.contains(p.getUUID()) && p.level() == level
                    && p.distanceToSqr(boss) < ContinentRules.SHARE_RADIUS * ContinentRules.SHARE_RADIUS;
            if (shares && ContinentProgress.open(p, r.number())) ContinentProgress.beat(p, r, boss.getType());
        }
    }

    static void clear() {
        FOUGHT.clear();
        TOLD.clear();
    }
}
