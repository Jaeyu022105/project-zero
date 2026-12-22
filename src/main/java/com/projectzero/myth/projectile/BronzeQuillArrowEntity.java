package com.projectzero.myth.projectile;

import com.projectzero.myth.MythEntities;
import com.projectzero.myth.MythRules;
import com.projectzero.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Projectile fired by players using Bronze Quill Arrows or by Shrikeflock volleys (§33e). */
public class BronzeQuillArrowEntity extends AbstractArrow {
    public BronzeQuillArrowEntity(EntityType<? extends BronzeQuillArrowEntity> type, Level level) {
        super(type, level);
        this.setBaseDamage(MythRules.BRONZE_QUILL_ARROW_DAMAGE);
    }

    public BronzeQuillArrowEntity(Level level, double x, double y, double z, ItemStack pickup, @Nullable ItemStack weapon) {
        super(MythEntities.BRONZE_QUILL_ARROW.get(), x, y, z, level, pickup, weapon);
        this.setBaseDamage(MythRules.BRONZE_QUILL_ARROW_DAMAGE);
    }

    public BronzeQuillArrowEntity(Level level, LivingEntity shooter, ItemStack pickup, @Nullable ItemStack weapon) {
        super(MythEntities.BRONZE_QUILL_ARROW.get(), shooter, level, pickup, weapon);
        this.setBaseDamage(MythRules.BRONZE_QUILL_ARROW_DAMAGE);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.BRONZE_QUILL_ARROW.get());
    }
}
