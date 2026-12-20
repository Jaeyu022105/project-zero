import json, os, sys
root = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..", "..")
# (registry id, ModEntities field, base, spots, egg display name)
EGGS = [
 # Gate goblins / hobgoblins / rift
 ("goblin_cutter","GOBLIN_CUTTER",0x5E7A3A,0x8A5A2B,"Goblin Cutter"),
 ("goblin_slinger","GOBLIN_SLINGER",0x5E7A3A,0xB89A6A,"Goblin Slinger"),
 ("goblin_hexer","GOBLIN_HEXER",0x4F6B33,0x8E4FC2,"Goblin Hexer"),
 ("goblin_totem_bearer","GOBLIN_TOTEM_BEARER",0x5E7A3A,0xC2402F,"Goblin Totem-bearer"),
 ("hobgoblin_shieldbearer","HOBGOBLIN_SHIELDBEARER",0x7A5A2E,0x8C8F94,"Hobgoblin Shieldbearer"),
 ("hobgoblin_spearman","HOBGOBLIN_SPEARMAN",0x7A5A2E,0xC8B27A,"Hobgoblin Spearman"),
 ("hobgoblin_captain","HOBGOBLIN_CAPTAIN",0x6A3F22,0xD4AF37,"Hobgoblin Captain"),
 ("riftbound_sentinel","RIFTBOUND_SENTINEL",0x2B3445,0x5FD8FF,"Riftbound Sentinel"),
 ("rift_scavenger","RIFT_SCAVENGER",0x3B2E3F,0xB0A07A,"Rift Scavenger"),
 # Hanging Mist / apes
 ("mist_wraith","MIST_WRAITH",0xB8C6CC,0x5B6E7A,"Mist Wraith"),
 ("mist_macaque","MIST_MACAQUE",0x9C8E7E,0xD9CBB5,"Mist Macaque"),
 ("houzhan","HOUZHAN",0x6E6258,0xE8E2D4,"Houzhan"),
 # Slimes
 ("mana_slime","MANA_SLIME",0x3F7FE0,0xA6E4FF,"Mana Slime"),
 ("brine_slime","BRINE_SLIME",0x2E8A8A,0xE8F4F0,"Brine Slime"),
 ("sulfur_slime","SULFUR_SLIME",0xD8C23A,0x8A6A1E,"Sulfur Slime"),
 ("bog_slime","BOG_SLIME",0x4E5A2A,0x8A7A3E,"Bog Slime"),
 ("rime_slime","RIME_SLIME",0xBFE6F5,0x5E9EC8,"Rime Slime"),
 # Round 1 gate beasts
 ("crystal_gnawer","CRYSTAL_GNAWER",0x5E606C,0xA060D6,"Crystal Gnawer"),
 ("lantern_crawler","LANTERN_CRAWLER",0x84382A,0xFAB046,"Lantern Crawler"),
 ("silkfang_brood","SILKFANG_BROOD",0xD6D8DE,0x78DCFF,"Silkfang Brood"),
 ("loom_matron","LOOM_MATRON",0xB0ACAA,0xAAE6FF,"Loom Matron"),
 ("tusked_rampager","TUSKED_RAMPAGER",0x5C4638,0x965AFF,"Tusked Rampager"),
 ("gravemoth","GRAVEMOTH",0x848076,0x2C2A28,"Gravemoth"),
 # Round 2: Scalekin, Vowless Knights, round 2 undead
 ("scalekin_warrior","SCALEKIN_WARRIOR",0x3E5A3A,0xE2DCCB,"Scalekin Warrior"),
 ("scalekin_spitter","SCALEKIN_SPITTER",0x4A6A44,0x7FC8B8,"Scalekin Spitter"),
 ("scalekin_brood_priest","SCALEKIN_BROOD_PRIEST",0x5A4A38,0xD8C89A,"Scalekin Brood-priest"),
 ("vowless_sworn","VOWLESS_SWORN",0x5A5E66,0x5AB8FF,"Vowless Sworn"),
 ("vowless_lancer","VOWLESS_LANCER",0x4E525A,0x8A2A2A,"Vowless Lancer"),
 ("vowless_banneret","VOWLESS_BANNERET",0x6A6E76,0xC8A040,"Vowless Banneret"),
 ("rime_husk","RIME_HUSK",0x8EA8B8,0xE6F4FF,"Rime Husk"),
 ("salt_walker","SALT_WALKER",0xE8E4DA,0x6A5A4A,"Salt-walker"),
 # Plants
 ("snapjaw","SNAPJAW",0x3E7A2E,0xC23A4A,"Snapjaw"),
 ("spitbloom","SPITBLOOM",0x4A8A36,0xE07AB8,"Spitbloom"),
 ("thornwalker","THORNWALKER",0x5A4A2A,0x7FA03A,"Thornwalker"),
 ("rift_vine","RIFT_VINE",0x2E5A3A,0x9A5FE0,"Rift-vine"),
 ("spore_mother","SPORE_MOTHER",0x7A4A5E,0xD8C88A,"Spore Mother"),
 # Orcs
 ("orc_brute","ORC_BRUTE",0x5A6E3A,0x6A4A2E,"Orc Brute"),
 ("orc_ravager","ORC_RAVAGER",0x5A6E3A,0x9A2E22,"Orc Ravager"),
 ("orc_bonecaller","ORC_BONECALLER",0x4E5E36,0xE0D8C0,"Orc Bonecaller"),
 ("warg","WARG",0x4A4038,0x8A7A6A,"Warg"),
 ("warg_rider","WARG_RIDER",0x4A4038,0x5A6E3A,"Warg Rider"),
 ("orc_warboss","ORC_WARBOSS",0x3E4E2A,0xB8862E,"Orc Warboss"),
 # Rootwalkers
 ("rootwalker","ROOTWALKER",0x5E4A32,0x6E8A3A,"Rootwalker"),
 ("old_mossback","OLD_MOSSBACK",0x4A3E2E,0x4E7A2E,"Old Mossback"),
 # Duskborn / magus
 ("dusk_blade","DUSK_BLADE",0x2A2440,0xA8A0C8,"Dusk Blade"),
 ("duskborn_spellblade","DUSKBORN_SPELLBLADE",0x2A2440,0x7A4FE0,"Duskborn Spellblade"),
 ("dusk_archer","DUSK_ARCHER",0x2A2440,0x6A8A4A,"Dusk Archer"),
 ("hexweaver","HEXWEAVER",0x3A1E44,0xC84FA8,"Hexweaver"),
 ("dusk_warden","DUSK_WARDEN",0x1E1A30,0xC8B060,"Dusk Warden"),
 ("rift_magus","RIFT_MAGUS",0x24203A,0x4FE0D0,"Rift Magus"),
 ("spire_mage","SPIRE_MAGE",0x2E4A8A,0xE8E8F0,"Spire Mage"),
 # Wyvern / giants
 ("young_wyvern","YOUNG_WYVERN",0x3A3A30,0xC86A2E,"Young Wyvern"),
 ("monolith_giant","MONOLITH_GIANT",0x6E6A62,0xE0B050,"Monolith Giant"),
 ("skyridge_colossus","SKYRIDGE_COLOSSUS",0x8A8E96,0x9AD0F0,"Skyridge Colossus"),
 # Red gate
 ("hollow_chorister","HOLLOW_CHORISTER",0x5A1E1E,0xD8D0C0,"Hollow Chorister"),
 ("brine_lancer","BRINE_LANCER",0x5A1E1E,0x2E8A8A,"Brine Lancer"),
 ("gull_wraith","GULL_WRAITH",0x5A1E1E,0xE8E8E8,"Gull-wraith"),
 ("last_magistrate","LAST_MAGISTRATE",0x3A0E12,0xD4AF37,"Last Magistrate"),
 # Proving / hidden gates, towers
 ("proving_shade","PROVING_SHADE",0x1A1A22,0x8AA0C8,"Proving Shade"),
 ("stone_statue","STONE_STATUE",0x7E7A72,0x4E4A44,"Stone Sentinel"),
 ("hidden_warden","HIDDEN_WARDEN",0x5E5A52,0x5FD8FF,"Trial Warden"),
 ("briarhold","BRIARHOLD",0x3E2A1E,0x8A2E4A,"Briarhold"),
 # Guilds / NPCs
 ("ashen_rogue","ASHEN_ROGUE",0x3A3634,0xB04A2A,"Ashen Hand Cutthroat"),
 ("npc_guild_member","NPC_GUILD_MEMBER",0x3A4A5E,0xC8C8D0,"Guild Hunter"),
 ("story_hunter","STORY_HUNTER",0x3A3F4B,0xE0A040,"Raid Hunter"),
 ("mentor","MENTOR",0x4A2E5E,0xE0D0A0,"Ysolde Varn"),
 ("sect_member","SECT_MEMBER",0xD8D4C8,0x4E7A8A,"Hanging Mist Disciple"),
 ("townsfolk","TOWNSFOLK",0x8A6A4A,0x4E7A3A,"Townsfolk"),
]
STAFF = ["ASSOCIATION_RECEPTIONIST","ASSOCIATION_QUEST_CLERK","ASSOCIATION_APPRAISER","ASSOCIATION_LOUNGE_HUNTER"]

