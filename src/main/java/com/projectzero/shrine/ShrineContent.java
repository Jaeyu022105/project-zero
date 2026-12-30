package com.projectzero.shrine;

import com.projectzero.ProjectZero;
import com.projectzero.myth.MythEffects;
import com.projectzero.registry.ModBlockEntities;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModMaterials;
import com.projectzero.shrine.block.BladeBlockEntity;
import com.projectzero.shrine.block.SealedBladeBlock;
import com.projectzero.shrine.block.ShrineBlocks;
import com.projectzero.shrine.block.UnclaimedBladeBlock;
import com.projectzero.shrine.guardian.GuardianEntity;
import com.projectzero.shrine.guardian.GuardianHeartBlock;
import com.projectzero.shrine.guardian.GuardianHeartBlockEntity;
import com.projectzero.shrine.guardian.GuardianKind;
import com.projectzero.shrine.guardian.GuardianTokenItem;
import com.projectzero.shrine.guardian.WhaleCalfEntity;
import com.projectzero.shrine.item.GravebornEdgeItem;
import com.projectzero.shrine.item.HermitGoods;
import com.projectzero.shrine.item.UnclaimedBladeItem;
import com.projectzero.shrine.mob.AuriethEntity;
import com.projectzero.shrine.mob.LegionWardenEntity;
import com.projectzero.shrine.npc.CragHermitEntity;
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
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.function.Supplier;

