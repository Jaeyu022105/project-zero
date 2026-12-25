package com.projectzero.registry;

import com.projectzero.city.FacingPropBlock;
import com.projectzero.city.VendingMachineBlock;
import com.projectzero.city.transit.CattleGuardBlock;
import com.projectzero.city.transit.DrinkItem;
import com.projectzero.city.transit.ElevatorBaseBlock;
import com.projectzero.city.transit.ElevatorDoorBlock;
import com.projectzero.city.transit.ElevatorPanelBlock;
import com.projectzero.city.transit.ElevatorShaftBlock;
import com.projectzero.city.transit.EscalatorBlock;
import com.projectzero.city.transit.EscalatorLandingBlock;
import com.projectzero.city.transit.TactilePavingBlock;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import com.projectzero.transport.track.SwitchStandBlock;
import com.projectzero.transport.track.TrackBendBlock;
import com.projectzero.transport.track.TrackBlock;
import com.projectzero.transport.track.TrackSignalBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Escalators, elevators, vending machines and station fittings of the modern cities (DESIGN-DOCUMENT §37).
 * Art and data come from {@code tools/textures/transit_blocks.py}.
 */
public final class ModTransit {
    private ModTransit() {}

    public static void init() {}

    private static final List<RegistryObject<Item>> ITEMS = new ArrayList<>();

