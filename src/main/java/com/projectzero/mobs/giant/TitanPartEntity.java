package com.projectzero.mobs.giant;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.entity.PartEntity;

/**
 * One multipart hitbox zone of {@link SkyridgeColossusEntity} (DESIGN-DOCUMENT.md §24b) so players
 * can target its grounded ankles, pinned slam-hand weak point, torso, or crown sigil accurately.
 */
public class TitanPartEntity extends PartEntity<SkyridgeColossusEntity> {
    public enum Role {
        FOOT,
        TORSO,
        HAND,
        CROWN
    }

    public final String partName;
    public final Role role;
    private final EntityDimensions size;

    public TitanPartEntity(SkyridgeColossusEntity parent, String partName, Role role, float width, float height) {
        super(parent);
        this.partName = partName;
        this.role = role;
        this.size = EntityDimensions.scalable(width, height);
        this.refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return true;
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
