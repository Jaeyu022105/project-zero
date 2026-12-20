package com.projectzero.wave;

import com.projectzero.ProjectZero;
import com.projectzero.wave.summon.SummonContractItem;
import com.projectzero.wave.summon.SummonSpecies;
import com.projectzero.wave.summon.SummonerSigilItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Items of the mob wave: summon contracts, the Summoner's Sigil and the spawn eggs, plus their creative tab. */
public final class WaveItems {
    private WaveItems() {}

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ProjectZero.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ProjectZero.MOD_ID);

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        TABS.register(bus);
    }

    public static final RegistryObject<Item> SUMMONER_SIGIL = ITEMS.register("summoner_sigil",
            () -> new SummonerSigilItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final Map<SummonSpecies, RegistryObject<Item>> CONTRACTS = new EnumMap<>(SummonSpecies.class);
    public static final List<RegistryObject<Item>> EGGS = new ArrayList<>();

    static {
        for (SummonSpecies s : SummonSpecies.values()) {
            Rarity r = switch (s.grade) {
                case OFF_SCALE, S -> Rarity.EPIC;
                case A, B -> Rarity.RARE;
                default -> Rarity.UNCOMMON;
            };
            CONTRACTS.put(s, ITEMS.register(s.id + "_contract",
                    () -> new SummonContractItem(s, new Item.Properties().stacksTo(1).rarity(r))));
        }
        egg("inkling", WaveEntities.INKLING, 0x1A1A22, 0x6B4FD8);
        egg("spirit_hound", WaveEntities.SPIRIT_HOUND, 0x9FD8F0, 0xF08A3C);
        egg("bramble_golem", WaveEntities.BRAMBLE_GOLEM, 0x4E3A22, 0x5E8F3A);
        egg("lantern_choir", WaveEntities.LANTERN_CHOIR, 0xD8D2BC, 0x4FD8E8);
        egg("glass_kestrel", WaveEntities.GLASS_KESTREL, 0xBFE8F2, 0xF2E28A);
        egg("mendmoth_swarm", WaveEntities.MENDMOTH_SWARM, 0xE8E2F8, 0x8AF2B8);
        egg("echo_knight", WaveEntities.ECHO_KNIGHT, 0x3A3F4A, 0x9AE8FF);
        egg("furrowback", WaveEntities.FURROWBACK, 0x7A5536, 0xD8C49A);
        egg("downhen", WaveEntities.DOWNHEN, 0xF2EBDD, 0xE0A040);
        egg("burrwool", WaveEntities.BURRWOOL, 0xD8D0C0, 0x6E4E2E);
        egg("hearthkit", WaveEntities.HEARTHKIT, 0xD8742E, 0xF5E6D0);
        egg("postwing", WaveEntities.POSTWING, 0x3E5A8A, 0xE8D8B0);
        egg("granary_nibbler", WaveEntities.GRANARY_NIBBLER, 0x8A6E4E, 0xE8C890);
        egg("packstrider", WaveEntities.PACKSTRIDER, 0xA08A6A, 0x6A3E2E);
        egg("bracken_doe", WaveEntities.BRACKEN_DOE, 0xA06A40, 0x4E7A36);
        egg("shardhare", WaveEntities.SHARDHARE, 0xB8A898, 0xA66BE0);
        egg("glowshell_snail", WaveEntities.GLOWSHELL_SNAIL, 0x6E8A5A, 0x9CF2D0);
        egg("stiltwader", WaveEntities.STILTWADER, 0xE8E8E0, 0xE06A50);
        egg("steam_toad", WaveEntities.STEAM_TOAD, 0x5A7A4A, 0xE8E8E8);
        egg("shoot_badger", WaveEntities.SHOOT_BADGER, 0x3A3A3A, 0x7AC04A);
        egg("glimmerfin", WaveEntities.GLIMMERFIN, 0x3A6A9A, 0x9AF2FF);
        egg("petal_wisp", WaveEntities.PETAL_WISP, 0xF2B8D8, 0xFFF2A0);
        egg("driftmote", WaveEntities.DRIFTMOTE, 0xF8F0C8, 0xFFFFFF);
        egg("coffer_maw", WaveEntities.COFFER_MAW, 0x7A5230, 0xC8A040);
        egg("delve_eel", WaveEntities.DELVE_EEL, 0x4A4038, 0xD8B070);
        egg("hushfang", WaveEntities.HUSHFANG, 0x2A2A30, 0xC8C8D0);
        egg("cinderling", WaveEntities.CINDERLING, 0x3A2018, 0xFF8A20);
        egg("rotspinner", WaveEntities.ROTSPINNER, 0x4A5A2A, 0xB8D860);
        egg("glyph_warden", WaveEntities.GLYPH_WARDEN, 0x707070, 0x5AD8F0);
        egg("riftleech", WaveEntities.RIFTLEECH, 0x4A2A6A, 0xC070FF);
        egg("cliffcaller_harpy", WaveEntities.CLIFFCALLER_HARPY, 0x8A7A6A, 0xD8C8A8);
        egg("duskprowler", WaveEntities.DUSKPROWLER, 0x1E1A2A, 0x8A70D8);
        egg("brine_scuttler", WaveEntities.BRINE_SCUTTLER, 0xB84A30, 0xF0D8B0);
        egg("vent_skink", WaveEntities.VENT_SKINK, 0x3A3030, 0xFF6A20);
    }

    private static void egg(String id, Supplier<? extends EntityType<? extends Mob>> type, int a, int b) {
        EGGS.add(ITEMS.register(id + "_spawn_egg", () -> new ForgeSpawnEggItem(type, a, b, new Item.Properties())));
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("wave", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.projectzero.wave"))
            .icon(() -> new ItemStack(SUMMONER_SIGIL.get()))
            .displayItems((params, out) -> {
                out.accept(SUMMONER_SIGIL.get());
                CONTRACTS.values().forEach(c -> out.accept(c.get()));
                EGGS.forEach(e -> out.accept(e.get()));
            })
            .build());
}
