package com.projectzero.city;

import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/** Item that places a {@link BicycleEntity} in any dimension (§34h). */
public class BicycleItem extends Item {
    public BicycleItem(Properties properties) {
        super(properties);
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(com.projectzero.client.city.BicycleItemRenderer.EXTENSIONS);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockPos spawnPos = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty()
                ? clicked : clicked.relative(face);
        Vec3 pos = new Vec3(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5);

        BicycleEntity bike = ModEntities.BICYCLE.get().create(level);
        if (bike == null) return InteractionResult.FAIL;
        bike.moveTo(pos.x, pos.y, pos.z, context.getHorizontalDirection().toYRot(), 0.0F);
        if (!level.noCollision(bike)) return InteractionResult.FAIL;

        if (!level.isClientSide()) {
            level.addFreshEntity(bike);
            level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
            level.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, spawnPos);
            ItemStack stack = context.getItemInHand();
            if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