/** Everything of the shrines, the sealed blades, the hidden guardians and the Unfinished Spire. Pictures: tools/textures/shrine_art.py. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ShrineContent {
    private ShrineContent() {}

    // ---------------------------------------------------------------- creatures; the scale of each is in client/wave/WaveClient
    public static final RegistryObject<EntityType<GuardianEntity>> MOSS_SHELL_SLEEPER = guardian(GuardianKind.MOSS_SHELL_SLEEPER, 11F, 7F);
    public static final RegistryObject<EntityType<GuardianEntity>> LANTERNWHALE = guardian(GuardianKind.LANTERNWHALE, 9F, 7F);
    public static final RegistryObject<EntityType<GuardianEntity>> HOARFANG = guardian(GuardianKind.HOARFANG, 7F, 10F);
    public static final RegistryObject<EntityType<WhaleCalfEntity>> WHALE_CALF = ModEntities.ENTITIES.register("lanternwhale_calf", () ->
            EntityType.Builder.<WhaleCalfEntity>of(WhaleCalfEntity::new, MobCategory.MISC).sized(3.6F, 2.6F).fireImmune().noSave().clientTrackingRange(10).updateInterval(2).build("lanternwhale_calf"));
    public static final RegistryObject<EntityType<AuriethEntity>> AURIETH = ModEntities.ENTITIES.register("aurieth", () ->
            EntityType.Builder.<AuriethEntity>of(AuriethEntity::new, MobCategory.MONSTER).sized(2.6F, 9.4F).eyeHeight(8.4F).fireImmune().clientTrackingRange(16).updateInterval(2).build("aurieth"));
    public static final RegistryObject<EntityType<LegionWardenEntity>> LEGION_WARDEN = ModEntities.ENTITIES.register("legion_warden", () ->
            EntityType.Builder.<LegionWardenEntity>of((t, l) -> new LegionWardenEntity(t, l, false), MobCategory.MONSTER).sized(1.1F, 2.8F).clientTrackingRange(10).build("legion_warden"));
    public static final RegistryObject<EntityType<LegionWardenEntity>> LEGION_CAPTAIN = ModEntities.ENTITIES.register("legion_captain", () ->
            EntityType.Builder.<LegionWardenEntity>of((t, l) -> new LegionWardenEntity(t, l, true), MobCategory.MONSTER).sized(1.4F, 3.5F).clientTrackingRange(10).build("legion_captain"));
    public static final RegistryObject<EntityType<CragHermitEntity>> CRAG_HERMIT = ModEntities.ENTITIES.register("crag_hermit", () ->
            EntityType.Builder.<CragHermitEntity>of(CragHermitEntity::new, MobCategory.MISC).sized(0.6F, 1.9F).clientTrackingRange(10).build("crag_hermit"));

    private static RegistryObject<EntityType<GuardianEntity>> guardian(GuardianKind kind, float width, float height) {
        String id = kind.getSerializedName();
        return ModEntities.ENTITIES.register(id, () -> EntityType.Builder.<GuardianEntity>of((t, l) -> new GuardianEntity(t, l, kind), MobCategory.MISC)
                .sized(width, height).fireImmune().noSave().clientTrackingRange(16).updateInterval(1).build(id));
    }

    // ---------------------------------------------------------------- blocks
    private static BlockBehaviour.Properties fixed(MapColor color, SoundType sound, int light) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1F, 3600000F).noLootTable().noOcclusion().sound(sound).lightLevel(s -> light).pushReaction(PushReaction.BLOCK);
    }

    public static final RegistryObject<Block> GUARDIAN_HEART = block("guardian_heart", () -> new GuardianHeartBlock(fixed(MapColor.COLOR_CYAN, SoundType.DEEPSLATE_TILES, 9)));
    public static final RegistryObject<Block> BLIGHT_BLOOM = block("blight_bloom", () -> new ShrineBlocks.BlightBloom(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
            .strength(2.5F).noOcclusion().sound(SoundType.SHROOMLIGHT).lightLevel(s -> 5).noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Block> CALF_STAKE = block("calf_stake", () -> new ShrineBlocks.CalfStake(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(4F, 12F).noOcclusion().sound(SoundType.CHAIN).noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Block> SUN_ORB = block("sun_orb", () -> new ShrineBlocks.SunOrb(fixed(MapColor.GOLD, SoundType.AMETHYST, 15)));
    public static final RegistryObject<Block> MOON_REFLECTION = block("moon_reflection", () -> new ShrineBlocks.MoonReflection(fixed(MapColor.SNOW, SoundType.AMETHYST, 6).noCollission()));
    public static final RegistryObject<Block> DOMINION_RECORD = block("dominion_record", () -> new ShrineBlocks.DominionRecord(fixed(MapColor.SAND, SoundType.STONE, 7)));
    public static final RegistryObject<Block> GATE_SEED = block("gate_seed", () -> new ShrineBlocks.GateSeed(fixed(MapColor.COLOR_BLACK, SoundType.SCULK_CATALYST, 6)));
    public static final RegistryObject<Block> SEALED_BLADE = block("sealed_blade", () -> new SealedBladeBlock(fixed(MapColor.COLOR_BLACK, SoundType.NETHERITE_BLOCK, 10)));
    public static final RegistryObject<Block> UNCLAIMED_BLADE = blockOnly("unclaimed_blade", () -> new UnclaimedBladeBlock(fixed(MapColor.GOLD, SoundType.NETHERITE_BLOCK, 9)));

    private static RegistryObject<Block> blockOnly(String id, Supplier<Block> make) { return ModBlocks.BLOCKS.register(id, make); }

    private static RegistryObject<Block> block(String id, Supplier<Block> make) {
        RegistryObject<Block> b = blockOnly(id, make);
        ModItems.ITEMS.register(id, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<GuardianHeartBlockEntity>> GUARDIAN_HEART_ENTITY = ModBlockEntities.BLOCK_ENTITIES.register("guardian_heart",
            () -> BlockEntityType.Builder.of(GuardianHeartBlockEntity::new, GUARDIAN_HEART.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<ShrineBlocks.GateSeedEntity>> GATE_SEED_ENTITY = ModBlockEntities.BLOCK_ENTITIES.register("gate_seed",
            () -> BlockEntityType.Builder.of(ShrineBlocks.GateSeedEntity::new, GATE_SEED.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<BladeBlockEntity>> BLADE_ENTITY = ModBlockEntities.BLOCK_ENTITIES.register("standing_blade",
            () -> BlockEntityType.Builder.of(BladeBlockEntity::new, SEALED_BLADE.get(), UNCLAIMED_BLADE.get()).build(null));

    // ---------------------------------------------------------------- items
    public static final RegistryObject<Item> SHELL_SCALE = ModItems.ITEMS.register("shell_scale", () -> new GuardianTokenItem(GuardianKind.MOSS_SHELL_SLEEPER));
    public static final RegistryObject<Item> WHALE_SONG = ModItems.ITEMS.register("whale_song", () -> new GuardianTokenItem(GuardianKind.LANTERNWHALE));
    public static final RegistryObject<Item> CLOUD_FANG = ModItems.ITEMS.register("cloud_fang", () -> new GuardianTokenItem(GuardianKind.HOARFANG));
    public static final RegistryObject<Item> GRAVEBORN_EDGE = ModItems.ITEMS.register("graveborn_edge", GravebornEdgeItem::new);
    /** Its block in the stair of the Spirewreck has no item, so the name is free for the sword. */
    public static final RegistryObject<Item> UNCLAIMED_BLADE_ITEM = ModItems.ITEMS.register("unclaimed_blade", UnclaimedBladeItem::new);
    public static final RegistryObject<Item> WING_BLADE = ModMaterials.material("aurieth_wing_blade", "tooltip.projectzero.source.aurieth");
    public static final RegistryObject<Item> LEGION_CORE = ModMaterials.material("legion_core", "tooltip.projectzero.source.legion_warden");
    public static final RegistryObject<Item> CRAG_HORN = ModItems.ITEMS.register("crag_horn", HermitGoods.CragHorn::new);
    public static final RegistryObject<Item> CLIFFROOT_TONIC = ModItems.ITEMS.register("cliffroot_tonic", HermitGoods.CliffrootTonic::new);

    private static final List<RegistryObject<Item>> EGGS = List.of(egg("aurieth", AURIETH::get, 0xE9E2D0, 0xD8A83C),
            egg("legion_warden", LEGION_WARDEN::get, 0xC9BFA6, 0xE0B24A), egg("legion_captain", LEGION_CAPTAIN::get, 0xA89B80, 0xF0C860),
            egg("crag_hermit", CRAG_HERMIT::get, 0x6E5A44, 0xB8C4C8));

    private static RegistryObject<Item> egg(String id, Supplier<EntityType<? extends net.minecraft.world.entity.Mob>> type, int base, int spots) {
        return ModItems.ITEMS.register(id + "_spawn_egg", () -> new ForgeSpawnEggItem(type, base, spots, new Item.Properties()));
    }

    public static List<Item> eggs() { return EGGS.stream().map(RegistryObject::get).toList(); }

    /** What the creative tab shows, in order. */
    public static List<Item> items() {
        return List.of(GRAVEBORN_EDGE.get(), UNCLAIMED_BLADE_ITEM.get(), SHELL_SCALE.get(), WHALE_SONG.get(), CLOUD_FANG.get(), WING_BLADE.get(), LEGION_CORE.get(),
                CRAG_HORN.get(), CLIFFROOT_TONIC.get(), GUARDIAN_HEART.get().asItem(), BLIGHT_BLOOM.get().asItem(), CALF_STAKE.get().asItem(), SUN_ORB.get().asItem(),
                MOON_REFLECTION.get().asItem(), DOMINION_RECORD.get().asItem(), GATE_SEED.get().asItem(), SEALED_BLADE.get().asItem());
    }

    // ---------------------------------------------------------------- the sun's blessing
    public static final RegistryObject<MobEffect> SUN_BLESSING = MythEffects.EFFECTS.register("sun_blessing", () -> new Plain(MobEffectCategory.BENEFICIAL, 0xFFC45A));

    private static final class Plain extends MobEffect {
        Plain(MobEffectCategory category, int color) { super(category, color); }
    }

    /** Loads the class, so that everything above is registered in time. */
    public static void init() {}

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent e) {
        for (var t : List.of(MOSS_SHELL_SLEEPER, LANTERNWHALE, HOARFANG)) e.put(t.get(), GuardianEntity.createAttributes().build());
        e.put(WHALE_CALF.get(), GuardianEntity.createAttributes().build());
        e.put(AURIETH.get(), AuriethEntity.createAttributes().build());
        e.put(LEGION_WARDEN.get(), LegionWardenEntity.createAttributes(false).build());
        e.put(LEGION_CAPTAIN.get(), LegionWardenEntity.createAttributes(true).build());
        e.put(CRAG_HERMIT.get(), CragHermitEntity.createAttributes().build());
    }
}
