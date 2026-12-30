package com.projectzero.mobs.longbeast;

import com.projectzero.combat.BossAffinity;
import com.projectzero.lairs.ArenaRules;
import com.projectzero.gates.BossArenaLockService;
import com.projectzero.lairs.LairLord;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** A {@link LongBeastEntity} that is a boss with a lair in the open: the bar, the arena, three phases and the reset. */
public abstract class LongBossEntity extends LongBeastEntity implements LairLord {
    protected final ServerBossEvent bossEvent;
    private final BossAffinity.Kind kind;

    protected LongBossEntity(EntityType<? extends Monster> type, Level level, LongShape shape, int xp, BossEvent.BossBarColor bar, BossAffinity.Kind kind) {
        super(type, level, shape, xp);
        this.kind = kind;
        this.bossEvent = new ServerBossEvent(this.getDisplayName(), bar, BossEvent.BossBarOverlay.NOTCHED_6);
        this.getPersistentData().putString("pz_boss_kind", kind.name());
    }

    protected abstract double arenaRadius();

    /** The share of its health at which phase two and phase three begin. */
    protected abstract float phaseTwoAt();
    protected abstract float phaseThreeAt();

    protected int rageTicks() {
        return 70;
    }

    protected String messageKey(String what) {
        return "message.projectzero." + enemyMobKey() + "." + what;
    }

    /** Runs the arena, the bar and the phases; then the attacks. */
    @Override
    protected void tickBeast(ServerLevel level) {
        if (BossArenaLockService.getOpenArena(this.getUUID()) == null) {
            BossArenaLockService.registerOpenArena(this, homeCentre(), arenaRadius(), ArenaRules.OPEN_ARENA_RESET_GRACE_TICKS, bossEvent);
        }
        BossArenaLockService.tickOpenArena(level, this, () -> resetLairFight(home));
        float hp = this.getHealth() / this.getMaxHealth();
        if (this.tickCount % 5 == 0) {
            bossEvent.setName(this.getDisplayName());
            bossEvent.setProgress(Mth.clamp(hp, 0F, 1F));
        }
        if (this.tickCount % 10 == 0) seek(level);
        int due = hp <= phaseThreeAt() ? 3 : hp <= phaseTwoAt() ? 2 : 1;
        if (due > bossPhase() && attackController.isIdle()) nextPhase(level);
        tickAttacks(level);
    }

    /** It feels whoever comes into its water, seen or not: the nearest one in the arena. */
    private void seek(ServerLevel level) {
        LivingEntity now = this.getTarget();
        if (now != null && now.isAlive() && now.level() == level && now.position().subtract(homeCentre()).multiply(1, 0, 1).length() <= arenaRadius()) return;
        ServerPlayer best = null;
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || p.position().subtract(homeCentre()).multiply(1, 0, 1).length() > arenaRadius()) continue;
            if (best == null || p.distanceToSqr(this) < best.distanceToSqr(this)) best = p;
        }
        this.setTarget(best);
    }

    protected void nextPhase(ServerLevel level) {
        int phase = bossPhase() + 1;
        setBossPhase(phase);
        attackController.startTransition(rageTicks());
        refillPoise();
        level.playSound(null, this.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 6.0F, 0.6F);
        level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 5.0F, 0.5F);
        tell(level, homeCentre(), arenaRadius(), messageKey(phase == 2 ? "phase_two" : "phase_three"));
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.setHealth(this.getMaxHealth());
        setBossPhase(1);
        this.setTarget(null);
        this.attackController.reset();
        refillPoise();
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (name != null && bossEvent != null) bossEvent.setName(name);
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        closeArena();
    }

    @Override
    public void remove(RemovalReason reason) {
        closeArena();
        super.remove(reason);
    }

    private void closeArena() {
        if (this.level() instanceof ServerLevel level) {
            bossEvent.removeAllPlayers();
            BossArenaLockService.unregisterOpenArena(level, this.getUUID());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.getPersistentData().putString("pz_boss_kind", kind.name());
        if (this.hasCustomName()) bossEvent.setName(this.getDisplayName());
    }
}
