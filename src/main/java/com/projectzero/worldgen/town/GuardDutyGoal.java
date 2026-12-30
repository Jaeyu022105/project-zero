package com.projectzero.worldgen.town;

import com.projectzero.npc.anim.NpcAnimId;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Town and station guards fight what comes into town (DESIGN-DOCUMENT.md §16b). They cannot die, but they can be
 * beaten back: after {@link TownServiceRules#GUARD_ENDURANCE} damage a guard has to catch their breath, so a gate
 * break still needs hunters. Only runs near a player and never follows far from the post.
 */
final class GuardDutyGoal extends Goal {
    private final TownsfolkEntity guard;
    private @Nullable Monster target;
    private int cooldown;
    private int swing;
    private int hitIn = -1;
    private int repath;

    GuardDutyGoal(TownsfolkEntity guard) {
        this.guard = guard;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!guard.isGuard() || guard.isWinded()) return false;
        if (--cooldown > 0) return false;
        cooldown = TownServiceRules.GUARD_LOOK_TICKS;
        if (guard.level().getNearestPlayer(guard, 64.0) == null) return false;
        target = findTarget();
        return target != null;
    }

    private @Nullable Monster findTarget() {
        double r = TownServiceRules.GUARD_SIGHT;
        Monster best = null;
        double bestD = Double.MAX_VALUE;
        for (Monster m : guard.level().getEntitiesOfClass(Monster.class, guard.getBoundingBox().inflate(r, 6, r), this::enemy)) {
            double d = guard.distanceToSqr(m);
            if (d < bestD && guard.hasLineOfSight(m)) {
                best = m;
                bestD = d;
            }
        }
        return best;
    }

    private boolean enemy(Monster m) {
        if (!m.isAlive() || m.isNoAi() || m.isInvulnerable()) return false;
        if (m instanceof OwnableEntity o && o.getOwnerUUID() != null) return false;
        if (m instanceof NeutralMob n && !n.isAngry()) return false;
        BlockPos post = guard.npcPlaces().workplace();
        return post == null || post.distSqr(m.blockPosition()) < TownServiceRules.GUARD_LEASH * TownServiceRules.GUARD_LEASH;
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && enemy(target) && !guard.isWinded()
                && guard.distanceToSqr(target) < TownServiceRules.GUARD_SIGHT * TownServiceRules.GUARD_SIGHT * 2.0;
    }

    @Override
    public void start() {
        if (guard.isSleeping()) guard.stopSleeping();
        guard.drawWeapon();
        guard.playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 0.7F, 1.1F);
        swing = 6;
        hitIn = -1;
        repath = 0;
    }

    @Override
    public void stop() {
        target = null;
        guard.getNavigation().stop();
        if (!guard.isForcedAnim()) guard.setSyncedAnim(NpcAnimId.NONE);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (target == null) return;
        guard.getLookControl().setLookAt(target, 40.0F, 40.0F);
        double reach = 2.0 + target.getBbWidth() * 0.5;
        boolean close = guard.distanceToSqr(target) < reach * reach;
        if (close) guard.getNavigation().stop();
        else if (--repath <= 0) {
            repath = 10;
            guard.getNavigation().moveTo(target, TownServiceRules.GUARD_CHASE_SPEED);
        }
        if (swing > 0) swing--;
        if (hitIn >= 0 && hitIn-- == 0 && guard.distanceToSqr(target) < (reach + 0.8) * (reach + 0.8)) {
            target.hurt(guard.damageSources().mobAttack(guard), TownServiceRules.guardDamage(guard.townTier()));
            guard.playSound(SoundEvents.PLAYER_ATTACK_STRONG, 0.6F, 0.95F + guard.getRandom().nextFloat() * 0.1F);
        }
        if (close && swing == 0) {
            swing = TownServiceRules.GUARD_SWING_TICKS;
            hitIn = 6;
            boolean heavy = guard.getRandom().nextInt(4) == 0;
            if (!guard.isForcedAnim()) guard.playTimedAnim(heavy ? NpcAnimId.COMBAT_ATTACK_HEAVY : NpcAnimId.COMBAT_ATTACK_SWORD, 14);
        }
    }
}
