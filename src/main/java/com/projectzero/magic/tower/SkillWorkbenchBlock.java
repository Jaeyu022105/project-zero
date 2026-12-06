package com.projectzero.magic.tower;

import com.mojang.serialization.MapCodec;
import com.projectzero.magic.MageProgress;
import com.projectzero.magic.MagicRules;
import com.projectzero.magic.armor.RuneloomBlock;
import com.projectzero.registry.ModItems;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.skills.SkillbookItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Skill Workbench (MAGIC-COMBAT-PLAN §10e): binds an enemy spell the player has deciphered (Spell
 * Analysis) into a skillbook of the matching player spell, for Mana Crystal Shards. Right-click lists
 * what can be bound; each entry runs {@code /pz magic workbench <mob/attack>}.
 */
public class SkillWorkbenchBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<SkillWorkbenchBlock> CODEC = simpleCodec(SkillWorkbenchBlock::new);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);

    public SkillWorkbenchBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer p) {
            p.sendSystemMessage(Component.translatable("block.projectzero.skill_workbench.help", MagicRules.WORKBENCH_SHARDS)
                    .withStyle(ChatFormatting.AQUA));
            int shown = 0;
            for (Map.Entry<String, String> e : MagicRules.WORKBENCH_SPELLS.entrySet()) {
                String[] k = e.getKey().split("/", 2);
                if (!MageProgress.deciphered(p, k[0], k[1])) continue;
                Skill s = SkillRegistry.get(ResourceLocation.parse(e.getValue()));
                if (s == null) continue;
                p.sendSystemMessage(Component.literal("  » ").withStyle(ChatFormatting.DARK_AQUA)
                        .append(s.displayName().copy().withStyle(style -> style.withColor(ChatFormatting.AQUA).withUnderlined(true)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/pz magic workbench " + e.getKey()))
                                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, s.description()))))
                        .append(Component.literal("  (" + e.getKey() + ")").withStyle(ChatFormatting.DARK_GRAY)));
                shown++;
            }
            if (shown == 0) {
                p.sendSystemMessage(Component.translatable("block.projectzero.skill_workbench.none").withStyle(ChatFormatting.GRAY));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static boolean nearBench(ServerPlayer p) {
        BlockPos c = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-5, -2, -5), c.offset(5, 2, 5))) {
            if (p.level().getBlockState(pos).getBlock() instanceof SkillWorkbenchBlock) return true;
        }
        return false;
    }

    /** Binds the deciphered enemy spell {@code key} ("mob/attack") into a skillbook. Returns an error, or null. */
    public static @Nullable String bind(ServerPlayer p, String key) {
        if (!nearBench(p)) return "Stand at a Skill Workbench.";
        String spell = MagicRules.WORKBENCH_SPELLS.get(key.trim());
        if (spell == null) return "That spell can't be bound.";
        String[] k = key.trim().split("/", 2);
        if (!MageProgress.deciphered(p, k[0], k[1])) return "Decipher it first (Perfect Ward, Counterseal or take its hits).";
        if (!RuneloomBlock.pay(p, ModItems.MANA_CRYSTAL_SHARD.get(), MagicRules.WORKBENCH_SHARDS)) {
            return "Binding costs " + MagicRules.WORKBENCH_SHARDS + " Mana Crystal Shards.";
        }
        ItemStack book = SkillbookItem.createFor(ResourceLocation.parse(spell));
        if (!p.getInventory().add(book)) p.drop(book, false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.9F, 1.1F);
        p.sendSystemMessage(Component.translatable("block.projectzero.skill_workbench.bound", book.getHoverName())
                .withStyle(ChatFormatting.AQUA));
        return null;
    }
}
