package com.projectzero.registry;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.MistfallCavePiece;
import com.projectzero.worldgen.MistfallCaveStructure;
import com.projectzero.worldgen.WorldTreePiece;
import com.projectzero.worldgen.WorldTreeStructure;
import com.projectzero.worldgen.town.FrontierTownPiece;
import com.projectzero.worldgen.town.FrontierTownStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Our structure types and piece types. Placement lives in data/projectzero/worldgen/structure(_set). */
public final class ModStructures {
    private ModStructures() {}

    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, ProjectZero.MOD_ID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, ProjectZero.MOD_ID);

    public static final RegistryObject<StructureType<WorldTreeStructure>> WORLD_TREE = TYPES.register("world_tree", () -> () -> WorldTreeStructure.CODEC);
    public static final RegistryObject<StructurePieceType> WORLD_TREE_PIECE = PIECES.register("world_tree", () -> (StructurePieceType) WorldTreePiece::new);

    /** Elven tree villages and dwarven holds, and the piece they share with the elves' city (peoples/settle). */
    public static final RegistryObject<StructureType<com.projectzero.peoples.settle.SettlementStructure>> SETTLEMENT = TYPES.register("settlement", () -> () -> com.projectzero.peoples.settle.SettlementStructure.CODEC);
    public static final RegistryObject<StructurePieceType> SETTLEMENT_PIECE = PIECES.register("settlement", () -> (StructurePieceType) com.projectzero.peoples.settle.SettlementPiece::new);

    public static final RegistryObject<StructureType<MistfallCaveStructure>> MISTFALL_CAVE =
            TYPES.register("mistfall_cave", () -> () -> MistfallCaveStructure.CODEC);
    public static final RegistryObject<StructurePieceType> MISTFALL_CAVE_PIECE =
            PIECES.register("mistfall_cave", () -> (StructurePieceType) MistfallCavePiece::new);

    public static final RegistryObject<StructureType<com.projectzero.worldgen.ChainpitStructure>> CHAINPIT =
            TYPES.register("chainpit", () -> () -> com.projectzero.worldgen.ChainpitStructure.CODEC);
    public static final RegistryObject<StructurePieceType> CHAINPIT_PIECE =
            PIECES.register("chainpit", () -> (StructurePieceType) com.projectzero.worldgen.ChainpitPiece::new);

    public static final RegistryObject<StructureType<com.projectzero.worldgen.ScaldingGateStructure>> SCALDING_GATE =
            TYPES.register("scalding_gate", () -> () -> com.projectzero.worldgen.ScaldingGateStructure.CODEC);
    public static final RegistryObject<StructurePieceType> SCALDING_GATE_PIECE =
            PIECES.register("scalding_gate", () -> (StructurePieceType) com.projectzero.worldgen.ScaldingGatePiece::new);
    public static final RegistryObject<StructurePieceType> ROOT_HOLLOW_PIECE =
            PIECES.register("root_hollow", () -> (StructurePieceType) com.projectzero.worldgen.RootHollowPiece::new);
    public static final RegistryObject<StructureType<com.projectzero.worldgen.GlassHollowStructure>> GLASS_HOLLOW =
            TYPES.register("glass_hollow", () -> () -> com.projectzero.worldgen.GlassHollowStructure.CODEC);
    public static final RegistryObject<StructurePieceType> GLASS_HOLLOW_PIECE =
            PIECES.register("glass_hollow", () -> (StructurePieceType) com.projectzero.worldgen.GlassHollowPiece::new);

    public static final RegistryObject<StructureType<FrontierTownStructure>> FRONTIER_TOWN =
            TYPES.register("frontier_town", () -> () -> FrontierTownStructure.CODEC);
    public static final RegistryObject<StructureType<com.projectzero.worldgen.civ.CivilizationStructure>> CIVILIZATION =
            TYPES.register("civilization", () -> () -> com.projectzero.worldgen.civ.CivilizationStructure.CODEC);
    public static final RegistryObject<StructurePieceType> FRONTIER_TOWN_PIECE =
            PIECES.register("frontier_town", () -> (StructurePieceType) FrontierTownPiece::new);
    public static final RegistryObject<StructurePieceType> SETTLEMENT_TERRAIN_PIECE =
            PIECES.register("settlement_terrain", () -> (StructurePieceType) com.projectzero.worldgen.civ.SettlementStructurePieces.TerrainPiece::new);
    public static final RegistryObject<StructurePieceType> SETTLEMENT_BUILDING_PIECE =
            PIECES.register("settlement_building", () -> (StructurePieceType) com.projectzero.worldgen.civ.SettlementStructurePieces.BuildingPiece::new);

    public static final RegistryObject<StructureType<com.projectzero.towers.FloorTowerStructure>> FLOOR_TOWER =
            TYPES.register("floor_tower", () -> () -> com.projectzero.towers.FloorTowerStructure.CODEC);
    public static final RegistryObject<StructurePieceType> FLOOR_TOWER_PIECE =
            PIECES.register("floor_tower", () -> (StructurePieceType) com.projectzero.towers.FloorTowerPiece::new);

    public static final RegistryObject<StructureType<com.projectzero.worldgen.landmark.LandmarkStructure>> LANDMARK =
            TYPES.register("landmark", () -> () -> com.projectzero.worldgen.landmark.LandmarkStructure.CODEC);
    public static final RegistryObject<StructurePieceType> LANDMARK_PIECE =
            PIECES.register("landmark", () -> (StructurePieceType) com.projectzero.worldgen.landmark.LandmarkPiece::new);

    public static final RegistryObject<StructureType<com.projectzero.worldgen.MireHydraTempleStructure>> MIRE_HYDRA_TEMPLE =
            TYPES.register("mire_hydra_temple", () -> () -> com.projectzero.worldgen.MireHydraTempleStructure.CODEC);
    public static final RegistryObject<StructurePieceType> MIRE_HYDRA_TEMPLE_PIECE =
            PIECES.register("mire_hydra_temple", () -> (StructurePieceType) com.projectzero.worldgen.MireHydraTemplePiece::new);

    public static final RegistryObject<StructureType<com.projectzero.worldgen.MarblewidowGardenStructure>> MARBLEWIDOW_GARDEN =
            TYPES.register("marblewidow_garden", () -> () -> com.projectzero.worldgen.MarblewidowGardenStructure.CODEC);
    public static final RegistryObject<StructurePieceType> MARBLEWIDOW_GARDEN_PIECE =
            PIECES.register("marblewidow_garden", () -> (StructurePieceType) com.projectzero.worldgen.MarblewidowGardenPiece::new);

    public static final RegistryObject<StructureType<com.projectzero.worldgen.MismaneDenStructure>> MISMANE_DEN =
            TYPES.register("mismane_den", () -> () -> com.projectzero.worldgen.MismaneDenStructure.CODEC);
    public static final RegistryObject<StructurePieceType> MISMANE_DEN_PIECE =
            PIECES.register("mismane_den", () -> (StructurePieceType) com.projectzero.worldgen.MismaneDenPiece::new);
}