    private static BlockBehaviour.Properties track() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PODZOL).strength(0.9F).sound(net.minecraft.world.level.block.SoundType.METAL)
                .noOcclusion().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false);
    }

    private static BlockBehaviour.Properties steel(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(3.0F, 6.0F).sound(SoundType.METAL)
                .requiresCorrectToolForDrops().noOcclusion().pushReaction(PushReaction.BLOCK);
    }

    public static final RegistryObject<Block> ESCALATOR = block("escalator", () -> new EscalatorBlock(steel(MapColor.METAL)));
    public static final RegistryObject<Block> ESCALATOR_LANDING = block("escalator_landing",
            () -> new EscalatorLandingBlock(steel(MapColor.METAL)));

    public static final RegistryObject<Block> ELEVATOR_BASE = block("elevator_base",
            () -> new ElevatorBaseBlock(steel(MapColor.METAL)));
    /** Lit, so the car is not dark inside on its way up. */
    public static final RegistryObject<Block> ELEVATOR_SHAFT = block("elevator_shaft",
            () -> new ElevatorShaftBlock(steel(MapColor.NONE).strength(1.0F).lightLevel(s -> 11)));
    public static final RegistryObject<Block> ELEVATOR_DOOR = block("elevator_door",
            () -> new ElevatorDoorBlock(steel(MapColor.METAL)));
    public static final RegistryObject<Block> ELEVATOR_PANEL = block("elevator_panel",
            () -> new ElevatorPanelBlock(steel(MapColor.METAL).lightLevel(s -> 3)));

    public static final RegistryObject<Block> TEA_VENDING_MACHINE = block("tea_vending_machine",
            () -> new VendingMachineBlock(steel(MapColor.SNOW).lightLevel(s -> 9), "tea"));
    public static final RegistryObject<Block> SNACK_VENDING_MACHINE = block("snack_vending_machine",
            () -> new VendingMachineBlock(steel(MapColor.COLOR_BLUE).lightLevel(s -> 9), "snacks"));
    public static final RegistryObject<Block> RECYCLING_BIN = block("recycling_bin",
            () -> new FacingPropBlock(steel(MapColor.COLOR_LIGHT_GRAY), new double[][]{{1, 0, 5, 15, 15, 16}}));

    public static final RegistryObject<Block> TACTILE_GUIDE = block("tactile_guide",
            () -> new TactilePavingBlock(steel(MapColor.COLOR_YELLOW).strength(1.8F, 6.0F).sound(SoundType.STONE)));
    public static final RegistryObject<Block> TACTILE_STOP = block("tactile_stop",
            () -> new TactilePavingBlock(steel(MapColor.COLOR_YELLOW).strength(1.8F, 6.0F).sound(SoundType.STONE)));
    public static final RegistryObject<Block> FARE_GATE = block("fare_gate",
            () -> new FacingPropBlock(steel(MapColor.METAL).lightLevel(s -> 5), new double[][]{{5, 0, 0, 11, 16, 16}}));
    public static final RegistryObject<Block> LINE_SIGN = block("line_sign",
            () -> new FacingPropBlock(steel(MapColor.SNOW).lightLevel(s -> 12), new double[][]{{0, 4, 6, 16, 13, 10}}));
    public static final RegistryObject<Block> EXIT_SIGN = block("exit_sign",
            () -> new FacingPropBlock(steel(MapColor.COLOR_YELLOW).lightLevel(s -> 12), new double[][]{{0, 4, 6, 16, 13, 10}}));

    /** Laid at the ends of railway bridges; art and data from {@code tools/textures/railway_blocks.py}. */
    public static final RegistryObject<Block> CATTLE_GUARD = block("cattle_guard",
            () -> new CattleGuardBlock(steel(MapColor.METAL)));
    /** The railway's own track. What it looks like comes from its state (straights) or its block entity (bends, points). */
    public static final RegistryObject<Block> TRACK = block("track", () -> new TrackBlock(track()));
    public static final RegistryObject<Block> TRACK_BEND = ModBlocks.BLOCKS.register("track_bend",
            () -> new TrackBendBlock(track().dynamicShape()));
    /** The lever that throws the points, and the signal in front of them that shows the way they lie. */
    public static final RegistryObject<Block> SWITCH_STAND = block("switch_stand",
            () -> new SwitchStandBlock(steel(MapColor.METAL).noOcclusion().lightLevel(s -> 5)));
    public static final RegistryObject<Block> TRACK_SIGNAL = block("track_signal",
            () -> new TrackSignalBlock(steel(MapColor.METAL).noOcclusion().lightLevel(s -> 7)));
    /** A steel strut from the block's lower back edge to its upper front edge: the slanted beams of truss bridges. */
    public static final RegistryObject<Block> STEEL_BRACE = block("steel_brace",
            () -> new FacingPropBlock(steel(MapColor.METAL), new double[][]{
                    {5, 0, 10, 11, 8, 16}, {5, 4, 4, 11, 12, 12}, {5, 8, 0, 11, 16, 6}}));

    // Sold by the machines. Small food, and the drinks give a short lift.
    public static final RegistryObject<Item> GREEN_TEA_BOTTLE = drink("green_tea_bottle", 1, MobEffects.REGENERATION, 5);
    public static final RegistryObject<Item> BARLEY_TEA_BOTTLE = drink("barley_tea_bottle", 1, MobEffects.FIRE_RESISTANCE, 15);
    public static final RegistryObject<Item> COFFEE_CAN = drink("coffee_can", 1, MobEffects.DIG_SPEED, 45);
    public static final RegistryObject<Item> MELON_SODA_CAN = drink("melon_soda_can", 2, MobEffects.MOVEMENT_SPEED, 30);
    public static final RegistryObject<Item> CORN_SOUP_CAN = drink("corn_soup_can", 5, null, 0);
    public static final RegistryObject<Item> RICE_BALL = item("rice_ball", () -> new Item(food(5, 0.6F, null, 0)));
    public static final RegistryObject<Item> MELON_BREAD = item("melon_bread", () -> new Item(food(6, 0.5F, null, 0)));
    public static final RegistryObject<Item> RICE_CRACKERS = item("rice_crackers", () -> new Item(food(3, 0.4F, null, 0)));

    /** Creative tab order. */
    public static List<RegistryObject<Item>> items() {
        return ITEMS;
    }

    private static RegistryObject<Item> drink(String name, int food, Holder<MobEffect> effect, int seconds) {
        return item(name, () -> new DrinkItem(food(food, 0.3F, effect, seconds).stacksTo(16)));
    }

    private static Item.Properties food(int nutrition, float saturation, Holder<MobEffect> effect, int seconds) {
        FoodProperties.Builder f = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
        if (effect != null) f.alwaysEdible().effect(new MobEffectInstance(effect, seconds * 20, 0), 1.0F);
        return new Item.Properties().food(f.build());
    }

    private static RegistryObject<Item> item(String name, Supplier<Item> make) {
        RegistryObject<Item> i = ModItems.ITEMS.register(name, make);
        ITEMS.add(i);
        return i;
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> make) {
        RegistryObject<Block> b = ModBlocks.BLOCKS.register(name, make);
        item(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }
}