lines = []
for rid, field, a, b, _ in EGGS:
    const = field + "_SPAWN_EGG"
    lines.append(f'    public static final RegistryObject<Item> {const} = egg("{rid}", ModEntities.{field}, 0x{a:06X}, 0x{b:06X});')
order = ",\n".join(f"            () -> ModItems.{s}_SPAWN_EGG.get()" for s in STAFF) + ",\n" + \
        ",\n".join(f"            {f}_SPAWN_EGG::get" for _, f, *_ in EGGS)
java = f'''package com.projectzero.registry;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.RegistryObject;

/**
 * Spawn eggs for every Project Zero mob, boss and NPC, so the owner can test without /summon.
 * Shown in the "Project Zero: Spawn Eggs" creative tab ({{@link ModCreativeTabs#SPAWN_EGGS}}).
 *
 * Left out on purpose: projectiles, the job card, the goblin war totem (not a Mob) and the
 * Mist Double (a player-cast decoy that needs an owner). The four Association staff eggs
 * live in {{@link ModItems}} and are listed in the tab too.
 *
 * Colours: base = body/skin, spots = the mob's accent (gear, glow, element).
 * Generated by tools/eggs/spawn_eggs.py; edit the table there, then re-run it.
 */
public final class ModSpawnEggs {{
    private ModSpawnEggs() {{}}

{chr(10).join(lines)}

    /** Tab order: staff first, then roughly by gate family, bosses after their kin. */
    public static final List<Supplier<Item>> ALL = List.of(
{order});

    /** Forces class loading so the eggs register on {{@link ModItems#ITEMS}}. */
    public static void init() {{}}

    private static RegistryObject<Item> egg(String id, Supplier<? extends EntityType<? extends Mob>> type,
                                            int base, int spots) {{
        return ModItems.ITEMS.register(id + "_spawn_egg",
                () -> new ForgeSpawnEggItem(type, base, spots, new Item.Properties()));
    }}
}}
'''
open(os.path.join(root,"src/main/java/com/projectzero/registry/ModSpawnEggs.java"),"w").write(java)
md = os.path.join(root,"src/main/resources/assets/projectzero/models/item")
for rid, *_ in EGGS:
    with open(os.path.join(md, rid+"_spawn_egg.json"),"w") as f:
        f.write('{\n  "parent": "minecraft:item/template_spawn_egg"\n}\n')
lp = os.path.join(root,"src/main/resources/assets/projectzero/lang/en_us.json")
lang = json.load(open(lp, encoding="utf-8"))
for rid, *_, name in EGGS:
    lang[f"item.projectzero.{rid}_spawn_egg"] = f"{name} Spawn Egg"
lang["itemGroup.projectzero.spawn_eggs"] = "Project Zero: Spawn Eggs"
json.dump(lang, open(lp,"w",encoding="utf-8"), indent=2, ensure_ascii=False)
open(lp,"a").write("\n")
print(len(EGGS), "eggs")
