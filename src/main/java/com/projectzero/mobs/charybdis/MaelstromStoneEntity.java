package com.projectzero.mobs.charybdis;

import com.projectzero.registry.ModEntities;
import com.projectzero.sea.swell.SeaService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A boulder out of Charybdis' throat (DESIGN-DOCUMENT §36o). It flies a clean arc and bursts on the sea, a ship or the shore. */
public class MaelstromStoneEntity extends Projectile {
    public MaelstromStoneEntity(EntityType<? extends MaelstromStoneEntity> type, Level level) {
        super(type, level);
    }

    /** Thrown from {@code from} so that it comes down on {@code to} after {@link CharybdisRules#STONE_FLIGHT} ticks. */
    static void hurl(ServerLevel level, CharybdisEntity by, Vec3 from, Vec3 to) {
        MaelstromStoneEntity stone = new MaelstromStoneEntity(ModEntities.MAELSTROM_STONE.get(), level);
        int n = CharybdisRules.STONE_FLIGHT;
        Vec3 d = to.subtract(from);
        stone.setOwner(by);
        stone.setPos(from);
        stone.setDeltaMovement(d.x / n, d.y / n + CharybdisRules.STONE_GRAVITY * (n - 1) * 0.5, d.z / n);
        level.addFreshEntity(stone);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        Vec3 v = this.getDeltaMovement();
        if (this.level() instanceof ServerLevel level) {
            HitResult hit = v.y < 0 ? ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity) : null;
            SeaService.Sea sea = SeaService.of(level);
            boolean wet = v.y < 0 && sea != null && sea.here(getX(), getZ()) && getY() <= sea.surface(getX(), getZ()) + 0.4;
            if (wet || hit != null && hit.getType() != HitResult.Type.MISS) {
                if (this.getOwner() instanceof CharybdisEntity by) by.stoneLanded(level, this.position());
                this.discard();
                return;
            }
            if (this.tickCount > 200) this.discard();
        } else if (this.tickCount > 1) {
            for (int i = 0; i < 3; i++) this.level().addParticle(ParticleTypes.FALLING_WATER, true, getX() + random.nextGaussian(), getY() + random.nextGaussian(), getZ() + random.nextGaussian(), 0, 0, 0);
            this.level().addParticle(ParticleTypes.CLOUD, true, getX(), getY(), getZ(), 0, 0, 0);
        }
        this.setPos(this.position().add(v));
        this.setDeltaMovement(v.x, v.y - CharybdisRules.STONE_GRAVITY, v.z);
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return !(e instanceof CharybdisEntity) && !(e instanceof com.projectzero.mobs.boss.BossHitPart<?>) && super.canHitEntity(e);
    }

    @Override public boolean shouldRenderAtSqrDistance(double distSq) { return distSq < 200.0 * 200.0; }
}
