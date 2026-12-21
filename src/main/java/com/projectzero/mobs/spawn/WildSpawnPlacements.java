package com.projectzero.mobs.spawn;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Natural overworld spawns for monsters that so far only appeared in gates or quests (owner 2026-12-20:
 * "natural spawns of mobs"). The biomes are in {@code data/projectzero/forge/biome_modifier/*_wild_spawns.json}:
 * hobgoblin squads beside the goblins (Baobab Savanna, Tsingy), Duskborn in the Mana Wastes, mist wraiths on the
 * Sky Pillars (DESIGN-DOCUMENT §22f roster). All need darkness like vanilla monsters, so the Duskborn keep their
 * "avoid bright light" habit and the wraiths come out at night.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WildSpawnPlacements {
    private WildSpawnPlacements() {}

    @SubscribeEvent
    public static void onSpawnPlacements(SpawnPlacementRegisterEvent event) {
        List<EntityType<? extends Monster>> monsters = List.of(
                ModEntities.HOBGOBLIN_SPEARMAN.get(), ModEntities.HOBGOBLIN_SHIELDBEARER.get(),
                ModEntities.HOBGOBLIN_CAPTAIN.get(),
                ModEntities.DUSK_BLADE.get(), ModEntities.DUSK_ARCHER.get(), ModEntities.HEXWEAVER.get(),
                ModEntities.DUSK_WARDEN.get(), ModEntities.DUSKBORN_SPELLBLADE.get(),
                ModEntities.MIST_WRAITH.get());
        for (EntityType<? extends Monster> type : monsters) {
            register(event, type);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Monster> void register(SpawnPlacementRegisterEvent event, EntityType<?> type) {
        event.register((EntityType<T>) type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
