package com.projectzero.den;

import com.projectzero.ProjectZero;
import com.projectzero.den.block.*;
import com.projectzero.materials.MaterialItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Blocks, monster parts and spawn eggs of the den gates (DESIGN-DOCUMENT §9d), with their creative tab.
 * Textures, models and data: tools/textures/den_blocks.py.
 */
public final class DenBlocks {
    private DenBlocks() {}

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

    // ---------------------------------------------------------------- Amber Nest
    public static final RegistryObject<Block> CHEWED_EARTH = block("chewed_earth", () -> new Block(of(MapColor.DIRT, 0.9F, SoundType.PACKED_MUD)));
    public static final RegistryObject<Block> BROOD_COMB = block("brood_comb", () -> new Block(of(MapColor.COLOR_ORANGE, 0.6F, SoundType.CORAL_BLOCK)));
    public static final RegistryObject<Block> NEST_AMBER = block("nest_amber", () -> new Block(of(MapColor.GOLD, 1.0F, SoundType.AMETHYST).lightLevel(s -> 13)));
    public static final RegistryObject<Block> NEST_RESIN = block("nest_resin", () -> new FloorPatchBlock(
            of(MapColor.COLOR_ORANGE, 0.2F, SoundType.HONEY_BLOCK).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY), true));
    public static final RegistryObject<Block> BROOD_EGG = block("brood_egg", () -> new BroodEggBlock(
            of(MapColor.SAND, 0.4F, SoundType.SLIME_BLOCK).noOcclusion().lightLevel(s -> 4).pushReaction(PushReaction.DESTROY)));

    // ---------------------------------------------------------------- Pale Hollow
    public static final RegistryObject<Block> WEBBED_STONE = block("webbed_stone", () -> new Block(of(MapColor.DEEPSLATE, 1.6F, SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SILK_BALE = block("silk_bale", () -> new Block(of(MapColor.WOOL, 0.8F, SoundType.WOOL)));
    public static final RegistryObject<Block> GLOW_SILK = block("glow_silk", () -> new Block(of(MapColor.COLOR_LIGHT_BLUE, 0.8F, SoundType.WOOL).lightLevel(s -> 13)));
    public static final RegistryObject<Block> SILK_COCOON = block("silk_cocoon", () -> new SilkCocoonBlock(of(MapColor.WOOL, 0.6F, SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> SILK_DRAPE = block("silk_drape", () -> new SilkDrapeBlock(
            of(MapColor.WOOL, 0.1F, SoundType.WOOL).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));

    // ---------------------------------------------------------------- Serpent Mire
    public static final RegistryObject<Block> COIL_STONE = block("coil_stone", () -> new Block(of(MapColor.WARPED_NYLIUM, 1.6F, SoundType.DEEPSLATE_BRICKS).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> COIL_CARVING = block("coil_carving", () -> new Block(of(MapColor.WARPED_NYLIUM, 1.6F, SoundType.DEEPSLATE_BRICKS)
            .requiresCorrectToolForDrops().lightLevel(s -> 5)));
    public static final RegistryObject<Block> MIRE_LAMP = block("mire_lamp", () -> new Block(of(MapColor.EMERALD, 0.5F, SoundType.GLASS).lightLevel(s -> 14)));
    public static final RegistryObject<Block> SHED_SKIN = block("shed_skin", () -> new FloorPatchBlock(
            of(MapColor.SAND, 0.1F, SoundType.AZALEA_LEAVES).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY), false));
    public static final RegistryObject<Block> SERPENT_IDOL = block("serpent_idol", () -> new SerpentIdolBlock(
            of(MapColor.COLOR_BROWN, 2.0F, SoundType.COPPER).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 6)));

    // ---------------------------------------------------------------- Orc Warhold
    public static final RegistryObject<Block> PALISADE = block("palisade", () -> new PalisadeBlock(of(MapColor.PODZOL, 2.0F, SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> HIDE_WALL = block("hide_wall", () -> new Block(of(MapColor.COLOR_BROWN, 0.8F, SoundType.WOOL)));
    public static final RegistryObject<Block> WAR_BRAZIER = block("war_brazier", () -> new WarBrazierBlock(
            of(MapColor.METAL, 2.0F, SoundType.LANTERN).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 15)));
    public static final RegistryObject<Block> WAR_DRUM = block("war_drum", () -> new WarDrumBlock(of(MapColor.COLOR_RED, 1.5F, SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Block> WAR_BANNER = block("war_banner", () -> new WarBannerBlock(
            of(MapColor.COLOR_RED, 0.5F, SoundType.WOOL).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));

    // ---------------------------------------------------------------- what the monsters leave
    public static final RegistryObject<Item> AMBERJAW_PLATE = part("amberjaw_plate");
    public static final RegistryObject<Item> ACID_GLAND = part("acid_gland");
    public static final RegistryObject<Item> QUEEN_AMBER = part("queen_amber");
    public static final RegistryObject<Item> HEIR_BLADE = part("heir_blade");
    public static final RegistryObject<Item> STALKER_EYE = part("stalker_eye");
    public static final RegistryObject<Item> PALE_SILK = part("pale_silk");
    public static final RegistryObject<Item> ADDER_FANG = part("adder_fang");
    public static final RegistryObject<Item> RING_SCALE = part("ring_scale");
    public static final RegistryObject<Item> DRUM_HIDE = part("drum_hide");
    public static final RegistryObject<Item> HIGHCALLER_HORN = part("highcaller_horn");

    static {
        egg("amberjaw_worker", DenEntities.AMBERJAW_WORKER, 0x6E3A24, 0xF0A030);
        egg("amberjaw_soldier", DenEntities.AMBERJAW_SOLDIER, 0x4A241C, 0xF0A030);
        egg("amberjaw_spitter", DenEntities.AMBERJAW_SPITTER, 0x6E3A24, 0xA8D84A);
        egg("amberjaw_drone", DenEntities.AMBERJAW_DRONE, 0x6E3A24, 0xF4E4B8);
        egg("ossara", DenEntities.OSSARA, 0x3C1A18, 0xFFC04A);
        egg("veyrax", DenEntities.VEYRAX, 0x241A20, 0xFFB040);
        egg("webstalker", DenEntities.WEBSTALKER, 0x4A4656, 0x4ABEA4);
        egg("velmira", DenEntities.VELMIRA, 0xD8D4DC, 0x4AAED8);
        egg("mire_adder", DenEntities.MIRE_ADDER, 0x4A5E34, 0xC8B048);
        egg("sythra", DenEntities.SYTHRA, 0x1E3A40, 0x48A8FF);
        egg("orc_drummer", DenEntities.ORC_DRUMMER, 0x5A6E44, 0x9A2A24);
        egg("urzhak", DenEntities.URZHAK, 0x4E6040, 0xFF8A2A);
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("den", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.projectzero.den"))
            .icon(() -> new ItemStack(BROOD_EGG.get()))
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
}
