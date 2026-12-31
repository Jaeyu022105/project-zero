package com.projectzero.registry;

import com.projectzero.ProjectZero;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    private ModCreativeTabs() {}

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ProjectZero.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.projectzero"))
                    .icon(() -> new ItemStack(ModItems.AWAKENING_SHARD.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.AWAKENING_STONE.get());
                        output.accept(ModItems.WAYPOINT_STONE.get());
                        output.accept(ModItems.REGIONAL_MAP.get());
                        output.accept(ModMaterials.BEAST_FANG.get());
                        output.accept(ModMaterials.BEAST_CLAW.get());
                        output.accept(ModMaterials.BEAST_PELT.get());
                        output.accept(ModMaterials.RAW_BEAST_MEAT.get());
                        output.accept(ModMaterials.COOKED_BEAST_MEAT.get());
                        output.accept(ModMaterials.SALTED_MEAT.get());
                        output.accept(ModMaterials.CHITIN_PLATE.get());
                        output.accept(ModMaterials.VENOM_GLAND.get());
                        output.accept(ModMaterials.BONE_SHARD.get());
                        output.accept(ModMaterials.ROTTEN_SINEW.get());
                        output.accept(ModMaterials.SCAVENGER_TALON.get());
                        output.accept(ModMaterials.SENTINEL_CRYSTAL_PLATE.get());
                        output.accept(ModMaterials.GOBLIN_EAR.get());
                        output.accept(ModMaterials.HEXERS_CHARM.get());
                        output.accept(ModMaterials.TOTEM_SHARD.get());
                        output.accept(ModMaterials.HOBGOBLIN_SHIELD_BOSS.get());
                        output.accept(ModMaterials.CAPTAINS_HORN.get());
                        output.accept(ModMaterials.MONSTER_CRYSTAL_E.get());
                        output.accept(ModMaterials.MONSTER_CRYSTAL_D.get());
                        output.accept(ModMaterials.MONSTER_CRYSTAL_C.get());
                        output.accept(ModMaterials.MONSTER_CRYSTAL_B.get());
                        output.accept(ModMaterials.MONSTER_CRYSTAL_A.get());
                        output.accept(ModMaterials.MONSTER_CRYSTAL_S.get());
                        output.accept(ModNature.GLOWCAP_GILLS.get());
                        output.accept(ModNature.VIOLET_CAP.get());
                        output.accept(ModNature.SKYWOOD_LOG.get());
                        output.accept(ModNature.SKYWOOD_PLANKS.get());
                        output.accept(ModNature.STRIPPED_SKYWOOD_LOG.get());
                        output.accept(ModNature.SKYWOOD_WOOD.get());
                        output.accept(ModNature.STRIPPED_SKYWOOD_WOOD.get());
                        output.accept(ModNature.SKYWOOD_SLAB.get());
                        output.accept(ModNature.SKYWOOD_STAIRS.get());
                        output.accept(ModNature.SKYWOOD_FENCE.get());
                        output.accept(ModNature.SKYWOOD_FENCE_GATE.get());
                        output.accept(ModNature.SKYWOOD_DOOR.get());
                        output.accept(ModNature.SKYWOOD_TRAPDOOR.get());
                        output.accept(ModNature.SKYWOOD_BUTTON.get());
                        output.accept(ModNature.SKYWOOD_PRESSURE_PLATE.get());
                        output.accept(ModNature.SKYWOOD_SAPLING.get());
                        output.accept(ModNature.SKYWOOD_LEAVES.get());
                        output.accept(ModNature.LIMESTONE.get());
                        output.accept(ModNature.BAOBAB_LOG.get());
                        output.accept(ModNature.BAOBAB_PLANKS.get());
                        output.accept(ModNature.STRIPPED_BAOBAB_LOG.get());
                        output.accept(ModNature.BAOBAB_WOOD.get());
                        output.accept(ModNature.STRIPPED_BAOBAB_WOOD.get());
                        output.accept(ModNature.BAOBAB_SLAB.get());
                        output.accept(ModNature.BAOBAB_STAIRS.get());
                        output.accept(ModNature.BAOBAB_FENCE.get());
                        output.accept(ModNature.BAOBAB_FENCE_GATE.get());
                        output.accept(ModNature.BAOBAB_DOOR.get());
                        output.accept(ModNature.BAOBAB_TRAPDOOR.get());
                        output.accept(ModNature.BAOBAB_BUTTON.get());
                        output.accept(ModNature.BAOBAB_PRESSURE_PLATE.get());
                        output.accept(ModNature.BAOBAB_SAPLING.get());
                        output.accept(ModNature.BAOBAB_LEAVES.get());
                        output.accept(ModNature.SALT_CRUST.get());
                        output.accept(ModNature.BLACK_SAND.get());
                        output.accept(ModNature.CINDER.get());
                        output.accept(ModItems.SALT.get());
                        output.accept(ModNature.SALT_BLOCK.get());
                        output.accept(ModNature.POLISHED_SALT.get());
                        output.accept(ModNature.SALT_BRICKS.get());
                        output.accept(ModNature.SALT_BRICK_SLAB.get());
                        output.accept(ModNature.SALT_BRICK_STAIRS.get());
                        output.accept(ModNature.SALT_BRICK_WALL.get());
                        output.accept(ModItems.BRINE_REED.get());
                        output.accept(ModNature.BRINE_REEDS.get());
                        output.accept(ModNature.REED_BASKET.get());
                        output.accept(ModNature.ROPE_RAIL.get());
                        output.accept(ModNature.BRIDGE_BOARD.get());
                        output.accept(ModNature.SPIRIT_BAMBOO_BLOCK.get());
                        output.accept(ModNature.SPIRIT_BAMBOO_LEAVES.get());
                        output.accept(ModNature.SPIRIT_BAMBOO_PLANKS.get());
                        output.accept(ModNature.SPIRIT_BAMBOO_SLAB.get());
                        output.accept(ModNature.SPIRIT_BAMBOO_STAIRS.get());
                        output.accept(ModNature.SPIRIT_BAMBOO_FENCE.get());
                        output.accept(ModNature.SPIRIT_BAMBOO_FENCE_GATE.get());
                        output.accept(ModNature.SPIRIT_BAMBOO_DOOR.get());
                        output.accept(ModNature.SPIRIT_BAMBOO_TRAPDOOR.get());
                        output.accept(ModNature.LOTUS_PAD.get());
                        output.accept(ModNature.FLOWERING_LOTUS.get());
                        output.accept(ModItems.PINK_LOTUS.get());
                        output.accept(ModNature.SPIRIT_LANTERN.get());
                        output.accept(com.projectzero.koi.KoiContent.POND_LANTERN.get());
                        output.accept(com.projectzero.koi.KoiContent.BAMBOO_TIPPER.get());
                        output.accept(com.projectzero.koi.KoiContent.RIVER_PEBBLES.get());
                        output.accept(ModMill.WINDMILL_SAILS.get());
                        output.accept(ModMill.WATER_WHEEL.get());
                        output.accept(com.projectzero.koi.KoiContent.KOI_BUCKET.get());
                        output.accept(com.projectzero.koi.KoiContent.KOI_FEED.get());
                        output.accept(ModNature.LIGHT_SHAFT.get());
                        output.accept(ModNature.MANA_CRYSTAL_BLOCK.get());
                        output.accept(ModNature.FIREFLY_BUSH.get());
                        output.accept(ModNature.GLOWCAP_SHELF.get());
                        output.accept(ModNature.BRACKEN.get());
                        output.accept(ModNature.EMBERLEAF.get());
                        output.accept(ModNature.DOGROSE.get());
                        output.accept(ModNature.MOORBELL.get());
                        output.accept(ModNature.SILVERBRUSH.get());
                        output.accept(ModNature.JUNIPER.get());
                        output.accept(ModNature.BROADFAN.get());
                        output.accept(ModNature.MIREWILLOW.get());
                        output.accept(ModNature.ELFBELL.get());
                        output.accept(ModNature.CRAGROOT.get());
                        output.accept(ModNature.DEWCUP.get());
                        output.accept(ModNature.BLADE_ALOE.get());
                        output.accept(ModNature.TIDEBULB.get());
                        output.accept(ModNature.SULFUR_SPIKES.get());
                        output.accept(ModNature.RIMEBLOOM.get());
                        output.accept(ModNature.SNOWCOTTON.get());
                        output.accept(ModNature.MARSHLIGHT.get());
                        output.accept(ModNature.WINDPLUME.get());
                        output.accept(ModNature.RICE.get());
                        output.accept(ModItems.BLOOD_FIBRE.get());
                        output.accept(ModNature.BLOOD_GRASS.get());
                        output.accept(ModNature.TALL_BLOOD_GRASS.get());
                        output.accept(ModNature.THORNWOOD_LOG.get());
                        output.accept(ModNature.THORNWOOD_PLANKS.get());
                        output.accept(ModNature.STRIPPED_THORNWOOD_LOG.get());
                        output.accept(ModNature.STRIPPED_THORNWOOD_WOOD.get());
                        output.accept(ModNature.THORNWOOD_WOOD.get());
                        output.accept(ModNature.THORNWOOD_SLAB.get());
                        output.accept(ModNature.THORNWOOD_STAIRS.get());
                        output.accept(ModNature.THORNWOOD_FENCE.get());
                        output.accept(ModNature.THORNWOOD_FENCE_GATE.get());
                        output.accept(ModNature.THORNWOOD_DOOR.get());
                        output.accept(ModNature.THORNWOOD_TRAPDOOR.get());
                        output.accept(ModNature.THORNWOOD_THORNS.get());
                        output.accept(ModNature.THORNWOOD_SAPLING.get());
                        output.accept(ModNature.THORNWOOD_LEAVES.get());
                        output.accept(ModNature.MANA_GLASS.get());
                        output.accept(ModNature.MANA_GLASS_PANE.get());
                        output.accept(ModNature.CRYSTAL_MOSS.get());
                        output.accept(ModNature.CRYSTAL_MOSS_CARPET.get());
                        output.accept(ModNature.MANA_LAMP.get());
                        for (var b : ModCity.all()) output.accept(b.get());
                        for (var b : ModSkyline.all()) output.accept(b.get());
                        for (var b : ModStreetscape.all()) output.accept(b.get());
                        for (var i : ModTransit.items()) output.accept(i.get());
                        for (var b : ModFurniture.all()) output.accept(b.get());
                        output.accept(ModItems.MANA_GLASS_MIX.get());
                        output.accept(ModItems.AWAKENING_SHARD.get());
                        output.accept(ModItems.SHARD_VESSEL.get());
                        ModSystemContent.items().forEach(output::accept);
                        output.accept(ModItems.SKILLBOOK.get());
                        output.accept(ModItems.MANA_CRYSTAL_BLOCK.get());
                        output.accept(ModItems.MANA_CRYSTAL_SHARD.get());
                        output.accept(ModItems.BOND_CRYSTAL.get());
                        output.accept(ModItems.LEATHER_SATCHEL.get());
                        output.accept(ModItems.HUNTERS_PACK.get());
                        output.accept(ModItems.RANK_PACK.get());
                        output.accept(ModItems.AWAKENING_CRYSTAL.get());
                        output.accept(ModItems.AWAKENING_CORE.get());
                        output.accept(ModItems.AWAKENING_CRYSTAL_DEEP.get());
                        output.accept(ModItems.AWAKENING_CLUSTER.get());
                        output.accept(ModItems.IRON_GAUNTLETS.get());
                        output.accept(ModItems.COPPER_RING.get());
                        output.accept(ModItems.SILVER_RING.get());
                        output.accept(ModItems.GOLD_RING.get());
                        output.accept(ModItems.BONE_AMULET.get());
                        output.accept(ModItems.OBSIDIAN_EARRINGS.get());
                        output.accept(ModItems.LEATHER_BELT.get());
                        output.accept(ModItems.HUNTER_CHARM.get());
                        output.accept(ModItems.MANA_CHARM.get());
                        output.accept(ModItems.BUCKLER.get());
                        output.accept(ModItems.ROUND_SHIELD.get());
                        output.accept(ModItems.KITE_SHIELD.get());
                        output.accept(ModItems.TOWER_SHIELD.get());
                        output.accept(ModItems.ASSOCIATION_DESK.get());
                        output.accept(ModItems.COACH_PANEL_TEAK.get());
                        output.accept(ModItems.COACH_WINDOW.get());
                        output.accept(ModItems.TRAIN_BODY.get());
                        output.accept(ModItems.TRAIN_BODY_STRIPE.get());
                        output.accept(ModItems.TRAIN_WINDOW.get());
                        output.accept(ModItems.COACH_SEAT.get());
                        output.accept(ModItems.TRAIN_SEAT.get());
                        output.accept(ModItems.COACH_TABLE.get());
                        output.accept(ModItems.LUGGAGE_RACK.get());
                        output.accept(ModItems.TRAIN_CORD.get());
                        output.accept(ModItems.TRAIN_CEILING_LIGHT.get());
                        output.accept(ModItems.TRAIN_BOGIE.get());
                        output.accept(ModItems.LOCO_WHEEL.get());
                        output.accept(ModItems.TRAIN_SLIDING_DOOR.get());
                        output.accept(ModItems.EMU_FRONT_AZURE.get());
                        output.accept(ModItems.EMU_FRONT_EMBER.get());
                        output.accept(ModItems.LOCO_FRONT.get());
                        output.accept(ModItems.EMU_CAB.get());
                        output.accept(ModItems.LOCO_CAB.get());
                        output.accept(ModItems.DRIVER_SEAT.get());
                        output.accept(ModItems.HUNTER_LICENSE.get());
                        output.accept(ModItems.ASSOCIATION_CHARTER.get());
                        output.accept(ModItems.BOUNTY_BOARD.get());
                        output.accept(ModItems.RANKING_BOARD.get());
                        output.accept(ModItems.ASSOCIATION_SIGN.get());
                        output.accept(ModItems.BOUNTY_SLIP.get());
                        output.accept(ModItems.SECT_POST.get());
                        output.accept(ModItems.CLEAR_BREATH_PILL.get());
                        output.accept(ModItems.STEADY_ROOT_PILL.get());
                        output.accept(ModItems.LIGHT_BODY_PILL.get());
                        output.accept(ModItems.SUN_OIL.get());
                        output.accept(ModItems.FROST_OIL.get());
                        output.accept(ModItems.BLIGHT_OIL.get());
                        output.accept(ModItems.LAKELIGHT.get());
                        output.accept(ModItems.THORNWAKE.get());
                        output.accept(ModItems.VOLLEY_CROWN.get());
                        output.accept(ModItems.STORMSPIRE.get());
                        output.accept(ModItems.MIRRORWALL.get());
                        output.accept(ModItems.DAWNLANCE.get());
                        output.accept(ModItems.PACTBREAKER.get());
                        output.accept(ModItems.TRAINING_STAFF.get());
                        output.accept(ModItems.IRON_SHOD_STAFF.get());
                        output.accept(ModItems.BROOM.get());
                        output.accept(ModItems.CONDENSED_RUIN_STAFF.get());
                        output.accept(ModItems.PILLARSTONE_STAFF.get());
                        output.accept(ModItems.STONE_CIRCLET.get());
                        output.accept(ModItems.FOUNDING_SCRIPTURE.get());
                        output.accept(ModItems.STOLEN_SECT_RELIC.get());
                        output.accept(ModMaterials.CLOUDSTEP_FUR.get());
                        output.accept(ModMaterials.PILLARSTONE_PLATE.get());
                        output.accept(ModMaterials.MANA_GEL.get());
                        output.accept(ModMaterials.BRINE_JELLY.get());
                        output.accept(ModMaterials.SULFUR_CORE.get());
                        output.accept(ModMaterials.BOG_OOZE.get());
                        output.accept(ModMaterials.RIME_SLIMEBALL.get());
                        output.accept(ModItems.SPORE_CROWN.get());
                        output.accept(ModMaterials.SNAPJAW_PETAL.get());
                        output.accept(ModMaterials.SPITBLOOM_SAC.get());
                        output.accept(ModMaterials.THORNWALKER_BARK.get());
                        output.accept(ModMaterials.RIFT_VINE_TENDRIL.get());
                        output.accept(ModMaterials.SPORE_MOTHER_CAP.get());
                        output.accept(ModItems.CAMP_POST.get());
                        output.accept(ModItems.WARBOSS_TUSK_CHARM.get());
                        output.accept(ModItems.MOSSBACK_HEARTWOOD.get());
                        output.accept(ModMaterials.ORC_TUSK.get());
                        output.accept(ModMaterials.BONECALLER_FETISH.get());
                        output.accept(ModMaterials.WARG_PELT.get());
                        output.accept(ModMaterials.GNAWER_TOOTH.get());
                        output.accept(ModMaterials.LANTERN_CHITIN.get());
                        output.accept(ModMaterials.SILKFANG_SILK.get());
                        output.accept(ModMaterials.LOOM_HEARTSILK.get());
                        output.accept(ModMaterials.RAMPAGER_TUSK.get());
                        output.accept(ModMaterials.GRAVEMOTH_DUST.get());
                        output.accept(ModMaterials.SCALEKIN_SHELL.get());
                        output.accept(ModMaterials.VOW_EMBER.get());
                        output.accept(ModMaterials.RIME_SHARD.get());
                        output.accept(ModMaterials.GRAVE_SALT.get());
                        output.accept(ModMaterials.WARBOSS_CLEAVER_SHARD.get());
                        output.accept(ModMaterials.ROOTWALKER_HEART.get());
                        output.accept(ModMaterials.MOSSBACK_AMBER.get());
                        output.accept(ModItems.CAPTAINS_WAR_HORN.get());
                        output.accept(ModItems.HIDDEN_SEAL.get());
                        output.accept(ModMaterials.DUSK_CLOTH.get());
                        output.accept(ModMaterials.HEXWEAVER_SIGIL.get());
                        output.accept(ModMaterials.WYVERN_SCALE.get());
                        output.accept(ModMaterials.WYVERN_HIDE.get());
                        output.accept(ModMaterials.WYVERN_BONE.get());
                        output.accept(ModMaterials.DRAKE_SCALE.get());
                        output.accept(ModMaterials.SERPENT_SCALE.get());
                        output.accept(ModMaterials.HOBGOBLIN_SPEARHEAD.get());
                        output.accept(ModMaterials.SWORN_BLADE_SHARD.get());
                        output.accept(ModMaterials.DUSK_EDGE.get());
                        output.accept(ModItems.WYVERN_SADDLE.get());
                        output.accept(ModItems.WYVERNHIDE_HELMET.get());
                        output.accept(ModItems.WYVERNHIDE_CHESTPLATE.get());
                        output.accept(ModItems.WYVERNHIDE_LEGGINGS.get());
                        output.accept(ModItems.WYVERNHIDE_BOOTS.get());
                        output.accept(ModItems.WYVERN_BONE_SPEAR.get());
                        output.accept(ModItems.WYVERN_BONE_GREATSWORD.get());
                        output.accept(ModItems.IRON_DAGGER.get());
                        output.accept(ModItems.IRON_SHORTSWORD.get());
                        output.accept(ModItems.IRON_SABRE.get());
                        output.accept(ModItems.IRON_KATANA.get());
                        output.accept(ModItems.IRON_RAPIER.get());
                        output.accept(ModItems.IRON_SPEAR.get());
                        output.accept(ModItems.IRON_GREATSWORD.get());
                        output.accept(ModItems.IRON_GREAT_AXE.get());
                        output.accept(ModItems.IRON_SCYTHE.get());
                        output.accept(ModItems.LEATHER_WHIP.get());
                        output.accept(ModItems.IRON_WARHAMMER.get());
                        output.accept(ModItems.GNAWTOOTH.get());
                        output.accept(ModItems.TUSKBREAKER.get());
                        output.accept(ModItems.LINEHOLDER.get());
                        output.accept(ModItems.OATHKEEPER.get());
                        output.accept(ModItems.RIMEFANG.get());
                        output.accept(ModItems.RAVAGERS_CLEAVER.get());
                        output.accept(ModItems.MIREREAP.get());
                        output.accept(ModItems.DUSKVEIL.get());
                        output.accept(ModItems.TIDEGLASS_HELM.get());
                        output.accept(ModItems.GILLROOT_DRAUGHT.get());
                        output.accept(ModItems.EAR_WAX.get());
                        output.accept(com.projectzero.gods.GodContent.SEA_KINGS_TINE.get());
                        output.accept(com.projectzero.gods.GodContent.THUNDER_HAMMERHEAD.get());
                        output.accept(com.projectzero.gods.GodContent.WAR_GODS_SPEARHEAD.get());
                        output.accept(com.projectzero.gods.GodContent.HELS_HALF_MASK.get());
                        output.accept(com.projectzero.gods.GodContent.OATH_SEAT_ITEM.get());
                        com.projectzero.reach.ReachBlocks.items().forEach(output::accept);
                        com.projectzero.reach.ReachItems.all().forEach(output::accept);
                        output.accept(ModItems.ELDER_HYDRA_EYE.get());
                        output.accept(ModItems.HYDRA_BRAZIER.get());
                        output.accept(ModItems.HYDRA_CAPSTONE.get());
                        output.accept(ModItems.BINDING_TALISMAN.get());
                        output.accept(ModItems.BRONZE_QUILL_ARROW.get());
                        output.accept(ModItems.WIDOWS_MASK.get());
                        output.accept(ModItems.MISMANE_MANTLE.get());
                        output.accept(ModItems.THRICEMAW_COLLAR.get());
                        output.accept(ModMaterials.TARNMARE_MANE.get());
                        output.accept(ModMaterials.RIVER_STONE_HOOF.get());
                        output.accept(ModMaterials.GRAVE_WRAP.get());
                        output.accept(ModMaterials.TALISMAN_SCRAP.get());
                        output.accept(ModMaterials.BRONZE_QUILL.get());
                        output.accept(ModMaterials.SNATCHWING_FEATHER.get());
                        output.accept(ModMaterials.ONESTILT_PLUME.get());
                        output.accept(ModMaterials.BONE_BEAK.get());
                        output.accept(ModMaterials.HOOKWING_FEATHER.get());
                        output.accept(ModMaterials.HOOKED_BEAK.get());
                        output.accept(ModMaterials.HOARDMAW_COIN_SCALE.get());
                        output.accept(ModMaterials.MARBLE_SCALE.get());
                        output.accept(ModMaterials.STONE_SNAKE_LOCK.get());
                        output.accept(ModMaterials.MISMANE_PELT.get());
                        output.accept(ModMaterials.RAM_HORN.get());
                        output.accept(ModMaterials.SERPENT_TAIL_FANG.get());
                        output.accept(ModMaterials.CHAIN_MANE_LINK.get());
                        output.accept(ModMaterials.THREE_FANG.get());
                        output.accept(ModItems.STILLWATER_DRAUGHT.get());
                        output.accept(ModMaterials.BRIAR_HEARTWOOD.get());
                        output.accept(ModItems.GUILD_HALL_CHARTER.get());
                        output.accept(ModItems.GUILD_CHEST.get());
                        output.accept(ModItems.HUNTERS_ROAD.get());
                        output.accept(ModItems.BICYCLE.get());
                        output.accept(ModItems.FAERING.get());
                        output.accept(ModItems.LONGSHIP.get());
                        output.accept(ModItems.APPRENTICE_WAND.get());
                        output.accept(ModItems.APPRENTICE_STAFF.get());
                        output.accept(ModItems.APPRENTICE_TOME.get());
                        output.accept(ModItems.APPRENTICE_ORB.get());
                        for (com.projectzero.magic.armor.MageSet set : com.projectzero.magic.armor.MageSet.values()) {
                            for (net.minecraft.world.item.Item it : com.projectzero.magic.armor.MageArmor.allItems()) {
                                output.accept(com.projectzero.magic.armor.MageArmor.create(it, set));
                            }
                        }
                        for (com.projectzero.magic.MagicElement e : com.projectzero.magic.MagicElement.values()) {
                            for (net.minecraft.world.item.Item it : new net.minecraft.world.item.Item[] {ModItems.SCHOOL_RUNE.get(), ModItems.SCHOOL_STITCH.get()}) {
                                net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(it);
                                st.set(com.projectzero.registry.ModDataComponents.RUNE_ELEMENT.get(), e.id());
                                output.accept(st);
                            }
                        }
                        output.accept(ModItems.MANA_STITCH.get());
                        output.accept(ModItems.SWIFTWEAVE_STITCH.get());
                        output.accept(ModItems.WARDTHREAD_STITCH.get());
                        output.accept(ModItems.UNPICKING_NEEDLE.get());
                        output.accept(ModItems.RUNELOOM.get());
                        output.accept(ModItems.SKILL_WORKBENCH.get());
                        output.accept(ModItems.SPIRE_CHARTER.get());
                        for (com.projectzero.magic.MagicElement e : com.projectzero.magic.MagicElement.values()) {
                            net.minecraft.world.item.Item gem = ModItems.coreGem(e);
                            if (gem != null) output.accept(gem);
                        }
                    })
                    .build());

    /** "Project Zero: Testing": creative test wands only (MAGIC-COMBAT-PLAN §3a2). */
    public static final RegistryObject<CreativeModeTab> TESTING = TABS.register("testing",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.projectzero.testing"))
                    .icon(() -> new ItemStack(ModItems.TEST_WAND_ARCANE.get()))
                    .withTabsBefore(MAIN.getKey())
                    .displayItems((params, output) -> {
                        for (com.projectzero.magic.MagicElement e : com.projectzero.magic.MagicElement.values()) {
                            net.minecraft.world.item.Item wand = ModItems.testWand(e);
                            if (wand != null) output.accept(wand);
                        }
                    })
                    .build());

    /** "Project Zero: Spawn Eggs": one egg per mob, boss and NPC, for testing without /summon. */
    public static final RegistryObject<CreativeModeTab> SPAWN_EGGS = TABS.register("spawn_eggs",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.projectzero.spawn_eggs"))
                    .icon(() -> new ItemStack(ModSpawnEggs.HOUZHAN_SPAWN_EGG.get()))
                    .withTabsBefore(TESTING.getKey())
                    .displayItems((params, output) -> {
                        for (java.util.function.Supplier<net.minecraft.world.item.Item> egg : ModSpawnEggs.ALL) {
                            output.accept(egg.get());
                        }
                        com.projectzero.gods.GodContent.eggs().forEach(output::accept);
                        com.projectzero.reach.ReachContent.eggs().forEach(output::accept);
                        output.accept(com.projectzero.koi.KoiContent.KOI_SPAWN_EGG.get());
                    })
                    .build());
}
