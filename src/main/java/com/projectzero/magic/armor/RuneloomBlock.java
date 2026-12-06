package com.projectzero.magic.armor;

import com.mojang.serialization.MapCodec;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.MagicRules;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.skills.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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

import java.util.ArrayList;
import java.util.List;

/**
 * The Runeloom (MAGIC-COMBAT-PLAN §10h): the robe workstation. Hold a robe piece in the main hand and
 * right-click with the reagent in the off-hand:
 * <ul>
 *   <li>school rune: convert the piece to that school (keeps dye, stitches, woven spell; + 1 shard)</li>
 *   <li>Awakening Shard: raise a school piece to Ascendant (+ 8 Mana Crystal Shards)</li>
 *   <li>4 iron ingots: Battlemage plates (Medium weight, more armor)</li>
 *   <li>a stitch: sew it into a free socket (3 per piece)</li>
 *   <li>Unpicking Needle: take every stitch out and get them back</li>
 *   <li>nothing, sneaking: hat/hood toggle on a hat, or pick a spell to weave into a robe top</li>
 * </ul>
 * TODO(M11): the Tailor at the mage tower runs these too.
 */
public class RuneloomBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<RuneloomBlock> CODEC = simpleCodec(RuneloomBlock::new);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 14, 15);

    public RuneloomBlock(Properties props) {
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
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !MageArmor.isMage(stack)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
        ServerPlayer p = (ServerPlayer) player;
        String msg = work(p, stack, p.getOffhandItem());
        if (msg != null) p.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.RED), true);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable("block.projectzero.runeloom.help").withStyle(ChatFormatting.AQUA), false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Does one Runeloom job. Returns an error message, or null when something was done. */
    private static @Nullable String work(ServerPlayer p, ItemStack piece, ItemStack off) {
        MageSet set = MageArmor.set(piece);
        Item o = off.getItem();
        if (o == ModItems.SCHOOL_RUNE.get()) {
            if (set == MageSet.HEDGE) return "Hedge-mage rags can't be converted. Use Apprentice robes.";
            MagicElement el = MagicElement.byName(off.getOrDefault(ModDataComponents.RUNE_ELEMENT.get(), "arcane"));
            MageSet to = MageSet.of(el == null ? MagicElement.ARCANE : el);
            if (to == set) return "It is already a " + to.id() + " piece.";
            if (!pay(p, ModItems.MANA_CRYSTAL_SHARD.get(), MagicRules.CONVERT_SHARDS)) return "Needs " + MagicRules.CONVERT_SHARDS + " Mana Crystal Shard.";
            off.shrink(1);
            MageArmor.applySet(piece, to);
            return done(p, Component.translatable("block.projectzero.runeloom.converted", Component.translatable("mage_set.projectzero." + to.id())));
        }
        if (o == ModItems.AWAKENING_SHARD.get()) {
            if (!set.isSchool()) return "Only school robes can become Ascendant.";
            if (MageArmor.ascendant(piece)) return "It is already Ascendant.";
            if (!pay(p, ModItems.MANA_CRYSTAL_SHARD.get(), MagicRules.ASCEND_SHARDS)) return "Needs " + MagicRules.ASCEND_SHARDS + " Mana Crystal Shards.";
            off.shrink(1);
            piece.set(ModDataComponents.MAGE_ASCENDANT.get(), true);
            return done(p, Component.translatable("block.projectzero.runeloom.ascended"));
        }
        if (o == Items.IRON_INGOT) {
            if (!(piece.getItem() instanceof MageArmorItem)) return "Battlemage plates go on robe pieces, not mantles or capes.";
            if (MageArmor.battlemage(piece)) return "It already has plates.";
            if (off.getCount() < MagicRules.BATTLEMAGE_INGOTS) return "Needs " + MagicRules.BATTLEMAGE_INGOTS + " iron ingots in the off-hand.";
            off.shrink(MagicRules.BATTLEMAGE_INGOTS);
            piece.set(ModDataComponents.MAGE_BATTLEMAGE.get(), true);
            return done(p, Component.translatable("block.projectzero.runeloom.battlemage"));
        }
        String stitch = stitchId(off);
        if (stitch != null) {
            if (set == MageSet.HEDGE) return "Hedge-mage rags have no sockets.";
            List<String> list = new ArrayList<>(MageArmor.stitches(piece));
            if (list.size() >= MagicRules.STITCH_SOCKETS) return "All " + MagicRules.STITCH_SOCKETS + " sockets are full. Use an Unpicking Needle.";
            list.add(stitch);
            off.shrink(1);
            MageArmor.setStitches(piece, list);
            return done(p, Component.translatable("block.projectzero.runeloom.stitched", MageArmor.stitchName(stitch)));
        }
        if (o == ModItems.UNPICKING_NEEDLE.get()) {
            List<String> list = MageArmor.stitches(piece);
            if (list.isEmpty()) return "There are no stitches to take out.";
            for (String s : list) give(p, stitchItem(s));
            MageArmor.setStitches(piece, List.of());
            off.hurtAndBreak(1, p, net.minecraft.world.entity.EquipmentSlot.OFFHAND);
            return done(p, Component.translatable("block.projectzero.runeloom.unpicked", list.size()));
        }
        if (off.isEmpty() && p.isShiftKeyDown()) {
            if (piece.getItem() instanceof ArmorItem a && a.getType() == ArmorItem.Type.HELMET) {
                boolean hood = !MageArmor.hood(piece);
                piece.set(ModDataComponents.MAGE_HOOD.get(), hood);
                return done(p, Component.translatable(hood ? "block.projectzero.runeloom.hood" : "block.projectzero.runeloom.hat"));
            }
            if (piece.getItem() instanceof ArmorItem a && a.getType() == ArmorItem.Type.CHESTPLATE) {
                if (set == MageSet.HEDGE) return "Hedge-mage rags can't hold a woven spell.";
                offerWeave(p);
                return null;
            }
        }
        return "Hold the reagent in your off-hand. Right-click the Runeloom with an empty hand for help.";
    }

    private static void offerWeave(ServerPlayer p) {
        PlayerSkills data = SkillService.get(p);
        MutableComponent line = Component.translatable("block.projectzero.runeloom.weave_pick", MagicRules.WEAVE_SHARDS)
                .withStyle(ChatFormatting.AQUA);
        int n = 0;
        for (Skill s : SkillRegistry.all()) {
            if (!s.isSpell() || !data.hasLearned(s.id())) continue;
            if (s.spell().role() == com.projectzero.magic.SpellSpec.Role.ULTIMATE) continue;
            line.append(Component.literal(" [").withStyle(ChatFormatting.GRAY))
                    .append(s.displayName().copy().withStyle(st -> st.withColor(ChatFormatting.GOLD)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/pz magic weave " + s.id()))))
                    .append(Component.literal("]").withStyle(ChatFormatting.GRAY));
            n++;
        }
        if (n == 0) line = Component.literal("You know no spell to weave yet.").withStyle(ChatFormatting.GRAY);
        p.sendSystemMessage(line);
    }

    /** /pz magic weave: near a Runeloom, holding a robe top, pays 2 shards. Returns an error or null. */
    public static @Nullable String weave(ServerPlayer p, ResourceLocation spell) {
        if (!nearLoom(p)) return "Stand at a Runeloom.";
        ItemStack piece = p.getMainHandItem();
        if (!(piece.getItem() instanceof ArmorItem a) || a.getType() != ArmorItem.Type.CHESTPLATE || !(piece.getItem() instanceof MageArmorItem)) {
            return "Hold a robe top in your main hand.";
        }
        if (MageArmor.set(piece) == MageSet.HEDGE) return "Hedge-mage rags can't hold a woven spell.";
        Skill s = SkillRegistry.get(spell);
        if (s == null || !s.isSpell() || !SkillService.get(p).hasLearned(spell)) return "You don't know that spell.";
        if (s.spell().role() == com.projectzero.magic.SpellSpec.Role.ULTIMATE) return "Ultimates can't be woven.";
        if (!pay(p, ModItems.MANA_CRYSTAL_SHARD.get(), MagicRules.WEAVE_SHARDS)) return "Needs " + MagicRules.WEAVE_SHARDS + " Mana Crystal Shards.";
        piece.set(ModDataComponents.WOVEN_SPELL.get(), spell);
        done(p, Component.translatable("block.projectzero.runeloom.woven", s.displayName()));
        return null;
    }

    private static boolean nearLoom(ServerPlayer p) {
        BlockPos c = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-5, -2, -5), c.offset(5, 2, 5))) {
            if (p.level().getBlockState(pos).getBlock() instanceof RuneloomBlock) return true;
        }
        return false;
    }

    private static @Nullable String stitchId(ItemStack off) {
        Item o = off.getItem();
        if (o == ModItems.MANA_STITCH.get()) return "mana";
        if (o == ModItems.SWIFTWEAVE_STITCH.get()) return "swiftweave";
        if (o == ModItems.WARDTHREAD_STITCH.get()) return "wardthread";
        if (o == ModItems.SCHOOL_STITCH.get()) return "school:" + off.getOrDefault(ModDataComponents.RUNE_ELEMENT.get(), "arcane");
        return null;
    }

    private static ItemStack stitchItem(String id) {
        if (id.startsWith("school:")) {
            ItemStack s = new ItemStack(ModItems.SCHOOL_STITCH.get());
            s.set(ModDataComponents.RUNE_ELEMENT.get(), id.substring(7));
            return s;
        }
        return new ItemStack(switch (id) {
            case "mana" -> ModItems.MANA_STITCH.get();
            case "swiftweave" -> ModItems.SWIFTWEAVE_STITCH.get();
            default -> ModItems.WARDTHREAD_STITCH.get();
        });
    }

    /** Takes {@code n} of {@code item} from the inventory (free in creative). */
    public static boolean pay(ServerPlayer p, Item item, int n) {
        if (p.getAbilities().instabuild) return true;
        int have = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(item)) have += s.getCount();
        }
        if (have < n) return false;
        int left = n;
        for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.is(item)) continue;
            int take = Math.min(left, s.getCount());
            s.shrink(take);
            left -= take;
        }
        return true;
    }

    private static void give(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) p.drop(s, false);
    }

    private static @Nullable String done(ServerPlayer p, Component what) {
        p.displayClientMessage(what.copy().withStyle(ChatFormatting.AQUA), true);
        // TODO(sound): our own loom clack and thread shimmer.
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 1.0F, 1.1F);
        return null;
    }
}
