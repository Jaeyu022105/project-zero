package com.projectzero.reach;

import com.projectzero.ProjectZero;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.reach.folk.ReachFolkEntity;
import com.projectzero.reach.mob.FloorKeeperEntity;
import com.projectzero.reach.mob.HourBladeEntity;
import com.projectzero.reach.mob.ReachBeastEntity;
import com.projectzero.reach.mob.ReachFlyerEntity;
import com.projectzero.reach.mob.VeilkeeperEntity;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Everyone and everything that lives in the hidden realms (§16h). Models: tools/mobs/reach_beasts.py; attacks: tools/mobs/reach_attacks.py. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ReachContent {
    private ReachContent() {}

    private static final List<RegistryObject<Item>> EGGS = new ArrayList<>();
    private static final Map<Supplier<? extends EntityType<? extends Mob>>, Supplier<AttributeSupplier.Builder>> NUMBERS = new LinkedHashMap<>();

    /** Before the rank's own multiplier; all of them come at rank S. */
    private static RegistryObject<EntityType<ReachBeastEntity>> beast(String id, float w, float h, double hp, double hit, double speed, double armor, int base, int spots) {
        return mob(id, EntityType.Builder.of((EntityType<ReachBeastEntity> t, net.minecraft.world.level.Level l) -> new ReachBeastEntity(t, l, id, 40), MobCategory.MONSTER).sized(w, h),
                () -> WaveHostile.hostileAttributes(hp, hit, speed, 34).add(Attributes.ARMOR, armor).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.KNOCKBACK_RESISTANCE, 0.35), base, spots);
    }

    private static RegistryObject<EntityType<ReachFlyerEntity>> flyer(String id, float w, float h, double hp, double hit, double fly, int base, int spots) {
        return mob(id, EntityType.Builder.of((EntityType<ReachFlyerEntity> t, net.minecraft.world.level.Level l) -> new ReachFlyerEntity(t, l, id, 40), MobCategory.MONSTER).sized(w, h),
                () -> WaveHostile.hostileAttributes(hp, hit, 0.25, 40).add(Attributes.FLYING_SPEED, fly), base, spots);
    }

    private static RegistryObject<EntityType<FloorKeeperEntity>> keeper(String id, float w, float h, double hp, double hit, double speed, double armor, int base, int spots) {
        return mob(id, EntityType.Builder.of((EntityType<FloorKeeperEntity> t, net.minecraft.world.level.Level l) -> new FloorKeeperEntity(t, l, id), MobCategory.MISC).sized(w, h),
                () -> Boss.numbers(hp, hit, speed, armor), base, spots);
    }

    private static <T extends Mob> RegistryObject<EntityType<T>> mob(String id, EntityType.Builder<T> b, Supplier<AttributeSupplier.Builder> numbers, int base, int spots) {
        RegistryObject<EntityType<T>> r = ModEntities.ENTITIES.register(id, () -> b.fireImmune().clientTrackingRange(12).updateInterval(2).build(id));
        NUMBERS.put(r, numbers);
        EGGS.add(ModItems.ITEMS.register(id + "_spawn_egg", () -> new ForgeSpawnEggItem(r, base, spots, new Item.Properties())));
        return r;
    }

    /** Opens the bosses' common numbers to this class. */
    private abstract static class Boss extends DenBossEntity {
        private Boss() { super(null, null, "", 0, null); }
        static AttributeSupplier.Builder numbers(double hp, double hit, double speed, double armor) { return bossAttributes(hp, hit, speed, armor); }
    }

    public static final RegistryObject<EntityType<ReachBeastEntity>>
            PLUMB_WARDEN = beast("plumb_warden", 1.1F, 2.9F, 62, 8, 0.25, 12, 0xE2DED4, 0xCEAA5C),
            VIGIL_LION = beast("vigil_lion", 1.6F, 2.1F, 54, 9, 0.31, 6, 0xF0EEEA, 0xD6B268),
            ASHLISTENER = beast("ashlistener", 1.2F, 1.9F, 44, 9, 0.36, 2, 0x928A86, 0x5C302A),
            CHAINHAUL = beast("chainhaul", 1.7F, 3.0F, 80, 9, 0.24, 8, 0x4E403E, 0x7E482E);
    public static final RegistryObject<EntityType<ReachFlyerEntity>>
            WATCHWHEEL = flyer("watchwheel", 1.5F, 1.5F, 40, 8, 0.45, 0xE2DED4, 0x96CEFF),
            CINDERWING = flyer("cinderwing", 1.4F, 1.2F, 36, 8, 0.6, 0x4E403E, 0xFF7E2C);

    public static final RegistryObject<EntityType<FloorKeeperEntity>>
            DAWNHART = keeper("dawnhart", 3.0F, 5.6F, 240, 10, 0.3, 6, 0xF0EEEA, 0xF4D6CE),
            STILLWADER = keeper("stillwader", 2.6F, 6.4F, 260, 10, 0.28, 6, 0xF0EEEA, 0x5C76A8),
            STORMWRIGHT = keeper("stormwright", 2.4F, 7.0F, 290, 11, 0.27, 10, 0xE2DED4, 0x96CEFF),
            CAIRNBACK = keeper("cairnback", 4.4F, 4.0F, 280, 11, 0.26, 10, 0x4E403E, 0xC4B8A0),
            SLAGWARDEN = keeper("slagwarden", 3.4F, 6.4F, 320, 11, 0.22, 12, 0x565054, 0xFF7E2C),
            GLOAMGULLET = keeper("gloamgullet", 4.6F, 4.4F, 320, 11, 0.24, 8, 0x32282C, 0xA0EED6);

    public static final RegistryObject<EntityType<VeilkeeperEntity>> VEILKEEPER = mob("veilkeeper",
            EntityType.Builder.of(VeilkeeperEntity::new, MobCategory.MISC).sized(3.4F, 7.0F).eyeHeight(10F), () -> Boss.numbers(460, 13, 0.24, 12), 0xE2DED4, 0x5C76A8);

    public static final RegistryObject<EntityType<HourBladeEntity>> HOUR_BLADE = ModEntities.ENTITIES.register("hour_blade", () -> EntityType.Builder.<HourBladeEntity>of(HourBladeEntity::new, MobCategory.MISC)
            .sized(0.6F, 1F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(20).build("hour_blade"));
    public static final RegistryObject<EntityType<ReachFolkEntity>> FOLK = ModEntities.ENTITIES.register("reach_folk", () -> EntityType.Builder.<ReachFolkEntity>of(ReachFolkEntity::new, MobCategory.MISC)
            .sized(0.6F, 1.9F).fireImmune().clientTrackingRange(8).updateInterval(3).build("reach_folk"));

    /** Who keeps a floor, by its cell (0 to 3 above, 4 to 6 below). */
    static EntityType<? extends Mob> keeper(int cell) {
        return switch (cell) {
            case 0 -> DAWNHART.get();
            case 1 -> STILLWADER.get();
            case 2 -> STORMWRIGHT.get();
            case 3 -> VEILKEEPER.get();
            case 4 -> CAIRNBACK.get();
            case 5 -> SLAGWARDEN.get();
            default -> GLOAMGULLET.get();
        };
    }

    public static List<Item> eggs() { return EGGS.stream().map(RegistryObject::get).toList(); }

    /** Loads the class, so that everything above is registered in time. */
    public static void init() {}

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        NUMBERS.forEach((type, n) -> event.put(type.get(), n.get().build()));
        event.put(FOLK.get(), ReachFolkEntity.createAttributes().build());
    }
}
