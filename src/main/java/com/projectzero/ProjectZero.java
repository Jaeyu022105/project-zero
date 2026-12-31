package com.projectzero;

import com.projectzero.gates.GateRules;
import com.projectzero.network.ModNetwork;
import com.projectzero.registry.ModBlockEntities;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModCreativeTabs;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModLootModifiers;
import com.projectzero.registry.ModMenus;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Entry point for Project Zero.
 *
 * Feature areas live in their own packages so later systems (gates, dungeons, bosses)
 * can plug in without touching the leveling code:
 *   leveling/  player level, XP, stats and their effects (server authoritative)
 *   network/   packets between server and client
 *   client/    key bindings, status window, client-side caches
 *   registry/  blocks, items, creative tab
 *   awakening/ Awakening Stones (job rerolls)
 *   domain/    the Library domain (job choice ceremony)
 *   worldgen/  our biomes (TerraBlender region, surface rules)
 */
@Mod(ProjectZero.MOD_ID)
public final class ProjectZero {
    public static final String MOD_ID = "projectzero";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ProjectZero(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        ModDataComponents.DATA_COMPONENTS.register(modBus);
        com.projectzero.registry.ModNature.init();
        com.projectzero.registry.ModCity.init();
        com.projectzero.registry.ModSkyline.init();
        com.projectzero.registry.ModStreetscape.init();
        com.projectzero.registry.ModTransit.init();
        com.projectzero.registry.ModFurniture.init();
        com.projectzero.koi.KoiContent.init();
        com.projectzero.registry.ModMill.init();
        com.projectzero.registry.ModMaterials.init();
        com.projectzero.registry.ModSystemContent.init();
        ModBlocks.BLOCKS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        com.projectzero.registry.ModArmorMaterials.MATERIALS.register(modBus);
        com.projectzero.registry.ModSpawnEggs.init();
        ModItems.ITEMS.register(modBus);
        com.projectzero.registry.ModSounds.SOUNDS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        com.projectzero.wave.WaveEntities.register(modBus);
        com.projectzero.sea.SeaEntities.register(modBus);
        com.projectzero.myth.MythEntities.register(modBus);
        com.projectzero.den.DenEntities.register(modBus);
        com.projectzero.mobs.siren.SirenEffects.init();
        com.projectzero.gods.GodContent.init();
        com.projectzero.reach.ReachBlocks.init();
        com.projectzero.reach.ReachItems.init();
        com.projectzero.reach.ReachContent.init();
        com.projectzero.reach.world.ReachGenerator.GENERATORS.register(modBus);
        com.projectzero.myth.MythEffects.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModLootModifiers.LOOT_MODIFIERS.register(modBus);
        com.projectzero.fx.ModParticles.PARTICLES.register(modBus);
        com.projectzero.registry.ModFeatures.FEATURES.register(modBus);
        com.projectzero.registry.ModFeatures.TREE_DECORATORS.register(modBus);
        com.projectzero.registry.ModFeatures.PLACEMENT_MODIFIERS.register(modBus);
        com.projectzero.registry.ModStructures.TYPES.register(modBus);
        com.projectzero.registry.ModStructures.PIECES.register(modBus);
        com.projectzero.worldgen.continent.ContinentWorldgen.register(modBus);
        modBus.addListener(com.projectzero.worldgen.ModWorldgen::onCommonSetup);

        GateRules.init();
        com.projectzero.gates.red.RedGateRules.init();
        com.projectzero.gates.hidden.HiddenDungeonRules.init();
        com.projectzero.gates.HardStartRules.init();
        com.projectzero.gates.SealedZoneRules.init();
        com.projectzero.magic.BlockBlast.init();
        com.projectzero.story.StoryRules.init();
        com.projectzero.story.Act2KneelingCourtController.init();
        com.projectzero.worldgen.town.TownRules.init();
        context.registerConfig(net.minecraftforge.fml.config.ModConfig.Type.CLIENT, com.projectzero.config.ClientConfig.SPEC);
        context.registerConfig(net.minecraftforge.fml.config.ModConfig.Type.SERVER, com.projectzero.config.ServerConfig.SPEC);
        ModNetwork.register();
        com.projectzero.magic.MagicSpells.init();
        LOGGER.info("[System] Project Zero loaded. Welcome, Player.");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
