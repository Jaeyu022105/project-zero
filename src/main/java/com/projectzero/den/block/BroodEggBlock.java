package com.projectzero.den.block;

import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRules;
import com.projectzero.gates.GateService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** A clutch of Amberjaw eggs. Brushing past or breaking one may let a worker out. */
public class BroodEggBlock extends Block {
    /** A little inside the block, so that a hunter pressed against the eggs touches them. */
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 13, 15);

    public BroodEggBlock(Properties properties) { super(properties); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        touched(level, pos, entity);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        touched(level, pos, entity);
    }

    private static void touched(Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel sl) || !(entity instanceof Player p) || p.getAbilities().instabuild || p.isSpectator()) return;
        if (p.tickCount % 20 != 0 || level.random.nextFloat() >= DenRules.EGG_TOUCH_HATCH_CHANCE) return;
        burst(sl, pos);
        hatch(sl, pos, p);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel sl && !player.getAbilities().instabuild
                && !EnchantmentHelper.hasTag(player.getMainHandItem(), EnchantmentTags.PREVENTS_BEE_SPAWNS_WHEN_MINING)
                && sl.random.nextFloat() < DenRules.EGG_BREAK_HATCH_CHANCE) {
            hatch(sl, pos, player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** Splits the eggs at {@code pos} open, without deciding what comes out. */
    public static void burst(ServerLevel level, BlockPos pos) {
        BlockState eggs = level.getBlockState(pos);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, eggs), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                24, 0.3, 0.3, 0.3, 0.1);
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1.2F, 0.6F);
    }

    /** A worker crawls out and goes for {@code prey}. Inside a gate it belongs to that gate. */
    private static void hatch(ServerLevel level, BlockPos pos, Player prey) {
        Vec3 at = Vec3.atBottomCenterOf(pos);
        Mob worker = null;
        if (level.dimension().equals(GateService.DUNGEON)) {
            int slot = Math.round(pos.getX() / (float) GateRules.DUNGEON_SLOT_STRIDE);
            var record = DungeonSavedData.get(level).record(slot);
            if (record != null) worker = GateDungeonArena.createGateMonsterOfType(level, slot, record.rank, record.surges,
                    DenEntities.AMBERJAW_WORKER.get(), at, level.random);
        }
        if (worker == null) {
            worker = DenEntities.AMBERJAW_WORKER.get().create(level);
            if (worker == null) return;
            worker.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
        }
        worker.setTarget(prey);
        level.addFreshEntity(worker);
        level.playSound(null, pos, SoundEvents.SILVERFISH_AMBIENT, SoundSource.HOSTILE, 1.2F, 0.7F);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.brood_egg").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
