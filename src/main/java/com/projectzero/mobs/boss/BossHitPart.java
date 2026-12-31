package com.projectzero.mobs.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.entity.PartEntity;

/**
 * One extra hitbox of a long-bodied boss (a head out in front, haunches behind), so blows that land on what
 * is drawn actually hit (AGENTS.md §4d: scale the hitbox with the body). Damage goes to the parent through
 * {@link Owner#hurtFromPart}, which applies the part's multiplier.
 */
public class BossHitPart<T extends Mob & BossHitPart.Owner> extends PartEntity<T> {
    /** A boss with extra hitboxes. */
    public interface Owner {
        boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount);

        /** False while blows and clicks should pass through the extra hitboxes, such as a rider's own mount. */
        default boolean partsTouchable() { return true; }
    }

    public final String partName;
    public final float damageMult;
    private final EntityDimensions full;
    private EntityDimensions size;

    public BossHitPart(T parent, String partName, float width, float height, float damageMult) {
        super(parent);
        this.partName = partName;
        this.damageMult = damageMult;
        this.full = this.size = EntityDimensions.scalable(width, height);
        this.refreshDimensions();
    }

    /** For a boss that is not always the same size. */
    public void resize(float share) {
        if (Math.abs(size.width() - full.width() * share) < 0.01F) return;
        this.size = full.scale(share);
        this.refreshDimensions();
    }

    @Override
    public net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        return this.getParent().interact(player, hand);
    }

    /** Moves the part, keeping last-tick positions so it interpolates on the client. */
    public void place(double x, double y, double z) {
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        this.xOld = this.getX();
        this.yOld = this.getY();
        this.zOld = this.getZ();
        this.setPos(x, y, z);
    }

    /** Makes the last-tick position equal the current one, so a part that was just laid out doesn't streak in. */
    public void snapOld() {
        this.xo = this.xOld = this.getX();
        this.yo = this.yOld = this.getY();
        this.zo = this.zOld = this.getZ();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return this.getParent().partsTouchable();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) return false;
        return this.getParent().hurtFromPart(this, source, amount);
    }

    @Override
    public boolean is(Entity other) {
        return this == other || this.getParent() == other;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return this.size;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
