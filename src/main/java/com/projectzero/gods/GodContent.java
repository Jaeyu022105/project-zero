package com.projectzero.gods;

import com.projectzero.ProjectZero;
import com.projectzero.myth.MythEffects;
import com.projectzero.registry.ModBlockEntities;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModMaterials;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Entities, the seat, trophies, eggs and effects of the gods. Icons: tools/textures/god_items.py. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GodContent {
    private GodContent() {}

    public static final RegistryObject<EntityType<PoseidonEntity>> POSEIDON = god("poseidon", PoseidonEntity::new);
    public static final RegistryObject<EntityType<ThorEntity>> THOR = god("thor", ThorEntity::new);
    public static final RegistryObject<EntityType<AresEntity>> ARES = god("ares", AresEntity::new);
    public static final RegistryObject<EntityType<HelEntity>> HEL = god("hel", HelEntity::new);

    private static <T extends GodEntity> RegistryObject<EntityType<T>> god(String id, EntityType.EntityFactory<T> make) {
        return ModEntities.ENTITIES.register(id, () -> EntityType.Builder.of(make, MobCategory.MISC)
                .sized(GodRules.WIDTH, GodRules.HEIGHT).eyeHeight(GodRules.EYE).fireImmune().clientTrackingRange(16).updateInterval(2).build(id));
    }

    public static final RegistryObject<Block> OATH_SEAT = ModBlocks.BLOCKS.register("oath_seat", () -> new OathSeatBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(-1F, 3600000F).noLootTable().sound(SoundType.DEEPSLATE_TILES).lightLevel(s -> 7)));
    public static final RegistryObject<Item> OATH_SEAT_ITEM = ModItems.ITEMS.register("oath_seat", () -> new BlockItem(OATH_SEAT.get(), new Item.Properties()));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<OathSeatBlockEntity>> OATH_SEAT_ENTITY = ModBlockEntities.BLOCK_ENTITIES.register("oath_seat",
            () -> BlockEntityType.Builder.of(OathSeatBlockEntity::new, OATH_SEAT.get()).build(null));

    public static final RegistryObject<Item> SEA_KINGS_TINE = ModMaterials.material("sea_kings_tine", "tooltip.projectzero.source.poseidon");
    public static final RegistryObject<Item> THUNDER_HAMMERHEAD = ModMaterials.material("thunder_hammerhead", "tooltip.projectzero.source.thor");
    public static final RegistryObject<Item> WAR_GODS_SPEARHEAD = ModMaterials.material("war_gods_spearhead", "tooltip.projectzero.source.ares");
    public static final RegistryObject<Item> HELS_HALF_MASK = ModMaterials.material("hels_half_mask", "tooltip.projectzero.source.hel");

    private static final List<RegistryObject<Item>> EGGS = List.of(
            egg("poseidon", POSEIDON::get, 0x1F6E72, 0xE0C060), egg("thor", THOR::get, 0x4A5668, 0xD8703A),
            egg("ares", ARES::get, 0x7A2A20, 0xD8A048), egg("hel", HEL::get, 0x20242E, 0xD8DCE4));

    private static RegistryObject<Item> egg(String id, Supplier<EntityType<? extends net.minecraft.world.entity.Mob>> type, int base, int spots) {
        return ModItems.ITEMS.register(id + "_spawn_egg", () -> new ForgeSpawnEggItem(type, base, spots, new Item.Properties()));
    }

    public static List<Item> eggs() { return EGGS.stream().map(RegistryObject::get).toList(); }

    // ---------------------------------------------------------------- effects, shown so a player always knows what they carry
    private static final Map<God, RegistryObject<MobEffect>> OATHS = new EnumMap<>(God.class);
    static {
        for (God g : God.values()) OATHS.put(g, effect("oath_" + g.key(), MobEffectCategory.NEUTRAL, g.color));
    }
    public static final RegistryObject<MobEffect> OATHBREAKER = effect("oathbreaker", MobEffectCategory.HARMFUL, 0x5A1A2A);
    /** Amplifier: how many gods have been beaten, less one. */
    public static final RegistryObject<MobEffect> STOLEN_SPARK = effect("stolen_spark", MobEffectCategory.BENEFICIAL, 0xFFD27A);
    public static final RegistryObject<MobEffect> FURY = effect("fury", MobEffectCategory.BENEFICIAL, 0xE8563C);

    private static RegistryObject<MobEffect> effect(String id, MobEffectCategory kind, int color) {
        return MythEffects.EFFECTS.register(id, () -> new Plain(kind, color));
    }

    public static RegistryObject<MobEffect> oath(God g) { return OATHS.get(g); }

    private static final class Plain extends MobEffect {
        Plain(MobEffectCategory category, int color) { super(category, color); }
    }

    /** Loads the class, so that everything above is registered in time. */
    public static void init() {}

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        for (var type : List.of(POSEIDON, THOR, ARES, HEL)) event.put(type.get(), GodEntity.createAttributes().build());
    }
}
