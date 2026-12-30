package com.projectzero.registry;

import com.mojang.serialization.Codec;
import com.projectzero.ProjectZero;
import com.projectzero.awakening.ShardCharge;
import com.projectzero.equipment.AccessoryData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Custom item stack data components (MC 1.21+). */
public final class ModDataComponents {
    private ModDataComponents() {}

    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ProjectZero.MOD_ID);

    /** Stored on {@code shard_vessel}: whether it holds a shard, its XP charge, and its tier. */
    public static final RegistryObject<DataComponentType<ShardCharge>> SHARD_CHARGE =
            DATA_COMPONENTS.register("shard_charge", () -> DataComponentType.<ShardCharge>builder()
                    .persistent(ShardCharge.CODEC)
                    .networkSynchronized(ShardCharge.STREAM_CODEC)
                    .build());

    /** Stored on charged {@code awakening_shard} stacks (1..5; absent for tier 0 so uncharged shards stack). */
    public static final RegistryObject<DataComponentType<Integer>> SHARD_CHARGE_TIER =
            DATA_COMPONENTS.register("shard_charge_tier", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    /** Stored on {@code skillbook} stacks: id of the skill taught when consumed. */
    public static final RegistryObject<DataComponentType<ResourceLocation>> SKILL_ID =
            DATA_COMPONENTS.register("skill_id", () -> DataComponentType.<ResourceLocation>builder()
                    .persistent(ResourceLocation.CODEC)
                    .networkSynchronized(ResourceLocation.STREAM_CODEC)
                    .build());

    /** Stored on rolled {@code AccessoryItem} stacks: rarity, gate rank, flat stats, and special affix. */
    public static final RegistryObject<DataComponentType<AccessoryData>> ACCESSORY_DATA =
            DATA_COMPONENTS.register("accessory_data", () -> DataComponentType.<AccessoryData>builder()
                    .persistent(AccessoryData.CODEC)
                    .networkSynchronized(AccessoryData.STREAM_CODEC)
                    .build());

    public static final RegistryObject<DataComponentType<String>> LICENSE_OWNER = textComponent("license_owner");
    public static final RegistryObject<DataComponentType<String>> LICENSE_NAME = textComponent("license_name");
    public static final RegistryObject<DataComponentType<String>> LICENSE_RANK = textComponent("license_rank");
    public static final RegistryObject<DataComponentType<Long>> LICENSE_DAY = DATA_COMPONENTS.register("license_day", () -> DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());

    // ---- Bounty Slip components (DESIGN-DOCUMENT.md §16c) ----
    public static final RegistryObject<DataComponentType<String>> BOUNTY_QUEST = textComponent("bounty_quest");
    public static final RegistryObject<DataComponentType<Boolean>> BOUNTY_STAMPED =
            DATA_COMPONENTS.register("bounty_stamped", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());
    public static final RegistryObject<DataComponentType<String>> BOUNTY_OWNER = textComponent("bounty_owner");
    public static final RegistryObject<DataComponentType<String>> BOUNTY_OWNER_NAME = textComponent("bounty_owner_name");

    // ---- Weapon Oil Coating components (DESIGN-DOCUMENT.md §22b) ----
    public static final RegistryObject<DataComponentType<String>> WEAPON_OIL_ELEMENT = textComponent("weapon_oil_element");
    public static final RegistryObject<DataComponentType<Long>> WEAPON_OIL_UNTIL =
            DATA_COMPONENTS.register("weapon_oil_until", () -> DataComponentType.<Long>builder()
                    .persistent(Codec.LONG)
                    .networkSynchronized(ByteBufCodecs.VAR_LONG)
                    .build());

    // ---- Catalysts (MAGIC-COMBAT-PLAN §3a, §3a2, §3e) ----
    /** The spell a catalyst's left-click casts (spell wheel). Absent = Mana Bolt chain / Piercing Ray. */
    public static final RegistryObject<DataComponentType<ResourceLocation>> CATALYST_LOADED_SPELL =
            DATA_COMPONENTS.register("catalyst_loaded_spell", () -> DataComponentType.<ResourceLocation>builder()
                    .persistent(ResourceLocation.CODEC)
                    .networkSynchronized(ResourceLocation.STREAM_CODEC)
                    .build());
    /** Tome pages (§3a): the two spells the tome key casts. */
    public static final RegistryObject<DataComponentType<ResourceLocation>> TOME_PAGE_1 = idComponent("tome_page_1");
    public static final RegistryObject<DataComponentType<ResourceLocation>> TOME_PAGE_2 = idComponent("tome_page_2");
    /** Catalyst core element name (§3a): the element of the catalyst's Strike. Absent = Arcane. */
    public static final RegistryObject<DataComponentType<String>> CATALYST_CORE = textComponent("catalyst_core");
    /** Test wands: 0 Normal, 1 Free (no mana), 2 Free + no cooldown. */
    public static final RegistryObject<DataComponentType<Integer>> TEST_WAND_MODE = intComponent("test_wand_mode");
    /** Test wands: the level (1..200) used for spell power and spell size. */
    public static final RegistryObject<DataComponentType<Integer>> TEST_WAND_LEVEL = intComponent("test_wand_level");
    /** Test wands: true = cast at staff scale instead of wand scale. */
    public static final RegistryObject<DataComponentType<Boolean>> TEST_WAND_STAFF_SCALE =
            DATA_COMPONENTS.register("test_wand_staff_scale", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    // ---- Mage robes (MAGIC-COMBAT-PLAN §10h) ----
    /** {@code MageSet} ordinal of a robe piece (school); absent = Apprentice. */
    public static final RegistryObject<DataComponentType<Integer>> MAGE_SET = intComponent("mage_set");
    /** Robe flags: Ascendant tier, Battlemage plates, hood instead of hat. */
    public static final RegistryObject<DataComponentType<Boolean>> MAGE_ASCENDANT = boolComponent("mage_ascendant");
    public static final RegistryObject<DataComponentType<Boolean>> MAGE_BATTLEMAGE = boolComponent("mage_battlemage");
    public static final RegistryObject<DataComponentType<Boolean>> MAGE_HOOD = boolComponent("mage_hood");
    /** Runestitches in a robe piece, comma separated ("mana", "swiftweave", "wardthread", "school:frost"). */
    public static final RegistryObject<DataComponentType<String>> MAGE_STITCHES = textComponent("mage_stitches");
    /** The spell woven into a robe top (cast with the tome key when no tome is held). */
    public static final RegistryObject<DataComponentType<ResourceLocation>> WOVEN_SPELL = idComponent("woven_spell");
    /** Element of a school rune or school stitch item. */
    public static final RegistryObject<DataComponentType<String>> RUNE_ELEMENT = textComponent("rune_element");

    // ---- Wrapped carcasses for the Association butcher ----
    public static final RegistryObject<DataComponentType<ResourceLocation>> CARCASS_TYPE = idComponent("carcass_type");
    public static final RegistryObject<DataComponentType<Integer>> CARCASS_RANK = intComponent("carcass_rank");

    /** How often a town smith has worked this weapon over (worldgen/town/SmithWork). */
    public static final RegistryObject<DataComponentType<Integer>> SMITH_LEVEL = intComponent("smith_level");

    private static RegistryObject<DataComponentType<Boolean>> boolComponent(String name) {
        return DATA_COMPONENTS.register(name, () -> DataComponentType.<Boolean>builder()
                .persistent(Codec.BOOL)
                .networkSynchronized(ByteBufCodecs.BOOL)
                .build());
    }

    private static RegistryObject<DataComponentType<Integer>> intComponent(String name) {
        return DATA_COMPONENTS.register(name, () -> DataComponentType.<Integer>builder()
                .persistent(Codec.INT)
                .networkSynchronized(ByteBufCodecs.VAR_INT)
                .build());
    }

    private static RegistryObject<DataComponentType<ResourceLocation>> idComponent(String name) {
        return DATA_COMPONENTS.register(name, () -> DataComponentType.<ResourceLocation>builder()
                .persistent(ResourceLocation.CODEC)
                .networkSynchronized(ResourceLocation.STREAM_CODEC)
                .build());
    }

    private static RegistryObject<DataComponentType<String>> textComponent(String name) {
        return DATA_COMPONENTS.register(name, () -> DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
    }
}
