package com.projectzero.gates.red;

import com.projectzero.ProjectZero;
import com.projectzero.den.block.FacingBlock;
import com.projectzero.den.block.FloorPatchBlock;
import com.projectzero.materials.MaterialItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Blocks, monster parts and spawn eggs of the later red gate worlds (§28b, §29f), with their creative tab. Art and data: tools/textures/red_world_blocks.py. */
public final class RedBlocks {
    private RedBlocks() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ProjectZero.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ProjectZero.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ProjectZero.MOD_ID);
    private static final List<RegistryObject<Item>> SHOWN = new ArrayList<>();

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
    }

    private static BlockBehaviour.Properties of(MapColor color, float strength, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(strength).sound(sound);
    }

    // ---------------------------------------------------------------- the Underside
    public static final RegistryObject<Block> LATTICE_PLATE = block("lattice_plate", () -> new Block(
            of(MapColor.METAL, 2.2F, SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> HUNG_CABLE = block("hung_cable", () -> new CableBlock(
            of(MapColor.COLOR_BLACK, 0.8F, SoundType.CHAIN).noOcclusion()));
    public static final RegistryObject<Block> CABLE_COIL = block("cable_coil", () -> new RotatedPillarBlock(
            of(MapColor.COLOR_BLACK, 1.4F, SoundType.CHAIN).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CABLE_WINCH = block("cable_winch", () -> new FacingBlock(
            of(MapColor.METAL, 2.2F, SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion(), Block.box(1, 0, 1, 15, 15, 15), true));

    // ---------------------------------------------------------------- the Quiet After
    public static final RegistryObject<Block> PALE_WHEAT = block("pale_wheat", () -> new FloorPatchBlock(
            of(MapColor.SAND, 0.0F, SoundType.CROP).noCollission().noOcclusion().ignitedByLava().offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY), false, 14));
    /** What is left of a field, a road or a wall once nobody remembers what it was. */
    public static final RegistryObject<Block> FADED_TURF = block("faded_turf", () -> new Block(of(MapColor.QUARTZ, 0.6F, SoundType.SAND)));
    public static final RegistryObject<Block> FADED_PLASTER = block("faded_plaster", () -> new Block(
            of(MapColor.QUARTZ, 1.4F, SoundType.CALCITE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> FADED_SHINGLES = block("faded_shingles", () -> new Block(
            of(MapColor.COLOR_LIGHT_BLUE, 1.2F, SoundType.WOOD)));
    public static final RegistryObject<KeepsakeBlock> KEEPSAKE = block("keepsake", () -> new KeepsakeBlock(
            of(MapColor.WOOD, 0.3F, SoundType.WOOD).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY).lightLevel(s -> 6)));

    // ---------------------------------------------------------------- what the monsters leave
    public static final RegistryObject<Item> HUSK_WIRE = part("husk_wire");
    public static final RegistryObject<Item> LENS_SHARD = part("lens_shard");
    public static final RegistryObject<Item> SAINT_HALO = part("saint_halo");
    public static final RegistryObject<Item> PALE_STRAW = part("pale_straw");
    public static final RegistryObject<Item> WIRE_FEATHER = part("wire_feather");
    public static final RegistryObject<Item> FADED_PHOTO = part("faded_photo");
    public static final RegistryObject<Item> KEEPERS_BELL = part("keepers_bell");

    static {
        egg("lattice_husk", RedEntities.LATTICE_HUSK, 0x92908E, 0x28292E);
        egg("lamp_husk", RedEntities.LAMP_HUSK, 0x34363E, 0xFFF0CE);
        egg("wire_crawler", RedEntities.WIRE_CRAWLER, 0x34363E, 0xA86842);
        egg("suspended_saint", RedEntities.SUSPENDED_SAINT, 0xACA8A0, 0xCEB276);
        egg("pale_walker", RedEntities.PALE_WALKER, 0xB8BEC8, 0xE8DAAC);
        egg("wire_shrike", RedEntities.WIRE_SHRIKE, 0xD6D6DC, 0x848898);
        egg("last_keeper", RedEntities.LAST_KEEPER, 0x4A5668, 0xD6F0FF);
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("red_worlds", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.projectzero.red_worlds"))
            .icon(() -> new ItemStack(SAINT_HALO.get()))
            .displayItems((params, out) -> SHOWN.forEach(i -> out.accept(i.get())))
            .build());

    private static <T extends Block> RegistryObject<T> block(String id, Supplier<T> make) {
        RegistryObject<T> made = BLOCKS.register(id, make);
        SHOWN.add(ITEMS.register(id, () -> new BlockItem(made.get(), new Item.Properties())));
        return made;
    }

    private static RegistryObject<Item> part(String id) {
        RegistryObject<Item> made = ITEMS.register(id, () -> new MaterialItem(new Item.Properties(), "tooltip.projectzero.source." + id));
        SHOWN.add(made);
        return made;
    }

    private static void egg(String id, Supplier<? extends EntityType<? extends Mob>> type, int shell, int spots) {
        SHOWN.add(ITEMS.register(id + "_spawn_egg", () -> new ForgeSpawnEggItem(type, shell, spots, new Item.Properties())));
    }

    /** A steel cable, straight along its axis; you can climb the ones that hang. */
    private static final class CableBlock extends RotatedPillarBlock {
        private static final VoxelShape Y = Block.box(6.5, 0, 6.5, 9.5, 16, 9.5), X = Block.box(0, 6.5, 6.5, 16, 9.5, 9.5), Z = Block.box(6.5, 6.5, 0, 9.5, 9.5, 16);

        CableBlock(BlockBehaviour.Properties p) { super(p); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, net.minecraft.core.BlockPos p, CollisionContext c) {
            return switch (s.getValue(AXIS)) { case X -> X; case Z -> Z; default -> Y; };
        }

        @Override protected VoxelShape getOcclusionShape(BlockState s, BlockGetter l, net.minecraft.core.BlockPos p) { return Shapes.empty(); }
        @Override public boolean isLadder(BlockState s, net.minecraft.world.level.LevelReader l, net.minecraft.core.BlockPos p, net.minecraft.world.entity.LivingEntity e) { return s.getValue(AXIS) == net.minecraft.core.Direction.Axis.Y; }
    }
}
