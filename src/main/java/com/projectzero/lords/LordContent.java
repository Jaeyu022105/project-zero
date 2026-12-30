package com.projectzero.lords;

import com.projectzero.ProjectZero;
import com.projectzero.equipment.AccessoryData;
import com.projectzero.equipment.AccessoryItem;
import com.projectzero.equipment.AccessorySlotType;
import com.projectzero.gates.GateRank;
import com.projectzero.jobs.JobRarity;
import com.projectzero.leveling.Stat;
import com.projectzero.lords.LordRules.Lord;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The seven biome lords with what they leave behind (DESIGN-DOCUMENT §22j). Icons: tools/textures/lord_items.py; data: tools/data/lords.py. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class LordContent {
    private LordContent() {}

    private static final Map<Lord, RegistryObject<? extends EntityType<? extends LordEntity>>> TYPES = new EnumMap<>(Lord.class);
    private static final Map<Lord, RegistryObject<Item>> PARTS = new EnumMap<>(Lord.class), TROPHIES = new EnumMap<>(Lord.class);
    private static final Map<Lord, AccessoryData> TROPHY_DATA = new EnumMap<>(Lord.class);
    private static final List<RegistryObject<Item>> EGGS = new ArrayList<>();

    public static final RegistryObject<EntityType<DawnantlerEntity>> DAWNANTLER = lord(Lord.DAWNANTLER, DawnantlerEntity::new, 0x6E5638, 0xFFE9A0);
    public static final RegistryObject<EntityType<GoldhideEntity>> GOLDHIDE = lord(Lord.GOLDHIDE, GoldhideEntity::new, 0xD8A040, 0x6A3A1A);
    public static final RegistryObject<EntityType<NeedlequeenEntity>> NEEDLEQUEEN = lord(Lord.NEEDLEQUEEN, NeedlequeenEntity::new, 0x8A8F98, 0xB8483A);
    public static final RegistryObject<EntityType<NinelampEntity>> NINELAMP = lord(Lord.NINELAMP, NinelampEntity::new, 0xF0ECE2, 0x58C8E0);
    public static final RegistryObject<EntityType<StormrocEntity>> STORMROC = lord(Lord.STORMROC, StormrocEntity::new, 0x2E3A56, 0xE8D060);
    public static final RegistryObject<EntityType<RimeJarlEntity>> RIME_JARL = lord(Lord.RIME_JARL, RimeJarlEntity::new, 0x9CC4DC, 0x3A4658);
    public static final RegistryObject<EntityType<VyreEntity>> VYRE = lord(Lord.VYRE, VyreEntity::new, 0x2E2438, 0x8AD83A);

    private static <T extends LordEntity> RegistryObject<EntityType<T>> lord(Lord l, EntityType.EntityFactory<T> make, int base, int spots) {
        RegistryObject<EntityType<T>> type = ModEntities.ENTITIES.register(l.key, () -> EntityType.Builder.of(make, MobCategory.MISC)
                .sized(l.width, l.height).eyeHeight(l.height * 0.88F).clientTrackingRange(16).updateInterval(2).build(l.key));
        TYPES.put(l, type);
        EGGS.add(ModItems.ITEMS.register(l.key + "_spawn_egg", () -> new ForgeSpawnEggItem(() -> (EntityType<? extends Mob>) type.get(), base, spots, new Item.Properties())));
        return type;
    }

    public static final RegistryObject<Item> DAWN_TINE = part(Lord.DAWNANTLER, "dawn_tine");
    public static final RegistryObject<Item> GOLDEN_HIDE = part(Lord.GOLDHIDE, "golden_hide");
    public static final RegistryObject<Item> STONE_NEEDLE = part(Lord.NEEDLEQUEEN, "stone_needle");
    public static final RegistryObject<Item> FOXFIRE_WICK = part(Lord.NINELAMP, "foxfire_wick");
    public static final RegistryObject<Item> STORM_PINION = part(Lord.STORMROC, "storm_pinion");
    public static final RegistryObject<Item> JARLS_ICE_HEART = part(Lord.RIME_JARL, "jarls_ice_heart");
    public static final RegistryObject<Item> VYRE_VENOM_SAC = part(Lord.VYRE, "vyre_venom_sac");

    private static RegistryObject<Item> part(Lord l, String id) {
        RegistryObject<Item> item = ModMaterials.material(id, "tooltip.projectzero.source." + l.key);
        PARTS.put(l, item);
        return item;
    }

    /** Given once to each player, for the first time they beat its lord. What each one does: {@link LordTrophies}. */
    public static final RegistryObject<Item> DAWNWOOD_CHARM = trophy(Lord.DAWNANTLER, "dawnwood_charm", AccessorySlotType.CHARM, GateRank.D, Stat.VITALITY, 6, Stat.STRENGTH, 3);
    public static final RegistryObject<Item> GOLDHIDE_CLOAK = trophy(Lord.GOLDHIDE, "goldhide_cloak", AccessorySlotType.CLOAK, GateRank.C, Stat.STRENGTH, 8, Stat.VITALITY, 6);
    public static final RegistryObject<Item> SPINE_RING = trophy(Lord.NEEDLEQUEEN, "spine_ring", AccessorySlotType.RING, GateRank.C, Stat.AGILITY, 9, Stat.SENSE, 5);
    public static final RegistryObject<Item> TENTH_LANTERN = trophy(Lord.NINELAMP, "tenth_lantern", AccessorySlotType.BELT, GateRank.B, Stat.INTELLIGENCE, 12, Stat.SENSE, 8);
    public static final RegistryObject<Item> ROC_PLUME = trophy(Lord.STORMROC, "roc_plume", AccessorySlotType.EARRINGS, GateRank.B, Stat.AGILITY, 13, Stat.SENSE, 7);
    public static final RegistryObject<Item> JARLS_TORC = trophy(Lord.RIME_JARL, "jarls_torc", AccessorySlotType.AMULET, GateRank.A, Stat.STRENGTH, 16, Stat.VITALITY, 12);
    public static final RegistryObject<Item> BROODMOTHERS_FANG = trophy(Lord.VYRE, "broodmothers_fang", AccessorySlotType.CHARM, GateRank.A, Stat.AGILITY, 15, Stat.STRENGTH, 12);

    private static RegistryObject<Item> trophy(Lord l, String id, AccessorySlotType slot, GateRank rank, Stat a, int na, Stat b, int nb) {
        RegistryObject<Item> item = ModItems.ITEMS.register(id, () -> new Trophy(slot));
        TROPHIES.put(l, item);
        TROPHY_DATA.put(l, new AccessoryData(rank.ordinal() >= GateRank.B.ordinal() ? JobRarity.LEGENDARY : JobRarity.EPIC, rank, Map.of(a, na, b, nb), Optional.empty()));
        return item;
    }

    /** An accessory whose tooltip also says what its lord's strength does for the wearer. */
    private static final class Trophy extends AccessoryItem {
        Trophy(AccessorySlotType slot) { super(slot, new Item.Properties().stacksTo(1)); }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            tooltip.add(Component.translatable(getDescriptionId() + ".power").withStyle(ChatFormatting.GOLD));
        }
    }

    public static ItemStack trophy(Lord l) {
        ItemStack stack = new ItemStack(TROPHIES.get(l).get());
        stack.set(ModDataComponents.ACCESSORY_DATA.get(), TROPHY_DATA.get(l));
        return stack;
    }

    public static EntityType<? extends LordEntity> type(Lord l) { return TYPES.get(l).get(); }
    public static RegistryObject<Item> partOf(Lord l) { return PARTS.get(l); }

    /** The lord of this type, or null. */
    public static @org.jetbrains.annotations.Nullable Lord of(EntityType<?> type) {
        for (var e : TYPES.entrySet()) if (e.getValue().get() == type) return e.getKey();
        return null;
    }

    public static List<Item> eggs() { return EGGS.stream().map(RegistryObject::get).toList(); }

    public static List<ItemStack> things() {
        List<ItemStack> out = new ArrayList<>();
        for (Lord l : Lord.values()) {
            out.add(new ItemStack(PARTS.get(l).get()));
            out.add(trophy(l));
        }
        return out;
    }

    /** Loads the class, so that everything above is registered in time. */
    public static void init() {}

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        for (Lord l : Lord.values()) event.put(type(l), LordEntity.attributes(l).build());
    }
}
