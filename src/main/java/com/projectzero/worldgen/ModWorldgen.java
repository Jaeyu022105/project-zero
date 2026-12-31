package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import terrablender.api.Regions;
import terrablender.api.SurfaceRuleManager;

/** Hooks our region and surface rules into TerraBlender during common setup. */
public final class ModWorldgen {
    private ModWorldgen() {}

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            Regions.register(new ProjectZeroRegion(ProjectZero.id("overworld")));
            SurfaceRuleManager.addSurfaceRules(SurfaceRuleManager.RuleCategory.OVERWORLD, ProjectZero.MOD_ID,
                    ModSurfaceRules.rules());
            // Exposed cliff rock bands and alpine bare-rock/snow caps also apply to vanilla biomes.
            SurfaceRuleManager.addToDefaultSurfaceRulesAtStage(
                    SurfaceRuleManager.RuleCategory.OVERWORLD,
                    SurfaceRuleManager.RuleStage.AFTER_BEDROCK,
                    0,
                    ModSurfaceRules.vanillaTerrainRules());
            com.projectzero.registry.ModFlammability.register();
            net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.put(
                    com.projectzero.registry.ModNature.CRYSTAL_MOSS.get(), 0.65F);
            net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.put(
                    com.projectzero.registry.ModNature.CRYSTAL_MOSS_CARPET.get(), 0.5F);
            for (var shrub : java.util.List.of(com.projectzero.registry.ModNature.BRACKEN, com.projectzero.registry.ModNature.EMBERLEAF, com.projectzero.registry.ModNature.DOGROSE, com.projectzero.registry.ModNature.MOORBELL,
                    com.projectzero.registry.ModNature.SILVERBRUSH, com.projectzero.registry.ModNature.JUNIPER, com.projectzero.registry.ModNature.BROADFAN, com.projectzero.registry.ModNature.MIREWILLOW)) {
                net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.put(shrub.get(), 0.65F);
            }
        });
    }
}
