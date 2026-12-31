package com.projectzero.registry;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.keyed.RiftKeyItem;
import com.projectzero.hired.HiredHunterEntity;
import com.projectzero.store.CasketItem;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** What the System itself hands out: Rift Keys, its two caskets, and the hunters one can hire (DESIGN-DOCUMENT.md §51a, §51c, §51d). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModSystemContent {
    private ModSystemContent() {}

    public static final Map<GateRank, RegistryObject<Item>> RIFT_KEYS = new EnumMap<>(GateRank.class);

    static {
        for (GateRank r : GateRank.values()) {
            RIFT_KEYS.put(r, ModItems.ITEMS.register("rift_key_" + r.getSerializedName(), () -> new RiftKeyItem(r, new Item.Properties().stacksTo(16)
                    .rarity(r.ordinal() < 2 ? Rarity.UNCOMMON : r.ordinal() < 4 ? Rarity.RARE : Rarity.EPIC))));
        }
    }

    public static final RegistryObject<Item> KIND_CASKET = ModItems.ITEMS.register("kind_casket", () -> new CasketItem(false, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> GRIM_CASKET = ModItems.ITEMS.register("grim_casket", () -> new CasketItem(true, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

    public static final RegistryObject<EntityType<HiredHunterEntity>> HIRED_HUNTER = ModEntities.ENTITIES.register("hired_hunter",
            () -> EntityType.Builder.<HiredHunterEntity>of(HiredHunterEntity::new, MobCategory.MISC).sized(0.6F, 1.8F).clientTrackingRange(10).noSummon().build("hired_hunter"));

    public static List<Item> items() {
        List<Item> out = new ArrayList<>();
        RIFT_KEYS.values().forEach(k -> out.add(k.get()));
        out.add(KIND_CASKET.get());
        out.add(GRIM_CASKET.get());
        return out;
    }

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) { event.put(HIRED_HUNTER.get(), HiredHunterEntity.createAttributes().build()); }

    /** Called before the registers are handed to the mod bus, so that everything above is on them. */
    public static void init() {}
}
