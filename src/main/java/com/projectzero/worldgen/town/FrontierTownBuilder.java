package com.projectzero.worldgen.town;

import com.projectzero.association.building.AssociationBuilder;
import com.projectzero.association.building.AssociationTier;
import com.projectzero.awakening.CrystalFormation;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import com.projectzero.waypoints.WaypointSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Deterministic Frontier Town layout and block placer (DESIGN-DOCUMENT.md §16a).
 *
 * <p>Works both clipped to a chunk {@link BoundingBox} during worldgen ({@link FrontierTownPiece})
 * and live on a {@link ServerLevel} for world-spawn placement and {@code /pz town build}.
 * All placeholder blocks live in {@link FrontierTownPalette}.
 */
public final class FrontierTownBuilder {
    private FrontierTownBuilder() {}

    /** System owner UUID for pre-built town waypoint stones so no survival player accidentally deletes them. */
    public static final UUID TOWN_WAYPOINT_OWNER = UUID.fromString("00000000-0000-4000-8000-000000007042");

    public static final BlockPos ASSOCIATION_OFFSET = new BlockPos(0, 0, -11);
    public static final Direction ASSOCIATION_FACING = Direction.SOUTH;

    /** Relative origins (minX, 0, minZ) of the three shabby starter sheds (6x6 each, facing east). */
    public static final BlockPos[] SHED_ORIGINS = {
            new BlockPos(-25, 0, -10),
            new BlockPos(-25, 0, -2),
            new BlockPos(-25, 0, 6)
    };

    /** Mentor cottage (9x8, porch facing north) right beside the starter sheds. */
    public static final BlockPos MENTOR_COTTAGE_ORIGIN = new BlockPos(-22, 0, 15);

    /** Frontier Tavern (11x9, 2 floors, front door facing south toward west road). */
    public static final BlockPos TAVERN_ORIGIN = new BlockPos(-26, 0, -25);

    /** Town workplaces placed alongside the plaza and roads (§22i). */
    public static final BlockPos CARTER_YARD_OFFSET = new BlockPos(-14, 0, -13);
    public static final BlockPos FORGE_CORNER_OFFSET = new BlockPos(11, 0, -10);
    public static final BlockPos MARKET_STALL_OFFSET = new BlockPos(-12, 0, 4);

    /** Five plain two-room houses (9x7 each) with facing toward the nearest road. */
    public record HouseLot(int ox, int oz, Direction doorSide) {}
    public static final HouseLot[] HOUSE_LOTS = {
            new HouseLot(17, -10, Direction.WEST),
            new HouseLot(17, 1, Direction.WEST),
            new HouseLot(-9, 17, Direction.NORTH),
            new HouseLot(3, 17, Direction.NORTH),
            new HouseLot(17, -22, Direction.WEST)
    };

    /** Returns the player spawn position inside each starter shed (beside the straw bed). */
    public static List<BlockPos> shedSpawnSpots(BlockPos center) {
        List<BlockPos> spots = new ArrayList<>(SHED_ORIGINS.length);
        for (BlockPos off : SHED_ORIGINS) {
            spots.add(center.offset(off.getX() + 3, 1, off.getZ() + 3).immutable());
        }
        return spots;
    }

    /** Returns every pre-placed Waypoint Stone position inside the town's sheds and houses. */
    public static List<WaypointSpot> townWaypointSpots(BlockPos center, String townName) {
        List<WaypointSpot> out = new ArrayList<>();
        for (int i = 0; i < SHED_ORIGINS.length; i++) {
            BlockPos off = SHED_ORIGINS[i];
            out.add(new WaypointSpot(center.offset(off.getX() + 1, 1, off.getZ() + 4), townName + " Shed " + (i + 1)));
        }
        for (int i = 0; i < HOUSE_LOTS.length; i++) {
            HouseLot h = HOUSE_LOTS[i];
            out.add(new WaypointSpot(center.offset(h.ox() + 7, 1, h.oz() + 5), townName + " House " + (i + 1)));
        }
        return out;
    }

    public record WaypointSpot(BlockPos pos, String label) {}

    /** Porch position where Ysolde Varn sits during the day. */
    public static BlockPos mentorPorchPos(BlockPos center) {
        return center.offset(MENTOR_COTTAGE_ORIGIN.getX() + 4, 1, MENTOR_COTTAGE_ORIGIN.getZ()).immutable();
    }

    /** Indoor position inside Ysolde Varn's cottage for night time. */
    public static BlockPos mentorIndoorPos(BlockPos center) {
        return center.offset(MENTOR_COTTAGE_ORIGIN.getX() + 4, 1, MENTOR_COTTAGE_ORIGIN.getZ() + 4).immutable();
    }

    /** Open yard beside Ysolde's cottage where she runs dawn drills in Act III. */
    public static BlockPos mentorYardPos(BlockPos center) {
        return center.offset(-15, 1, 13).immutable();
    }

    /** Common room floor inside the Frontier Tavern where townsfolk and off-duty staff gather. */
    public static BlockPos tavernCommonRoomPos(BlockPos center) {
        return center.offset(TAVERN_ORIGIN.getX() + 5, 1, TAVERN_ORIGIN.getZ() + 5).immutable();
    }

    /** Standing spot behind the tavern bar counter for the tavernkeep. */
    public static BlockPos tavernBarPos(BlockPos center) {
        return center.offset(TAVERN_ORIGIN.getX() + 2, 1, TAVERN_ORIGIN.getZ() + 2).immutable();
    }

    /** Upstairs tavern room bed spot (room 0 = west room, room 1 = east room). */
    public static BlockPos tavernUpstairsBedPos(BlockPos center, int roomIdx) {
        int rx = roomIdx == 0 ? 2 : 8;
        return center.offset(TAVERN_ORIGIN.getX() + rx, 6, TAVERN_ORIGIN.getZ() + 2).immutable();
    }

    /** Bed positions inside the 5 plain two-room houses (each townsfolk's home bed). */
    public static List<BlockPos> houseBedSpots(BlockPos center) {
        List<BlockPos> out = new ArrayList<>(HOUSE_LOTS.length);
        for (HouseLot h : HOUSE_LOTS) {
            out.add(center.offset(h.ox() + 6, 1, h.oz() + 2).immutable());
        }
        return out;
    }

    /** Workplace coordinates for each Frontier Town job (§22i). */
    public static BlockPos workplacePos(BlockPos center, TownJob job) {
        return switch (job) {
            case FARMER -> center.offset(14, 1, 16).immutable();
            case WELL_KEEPER -> center.offset(-8, 1, 6).immutable();
            case CARTER -> center.offset(CARTER_YARD_OFFSET.getX() + 1, 1, CARTER_YARD_OFFSET.getZ() + 1).immutable();
            case SMITH_HELPER -> center.offset(FORGE_CORNER_OFFSET.getX() + 1, 1, FORGE_CORNER_OFFSET.getZ() + 1).immutable();
            case SHOPKEEP, BAKER, TANNER, GUARD, PRIEST, TICKET_MASTER, STATION_GUARD,
                 ALCHEMIST, HEALER, CLERK, SCHOLAR, FISHMONGER,
                 CONDUCTOR, TRAIN_DRIVER, TRAVELLER, COMMUTER, REALTOR, BUILDER, AUCTIONEER, ARENA_MASTER, CURIO_DEALER,
                 OATHBINDER, MANA_ENGINEER, SKY_MONK, RUNE_CARVER, SITE_WORKER ->
                    center.offset(MARKET_STALL_OFFSET.getX(), 1, MARKET_STALL_OFFSET.getZ() + 1).immutable();
            case CARPENTER -> center.offset(FORGE_CORNER_OFFSET.getX() + 1, 1, FORGE_CORNER_OFFSET.getZ() + 1).immutable();
            case STABLEHAND -> center.offset(CARTER_YARD_OFFSET.getX() + 1, 1, CARTER_YARD_OFFSET.getZ() + 1).immutable();
            case TAVERNKEEP -> tavernBarPos(center);
        };
    }

    /** Indoor home positions for ambient townsfolk (one per plain house). */
    public static List<BlockPos> houseInteriorSpots(BlockPos center) {
        List<BlockPos> out = new ArrayList<>(HOUSE_LOTS.length);
        for (HouseLot h : HOUSE_LOTS) {
            out.add(center.offset(h.ox() + 3, 1, h.oz() + 3).immutable());
        }
        return out;
    }

    /**
     * Places the entire town geometry clipped to {@code clip} (null = live unclipped placement).
     * Does not run {@link AssociationBuilder} or spawn entities; call {@link #finalizeLiveEntitiesAndAssociation}
     * on a loaded {@link ServerLevel} after blocks are in place.
     */
    public static void placeStructureBlocks(LevelAccessor level, BlockPos center, @Nullable BoundingBox clip,
                                            RandomSource random, boolean placeCrystalFormation) {
        int r = TownRules.TOWN_RADIUS;
        int flags = clip == null ? 3 : 2;

        // 1. Grade flat-ish circular pad (fill dips underneath, clear trees/bumps above).
        gradePad(level, center, r, clip, flags);

        // 2. Central stone plaza + well + notice post.
        buildPlaza(level, center, clip, random, flags);
        buildWell(level, center.offset(-7, 0, 5), clip, flags);
        buildNoticePost(level, center.offset(6, 0, 6), clip, flags);

        // 3. Dirt paths & small fenced wheat field.
        buildPaths(level, center, clip, random, flags);
        buildWheatField(level, center.offset(15, 0, 12), clip, flags);

        // 4. Three shabby starter sheds.
        for (int i = 0; i < SHED_ORIGINS.length; i++) {
            buildShabbyShed(level, center.offset(SHED_ORIGINS[i]), clip, random, flags);
        }

        // 5. Mentor's cottage beside the sheds.
        buildMentorCottage(level, center.offset(MENTOR_COTTAGE_ORIGIN), clip, flags);

        // 6. Five plain two-room houses.
        for (HouseLot lot : HOUSE_LOTS) {
            buildPlainHouse(level, center.offset(lot.ox(), 0, lot.oz()), lot.doorSide(), clip, flags);
        }

        // 6b. Frontier Tavern (bar, tables, hearth, two rooms upstairs) and civilian workplaces (§22i).
        buildTavern(level, center.offset(TAVERN_ORIGIN), clip, flags);
        buildCarterYard(level, center.offset(CARTER_YARD_OFFSET), clip, flags);
        buildForgeCorner(level, center.offset(FORGE_CORNER_OFFSET), clip, flags);
        buildMarketStall(level, center.offset(MARKET_STALL_OFFSET), clip, flags);

        // 7. Light perimeter fence posts with 4 road openings.
        buildPerimeterFences(level, center, clip, flags);

        // 8. Central Awakening Stone formation (smallest size) on the stone plaza.
        if (placeCrystalFormation && (clip == null || clip.isInside(center.getX(), center.getY() + 1, center.getZ()))) {
            CrystalFormation.place(level, center.above(), CrystalFormation.Size.SMALL, random);
        }
    }

    /**
     * Builds a complete Frontier Town live on a {@link ServerLevel}, places the Association Frontier
     * Office via {@link AssociationBuilder}, registers all waypoint stones and townsfolk, and stores
     * the town in {@link TownSavedData}.
     */
    public static TownSavedData.TownRecord buildLive(ServerLevel level, BlockPos center, String townName,
                                                     boolean isSpawnTown, long seed) {
        RandomSource random = RandomSource.create(seed);
        placeStructureBlocks(level, center, null, random, true);
        return finalizeLiveEntitiesAndAssociation(level, center, townName, isSpawnTown, seed, false);
    }

    /**
     * Completes a town whose blocks were already placed (either by {@link #buildLive} or worldgen
     * {@link FrontierTownPiece}): places the Association Frontier Office by calling
     * {@link AssociationBuilder#build}, places the central Awakening Stone if needed, registers
     * shed/house waypoint stones, spawns ambient townsfolk (and Mentor via hook), and records the
     * town in {@link TownSavedData}.
     */
    public static TownSavedData.TownRecord finalizeLiveEntitiesAndAssociation(
            ServerLevel level, BlockPos center, String townName, boolean isSpawnTown, long seed, boolean ensureCrystal) {
        RandomSource random = RandomSource.create(seed ^ 0x5A3CL);

        if (ensureCrystal) {
            BlockPos stoneCheck = center.above(2);
            if (!level.getBlockState(stoneCheck).is(ModBlocks.AWAKENING_CRYSTAL.get())
                    && !level.getBlockState(stoneCheck).is(ModBlocks.AWAKENING_CRYSTAL_DEEP.get())) {
                CrystalFormation.place(level, center.above(), CrystalFormation.Size.SMALL, random);
            }
        }

        // Reuse the existing AssociationBuilder (never duplicate its layout!).
        BlockPos assocAnchor = center.offset(ASSOCIATION_OFFSET);
        AssociationBuilder.BuildResult assocResult =
                AssociationBuilder.build(level, assocAnchor, ASSOCIATION_FACING, AssociationTier.FRONTIER_OFFICE);

        // Register every shed and house waypoint stone in WaypointSavedData.
        WaypointSavedData wpData = WaypointSavedData.get(level);
        for (WaypointSpot spot : townWaypointSpots(center, townName)) {
            if (level.getBlockState(spot.pos()).is(ModBlocks.WAYPOINT_STONE.get()) && wpData.get(spot.pos()) == null) {
                wpData.add(spot.pos(), spot.label(), TOWN_WAYPOINT_OWNER);
            }
        }

        TownSavedData data = TownSavedData.get(level);
        String id = data.makeUniqueId(townName);
        BlockPos tavernRoom = tavernCommonRoomPos(center);
        BlockPos tavernRoom2Bed = tavernUpstairsBedPos(center, 1);

        // Wire schedules & leisure/home places for Association staff and spawn the Night Clerk (§22i).
        wireAssociationStaffSchedules(level, data, id, assocAnchor, assocResult, tavernRoom, tavernRoom2Bed);

        // Spawn 5 townsfolk (one per civilian job), each with a house bed as home, workplace, and tavern leisure.
        List<BlockPos> houseBeds = houseBedSpots(center);
        for (int i = 0; i < TownJob.GENERAL_JOBS.length; i++) {
            TownJob job = TownJob.GENERAL_JOBS[i];
            TownsfolkEntity npc = ModEntities.TOWNSFOLK.get().create(level);
            if (npc == null) continue;
            BlockPos work = workplacePos(center, job);
            BlockPos bed = houseBeds.get(i % houseBeds.size());
            npc.moveTo(work.getX() + 0.5, work.getY(), work.getZ() + 0.5, (float) (random.nextDouble() * 360.0), 0.0F);
            npc.setVariant(i);
            com.projectzero.npc.schedule.NpcPlaces places = new com.projectzero.npc.schedule.NpcPlaces(
                    id, bed, work, tavernRoom, tavernRoom, null, job == TownJob.SHOPKEEP ? -90.0F : 0.0F);
            npc.assignJobAndPlaces(job, places);
            data.saveNpcPlaces(npc.getUUID(), places);
            level.addFreshEntity(npc);
        }

        // Spawn the Tavernkeep behind the tavern bar counter (sleeps in upstairs room 1).
        TownsfolkEntity keep = ModEntities.TOWNSFOLK.get().create(level);
        if (keep != null) {
            BlockPos barPos = tavernBarPos(center);
            BlockPos keepBed = tavernUpstairsBedPos(center, 0);
            keep.moveTo(barPos.getX() + 0.5, barPos.getY(), barPos.getZ() + 0.5, 0.0F, 0.0F);
            keep.setVariant(2);
            com.projectzero.npc.schedule.NpcPlaces keepPlaces = new com.projectzero.npc.schedule.NpcPlaces(
                    id, keepBed, barPos, tavernRoom, tavernRoom, null, 0.0F);
            keep.assignJobAndPlaces(TownJob.TAVERNKEEP, keepPlaces);
            data.saveNpcPlaces(keep.getUUID(), keepPlaces);
            level.addFreshEntity(keep);
        }

        TownSavedData.TownRecord record = new TownSavedData.TownRecord(
                id,
                townName,
                center.immutable(),
                TownRules.TOWN_RADIUS,
                shedSpawnSpots(center),
                mentorPorchPos(center),
                assocAnchor.immutable(),
                isSpawnTown
        );
        data.registerTown(record);
        TownService.onTownFinalized(level, record);
        return record;
    }

    private static void wireAssociationStaffSchedules(ServerLevel level, TownSavedData data, String townId,
                                                      BlockPos assocAnchor, AssociationBuilder.BuildResult built,
                                                      BlockPos tavernRoom, BlockPos staffSleepSpot) {
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(assocAnchor).inflate(26.0);
        for (com.projectzero.association.npc.AssociationStaffEntity staff :
                level.getEntitiesOfClass(com.projectzero.association.npc.AssociationStaffEntity.class, box)) {
            BlockPos desk = staff.homePos() != null ? staff.homePos() : staff.blockPosition();
            com.projectzero.npc.schedule.NpcPlaces places = new com.projectzero.npc.schedule.NpcPlaces(
                    townId, staffSleepSpot, desk, tavernRoom, tavernRoom, null, staff.getYRot());
            staff.assignSchedulePlaces(places);
            data.saveNpcPlaces(staff.getUUID(), places);
        }
        // Spawn a Night Clerk covering the reception desk outside business hours (registration + bounty hand-in only).
        for (AssociationBuilder.StaffPost post : built.staffPosts()) {
            if (!"receptionist".equals(post.roleKey())) continue;
            var clerk = ModEntities.ASSOCIATION_RECEPTIONIST.get().create(level);
            if (clerk == null) break;
            float yaw = post.facing().toYRot();
            clerk.setNightClerk(true);
            clerk.setHomePost(post.pos(), yaw);
            clerk.setVariant(1);
            com.projectzero.npc.schedule.NpcPlaces nightPlaces = new com.projectzero.npc.schedule.NpcPlaces(
                    townId, staffSleepSpot, post.pos(), tavernRoom, tavernRoom, null, yaw);
            clerk.assignSchedulePlaces(nightPlaces);
            clerk.moveTo(staffSleepSpot.getX() + 0.5, staffSleepSpot.getY(), staffSleepSpot.getZ() + 0.5, yaw, 0.0F);
            clerk.finalizeSpawn(level, level.getCurrentDifficultyAt(post.pos()),
                    net.minecraft.world.entity.MobSpawnType.STRUCTURE, null);
            data.saveNpcPlaces(clerk.getUUID(), nightPlaces);
            level.addFreshEntity(clerk);
            break;
        }
    }

    // ------------------------------------------------------------------ building blocks

    private static void gradePad(LevelAccessor level, BlockPos center, int r, @Nullable BoundingBox clip, int flags) {
        int cx = center.getX(), cy = center.getY(), cz = center.getZ();
        int minX = clip == null ? cx - r - 2 : Math.max(cx - r - 2, clip.minX());
        int maxX = clip == null ? cx + r + 2 : Math.min(cx + r + 2, clip.maxX());
        int minZ = clip == null ? cz - r - 2 : Math.max(cz - r - 2, clip.minZ());
        int maxZ = clip == null ? cz + r + 2 : Math.min(cz + r + 2, clip.maxZ());
        for (int x = minX; x <= maxX; x++) {
            int dx = x - cx;
            for (int z = minZ; z <= maxZ; z++) {
                int dz = z - cz;
                double dist = Math.hypot(dx, dz);
                if (dist > r + 1.5) continue;
                // Fill under surface so buildings never float over hollows.
                set(level, clip, x, cy, z, FrontierTownPalette.SURFACE_GRASS, flags);
                for (int dy = -1; dy >= -10; dy--) {
                    BlockPos p = new BlockPos(x, cy + dy, z);
                    BlockState cur = level.getBlockState(p);
                    if (!cur.canBeReplaced() && cur.getFluidState().isEmpty() && cur.isSolid()) break;
                    set(level, clip, x, cy + dy, z, dy >= -3 ? FrontierTownPalette.GROUND_FILL : Blocks.STONE.defaultBlockState(), flags);
                }
                // Clear space above ground inside the town footprint.
                int clearH = dist <= r - 2 ? 14 : 7;
                for (int dy = 1; dy <= clearH; dy++) {
                    BlockPos p = new BlockPos(x, cy + dy, z);
                    if (!level.getBlockState(p).isAir()) {
                        set(level, clip, x, cy + dy, z, Blocks.AIR.defaultBlockState(), flags);
                    }
                }
            }
        }
    }

    /** TODO(claude-art): restyle frontier stone plaza, borders, and lantern accents. */
    private static void buildPlaza(LevelAccessor level, BlockPos center, @Nullable BoundingBox clip, RandomSource r, int flags) {
        int pr = TownRules.PLAZA_RADIUS;
        for (int dx = -pr; dx <= pr; dx++) {
            for (int dz = -pr; dz <= pr; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > pr + 0.3) continue;
                BlockState st = d > pr - 1.1 ? FrontierTownPalette.PLAZA_TRIM : FrontierTownPalette.plazaStone(r);
                set(level, clip, center.getX() + dx, center.getY(), center.getZ() + dz, st, flags);
            }
        }
        // Four corner lamp posts framing the plaza.
        int[][] lamps = {{-8, -8}, {8, -8}, {-8, 8}, {8, 8}};
        for (int[] lp : lamps) {
            int lx = center.getX() + lp[0], lz = center.getZ() + lp[1];
            set(level, clip, lx, center.getY() + 1, lz, FrontierTownPalette.FENCE, flags);
            set(level, clip, lx, center.getY() + 2, lz, FrontierTownPalette.FENCE, flags);
            set(level, clip, lx, center.getY() + 3, lz, FrontierTownPalette.FENCE, flags);
            set(level, clip, lx, center.getY() + 4, lz, FrontierTownPalette.LANTERN, flags);
        }
    }

    /** TODO(claude-art): restyle the town well roof and stonework. */
    private static void buildWell(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip, int flags) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
        for (int dx = 0; dx <= 2; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                boolean rim = dx == 0 || dx == 2 || dz == 0 || dz == 2;
                set(level, clip, ox + dx, oy, oz + dz, rim ? FrontierTownPalette.WELL_STONE : Blocks.WATER.defaultBlockState(), flags);
                set(level, clip, ox + dx, oy - 1, oz + dz, rim ? FrontierTownPalette.WELL_STONE : Blocks.WATER.defaultBlockState(), flags);
                set(level, clip, ox + dx, oy - 2, oz + dz, FrontierTownPalette.WELL_STONE, flags);
                if (rim) {
                    set(level, clip, ox + dx, oy + 1, oz + dz, FrontierTownPalette.WELL_WALL, flags);
                }
            }
        }
        set(level, clip, ox, oy + 2, oz, FrontierTownPalette.FENCE, flags);
        set(level, clip, ox + 2, oy + 2, oz, FrontierTownPalette.FENCE, flags);
        set(level, clip, ox, oy + 2, oz + 2, FrontierTownPalette.FENCE, flags);
        set(level, clip, ox + 2, oy + 2, oz + 2, FrontierTownPalette.FENCE, flags);
        for (int dx = 0; dx <= 2; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                set(level, clip, ox + dx, oy + 3, oz + dz, FrontierTownPalette.SHED_ROOF_SLAB, flags);
            }
        }
    }

    /** TODO(claude-art): restyle the frontier town notice post. */
    private static void buildNoticePost(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip, int flags) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
        set(level, clip, ox, oy + 1, oz, FrontierTownPalette.SHED_POST, flags);
        set(level, clip, ox, oy + 2, oz, FrontierTownPalette.SHED_POST, flags);
        set(level, clip, ox, oy + 3, oz, FrontierTownPalette.SHED_ROOF_SLAB, flags);
        set(level, clip, ox + 1, oy + 2, oz, FrontierTownPalette.FENCE, flags);
        set(level, clip, ox + 1, oy + 1, oz, FrontierTownPalette.LANTERN, flags);
        set(level, clip, ox, oy + 2, oz - 1, Blocks.OAK_WALL_SIGN.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), flags);
    }

    /** TODO(claude-art): restyle dirt paths and road edging. */
    private static void buildPaths(LevelAccessor level, BlockPos center, @Nullable BoundingBox clip, RandomSource r, int flags) {
        int cx = center.getX(), cy = center.getY(), cz = center.getZ();
        // North path to Association entrance
        paintPathRect(level, clip, cx - 1, cz - 12, cx + 1, cz - 9, cy, r, flags);
        // West road from plaza to sheds, tavern north, & south to mentor cottage
        paintPathRect(level, clip, cx - 19, cz - 1, cx - 9, cz + 1, cy, r, flags);
        paintPathRect(level, clip, cx - 19, cz - 16, cx - 17, cz + 15, cy, r, flags);
        paintPathRect(level, clip, cx - 22, cz - 16, cx - 18, cz - 15, cy, r, flags);
        // East road from plaza to houses & field
        paintPathRect(level, clip, cx + 9, cz - 1, cx + 16, cz + 1, cy, r, flags);
        paintPathRect(level, clip, cx + 14, cz - 20, cx + 16, cz + 15, cy, r, flags);
        // South road from plaza to south houses and mentor cottage
        paintPathRect(level, clip, cx - 1, cz + 9, cx + 1, cz + 16, cy, r, flags);
        paintPathRect(level, clip, cx - 19, cz + 13, cx + 15, cz + 15, cy, r, flags);
    }

    private static void paintPathRect(LevelAccessor level, @Nullable BoundingBox clip,
                                      int x0, int z0, int x1, int z1, int y, RandomSource r, int flags) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                set(level, clip, x, y, z, r.nextInt(4) == 0 ? FrontierTownPalette.PATH_EDGE : FrontierTownPalette.PATH_MAIN, flags);
            }
        }
    }

    /** TODO(claude-art): restyle the small fenced town field. */
    private static void buildWheatField(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip, int flags) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
        int w = 10, d = 8;
        for (int dx = 0; dx <= w; dx++) {
            for (int dz = 0; dz <= d; dz++) {
                boolean border = dx == 0 || dx == w || dz == 0 || dz == d;
                if (border) {
                    if (dx == 0 && dz == d / 2) {
                        set(level, clip, ox + dx, oy + 1, oz + dz,
                                Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST), flags);
                    } else {
                        set(level, clip, ox + dx, oy + 1, oz + dz, FrontierTownPalette.FENCE, flags);
                    }
                } else if (dz == d / 2) {
                    set(level, clip, ox + dx, oy, oz + dz, Blocks.WATER.defaultBlockState(), flags);
                } else {
                    set(level, clip, ox + dx, oy, oz + dz, Blocks.FARMLAND.defaultBlockState(), flags);
                    set(level, clip, ox + dx, oy + 1, oz + dz,
                            Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 5), flags);
                }
            }
        }
    }

    /**
     * Builds one shabby starter shed (6x6, 1 room, straw bed, crate, leaky roof, Waypoint Stone inside).
     * TODO(claude-art): restyle shabby starter sheds with weathered boards, patching, and straw bedding.
     */
    private static void buildShabbyShed(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip,
                                        RandomSource r, int flags) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
        int w = 6, d = 6, h = 4;

        // Floor & walls
        for (int dx = 0; dx < w; dx++) {
            for (int dz = 0; dz < d; dz++) {
                set(level, clip, ox + dx, oy, oz + dz, FrontierTownPalette.SHED_FLOOR, flags);
                boolean edge = dx == 0 || dx == w - 1 || dz == 0 || dz == d - 1;
                boolean corner = (dx == 0 || dx == w - 1) && (dz == 0 || dz == d - 1);
                for (int dy = 1; dy <= h; dy++) {
                    if (!edge) {
                        set(level, clip, ox + dx, oy + dy, oz + dz, Blocks.AIR.defaultBlockState(), flags);
                    } else if (corner) {
                        set(level, clip, ox + dx, oy + dy, oz + dz, FrontierTownPalette.SHED_POST, flags);
                    } else if (dx == w - 1 && dz == 2 && dy <= 2) {
                        // East doorway facing the road
                        set(level, clip, ox + dx, oy + dy, oz + dz, Blocks.OAK_DOOR.defaultBlockState()
                                .setValue(HorizontalDirectionalBlock.FACING, Direction.EAST)
                                .setValue(DoorBlock.HALF, dy == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER), flags);
                    } else if (dz == 0 && dx == 2 && dy == 2) {
                        set(level, clip, ox + dx, oy + dy, oz + dz, FrontierTownPalette.FENCE, flags);
                    } else {
                        set(level, clip, ox + dx, oy + dy, oz + dz, FrontierTownPalette.shedWall(r), flags);
                    }
                }
            }
        }

        // Leaky slanted roof (leaves 2 small sky gaps on purpose for the shabby-shed feel)
        for (int dx = -1; dx <= w; dx++) {
            for (int dz = -1; dz <= d; dz++) {
                int roofY = oy + h + (dx >= w / 2 ? 0 : 1);
                boolean leak = (dx == 2 && dz == 3) || (dx == 3 && dz == 1);
                if (!leak) {
                    set(level, clip, ox + dx, roofY, oz + dz,
                            (dx == -1 || dx == w) ? FrontierTownPalette.SHED_ROOF_SLAB : FrontierTownPalette.SHED_ROOF, flags);
                }
            }
        }

        // Interior: straw bed + hay bale + crate (barrel) + Waypoint Stone + dim torch
        placeBed(level, clip, ox + 1, oy + 1, oz + 1, Direction.WEST, Blocks.YELLOW_BED, flags);
        set(level, clip, ox + 1, oy + 1, oz + 2, FrontierTownPalette.SHED_STRAW, flags);
        set(level, clip, ox + 4, oy + 1, oz + 4, FrontierTownPalette.SHED_CRATE, flags);
        set(level, clip, ox + 1, oy + 1, oz + 4, ModBlocks.WAYPOINT_STONE.get().defaultBlockState(), flags);
        set(level, clip, ox + 3, oy + 3, oz + 1, Blocks.WALL_TORCH.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH), flags);
    }

    /**
     * Builds the Mentor's Cottage (Ysolde Varn, 9x8 with covered front porch facing north toward sheds).
     * TODO(claude-art): restyle Ysolde Varn's cottage with porch bench, chimney, and warm frontier detail.
     */
    private static void buildMentorCottage(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip, int flags) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
        int w = 9, d = 8, h = 4;

        // Covered porch on north front (dz = 0..1)
        for (int dx = 0; dx < w; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                set(level, clip, ox + dx, oy, oz + dz, FrontierTownPalette.COTTAGE_FLOOR, flags);
                for (int dy = 1; dy <= h; dy++) {
                    set(level, clip, ox + dx, oy + dy, oz + dz, Blocks.AIR.defaultBlockState(), flags);
                }
            }
        }
        // Porch posts, railing, seat, and lantern
        for (int dx : new int[]{0, w - 1}) {
            for (int dy = 1; dy <= h; dy++) {
                set(level, clip, ox + dx, oy + dy, oz, FrontierTownPalette.COTTAGE_POST, flags);
            }
        }
        for (int dx = 1; dx < w - 1; dx++) {
            if (dx != 4) {
                set(level, clip, ox + dx, oy + 1, oz, FrontierTownPalette.FENCE, flags);
            }
        }
        set(level, clip, ox + 2, oy + 1, oz + 1, Blocks.SPRUCE_STAIRS.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH), flags);
        set(level, clip, ox + 4, oy + 3, oz, FrontierTownPalette.LANTERN, flags);

        // Main cottage body (dz = 2..7)
        for (int dx = 0; dx < w; dx++) {
            for (int dz = 2; dz < d; dz++) {
                set(level, clip, ox + dx, oy, oz + dz, FrontierTownPalette.COTTAGE_FLOOR, flags);
                boolean edge = dx == 0 || dx == w - 1 || dz == 2 || dz == d - 1;
                boolean corner = (dx == 0 || dx == w - 1) && (dz == 2 || dz == d - 1);
                for (int dy = 1; dy <= h; dy++) {
                    if (!edge) {
                        set(level, clip, ox + dx, oy + dy, oz + dz, Blocks.AIR.defaultBlockState(), flags);
                    } else if (corner) {
                        set(level, clip, ox + dx, oy + dy, oz + dz, FrontierTownPalette.COTTAGE_POST, flags);
                    } else if (dz == 2 && dx == 4 && dy <= 2) {
                        set(level, clip, ox + dx, oy + dy, oz + dz, Blocks.SPRUCE_DOOR.defaultBlockState()
                                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH)
                                .setValue(DoorBlock.HALF, dy == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER), flags);
                    } else if ((dz == 2 && (dx == 2 || dx == 6) && dy == 2)
                            || ((dx == 0 || dx == w - 1) && dz == 4 && dy == 2)) {
                        set(level, clip, ox + dx, oy + dy, oz + dz, FrontierTownPalette.HOUSE_WINDOW, flags);
                    } else {
                        set(level, clip, ox + dx, oy + dy, oz + dz,
                                dy == 1 ? FrontierTownPalette.COTTAGE_FOUNDATION : FrontierTownPalette.COTTAGE_WALL, flags);
                    }
                }
            }
        }

        // Gable roof covering both cottage and porch
        buildGableRoof(level, clip, ox, oy + h + 1, oz, w, d, FrontierTownPalette.COTTAGE_ROOF, FrontierTownPalette.HOUSE_ROOF_FILL, flags);

        // Interior furnishings: bed, table, barrel, lantern, bookshelf
        placeBed(level, clip, ox + 1, oy + 1, oz + 6, Direction.WEST, Blocks.BROWN_BED, flags);
        set(level, clip, ox + 6, oy + 1, oz + 5, com.projectzero.registry.ModFurniture.DINING_TABLE.get().defaultBlockState(), flags);
        set(level, clip, ox + 5, oy + 1, oz + 5, com.projectzero.registry.ModFurniture.WOODEN_CHAIR.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.EAST), flags);
        set(level, clip, ox + 7, oy + 1, oz + 6, Blocks.BOOKSHELF.defaultBlockState(), flags);
        set(level, clip, ox + 7, oy + 1, oz + 3, FrontierTownPalette.SHED_CRATE, flags);
        set(level, clip, ox + 4, oy + 3, oz + 4, FrontierTownPalette.LANTERN, flags);
    }

    /**
     * Builds one plain two-room house (9x7, bed, table, partition, Waypoint Stone inside).
     * TODO(claude-art): restyle frontier houses with varied gables, shutters, and chimneys.
     */
    private static void buildPlainHouse(LevelAccessor level, BlockPos origin, Direction doorSide,
                                        @Nullable BoundingBox clip, int flags) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
        int w = 9, d = 7, h = 4;

        for (int dx = 0; dx < w; dx++) {
            for (int dz = 0; dz < d; dz++) {
                set(level, clip, ox + dx, oy, oz + dz, FrontierTownPalette.HOUSE_FLOOR, flags);
                boolean edge = dx == 0 || dx == w - 1 || dz == 0 || dz == d - 1;
                boolean corner = (dx == 0 || dx == w - 1) && (dz == 0 || dz == d - 1);
                boolean partition = dx == 4 && dz > 0 && dz < d - 1 && dz != 3;
                for (int dy = 1; dy <= h; dy++) {
                    boolean isDoor = (doorSide == Direction.WEST && dx == 0 && dz == 3 && dy <= 2)
                            || (doorSide == Direction.NORTH && dz == 0 && dx == 2 && dy <= 2)
                            || (doorSide == Direction.EAST && dx == w - 1 && dz == 3 && dy <= 2)
                            || (doorSide == Direction.SOUTH && dz == d - 1 && dx == 2 && dy <= 2);
                    if (isDoor) {
                        set(level, clip, ox + dx, oy + dy, oz + dz, Blocks.OAK_DOOR.defaultBlockState()
                                .setValue(HorizontalDirectionalBlock.FACING, doorSide)
                                .setValue(DoorBlock.HALF, dy == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER), flags);
                    } else if (corner) {
                        set(level, clip, ox + dx, oy + dy, oz + dz, FrontierTownPalette.HOUSE_POST, flags);
                    } else if (edge) {
                        boolean win = dy == 2 && ((dz == 0 || dz == d - 1) && (dx == 2 || dx == 6)
                                || (dx == 0 || dx == w - 1) && dz == 3);
                        if (win) {
                            set(level, clip, ox + dx, oy + dy, oz + dz, FrontierTownPalette.HOUSE_WINDOW, flags);
                        } else {
                            set(level, clip, ox + dx, oy + dy, oz + dz,
                                    dy == 1 ? FrontierTownPalette.HOUSE_WALL_LOWER : FrontierTownPalette.HOUSE_WALL, flags);
                        }
                    } else if (partition && dy <= 3) {
                        set(level, clip, ox + dx, oy + dy, oz + dz, FrontierTownPalette.HOUSE_WALL, flags);
                    } else {
                        set(level, clip, ox + dx, oy + dy, oz + dz, Blocks.AIR.defaultBlockState(), flags);
                    }
                }
            }
        }

        buildGableRoof(level, clip, ox, oy + h + 1, oz, w, d, FrontierTownPalette.HOUSE_ROOF, FrontierTownPalette.HOUSE_ROOF_FILL, flags);

        // Room 1 (front): table + chair + lantern
        set(level, clip, ox + 2, oy + 1, oz + 4, com.projectzero.registry.ModFurniture.DINING_TABLE.get().defaultBlockState(), flags);
        set(level, clip, ox + 3, oy + 1, oz + 4, com.projectzero.registry.ModFurniture.WOODEN_CHAIR.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.WEST), flags);
        set(level, clip, ox + 2, oy + 1, oz + 5, Blocks.CRAFTING_TABLE.defaultBlockState(), flags);
        set(level, clip, ox + 2, oy + 3, oz + 3, FrontierTownPalette.LANTERN, flags);

        // Room 2 (back): bed + barrel + Waypoint Stone
        placeBed(level, clip, ox + 6, oy + 1, oz + 1, Direction.EAST, Blocks.WHITE_BED, flags);
        set(level, clip, ox + 5, oy + 1, oz + 5, FrontierTownPalette.SHED_CRATE, flags);
        set(level, clip, ox + 7, oy + 1, oz + 5, ModBlocks.WAYPOINT_STONE.get().defaultBlockState(), flags);
        set(level, clip, ox + 6, oy + 3, oz + 3, FrontierTownPalette.LANTERN, flags);
    }

    /**
     * Frontier Tavern (11x9, 2 floors): ground-floor bar counter, tables, hearth, staircase, and two
     * rooms upstairs with beds (DESIGN-DOCUMENT.md §22i).
     * TODO(claude-art): restyle frontier tavern exterior timber, signboard, hearth chimney, and upstairs rooms.
     */
    private static void buildTavern(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip, int flags) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
        int w = 11, d = 9, h1 = 5, h2 = 9;

        for (int dx = 0; dx < w; dx++) {
            for (int dz = 0; dz < d; dz++) {
                boolean edge = dx == 0 || dx == w - 1 || dz == 0 || dz == d - 1;
                boolean corner = (dx == 0 || dx == w - 1) && (dz == 0 || dz == d - 1);
                set(level, clip, ox + dx, oy, oz + dz, FrontierTownPalette.TAVERN_FLOOR, flags);
                // Second floor deck at oy + 5 (leave stairwell opening at dx=9, dz=2..5)
                boolean stairWell = dx == 9 && dz >= 2 && dz <= 5;
                if (!edge && !stairWell) {
                    set(level, clip, ox + dx, oy + h1, oz + dz, FrontierTownPalette.TAVERN_UPPER_FLOOR, flags);
                }
                for (int dy = 1; dy <= h2; dy++) {
                    if (dy == h1 && !edge) continue;
                    boolean isFrontDoor = dz == d - 1 && dx == 5 && dy <= 2;
                    if (isFrontDoor) {
                        set(level, clip, ox + dx, oy + dy, oz + dz, Blocks.DARK_OAK_DOOR.defaultBlockState()
                                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH)
                                .setValue(DoorBlock.HALF, dy == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER), flags);
                    } else if (corner) {
                        set(level, clip, ox + dx, oy + dy, oz + dz, FrontierTownPalette.TAVERN_POST, flags);
                    } else if (edge) {
                        boolean win = (dy == 2 || dy == 7)
                                && ((dz == 0 || dz == d - 1) && (dx == 2 || dx == 8)
                                || (dx == 0 || dx == w - 1) && dz == 4);
                        if (win) {
                            set(level, clip, ox + dx, oy + dy, oz + dz, FrontierTownPalette.HOUSE_WINDOW, flags);
                        } else {
                            set(level, clip, ox + dx, oy + dy, oz + dz,
                                    dy == 1 ? FrontierTownPalette.TAVERN_WALL_LOWER : FrontierTownPalette.TAVERN_WALL, flags);
                        }
                    } else {
                        set(level, clip, ox + dx, oy + dy, oz + dz, Blocks.AIR.defaultBlockState(), flags);
                    }
                }
            }
        }

        // Gable roof above second floor
        buildGableRoof(level, clip, ox, oy + h2 + 1, oz, w, d,
                FrontierTownPalette.TAVERN_ROOF, FrontierTownPalette.TAVERN_ROOF_FILL, flags);

        // Ground floor: Bar counter (NW corner, dx=1..4, dz=3), kegs behind bar, hearth on north wall
        for (int dx = 1; dx <= 4; dx++) {
            set(level, clip, ox + dx, oy + 1, oz + 3, FrontierTownPalette.TAVERN_BAR, flags);
        }
        set(level, clip, ox + 1, oy + 1, oz + 1, FrontierTownPalette.SHED_CRATE, flags);
        set(level, clip, ox + 2, oy + 1, oz + 1, FrontierTownPalette.SHED_CRATE, flags);

        // Brick hearth on north wall (dx=6..8, dz=1)
        set(level, clip, ox + 6, oy + 1, oz + 1, FrontierTownPalette.TAVERN_HEARTH, flags);
        set(level, clip, ox + 8, oy + 1, oz + 1, FrontierTownPalette.TAVERN_HEARTH, flags);
        set(level, clip, ox + 7, oy + 1, oz + 1, Blocks.CAMPFIRE.defaultBlockState(), flags);
        for (int dy = 2; dy <= h2; dy++) {
            set(level, clip, ox + 7, oy + dy, oz + 1, FrontierTownPalette.TAVERN_HEARTH, flags);
        }

        // Common room tables, a chair each side looking at the table (real furniture, not fence posts and stairs)
        int[][] tables = {{3, 6}, {7, 6}};
        for (int[] t : tables) {
            set(level, clip, ox + t[0], oy + 1, oz + t[1], com.projectzero.registry.ModFurniture.DINING_TABLE.get().defaultBlockState(), flags);
            set(level, clip, ox + t[0] - 1, oy + 1, oz + t[1], com.projectzero.registry.ModFurniture.WOODEN_CHAIR.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.EAST), flags);
            set(level, clip, ox + t[0] + 1, oy + 1, oz + t[1], com.projectzero.registry.ModFurniture.WOODEN_CHAIR.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.WEST), flags);
        }

        // Staircase up along east wall (dx=9, dz=6->2 climbing north)
        for (int step = 0; step < 5; step++) {
            set(level, clip, ox + 9, oy + 1 + step, oz + 6 - step, Blocks.SPRUCE_STAIRS.defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), flags);
        }

        // Upstairs: center partition splitting 2 rooms (dx=5, dz=1..5) with hallway along dz=6..7
        for (int dz = 1; dz <= 5; dz++) {
            for (int dy = 6; dy <= 8; dy++) {
                set(level, clip, ox + 5, oy + dy, oz + dz, FrontierTownPalette.TAVERN_WALL, flags);
            }
        }
        for (int dx = 1; dx <= 8; dx++) {
            if (dx == 3 || dx == 7) continue; // doorways into the 2 upstairs rooms
            for (int dy = 6; dy <= 8; dy++) {
                set(level, clip, ox + dx, oy + dy, oz + 5, FrontierTownPalette.TAVERN_WALL, flags);
            }
        }
        // Two upstairs beds (room 1 = tavernkeep, room 2 = off-duty staff/guests)
        placeBed(level, clip, ox + 2, oy + 6, oz + 2, Direction.NORTH, Blocks.RED_BED, flags);
        placeBed(level, clip, ox + 8, oy + 6, oz + 2, Direction.NORTH, Blocks.BLUE_BED, flags);

        // Hanging lanterns ground + upstairs + front sign lamp
        BlockState hanging = FrontierTownPalette.LANTERN.setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true);
        set(level, clip, ox + 3, oy + 4, oz + 5, hanging, flags);
        set(level, clip, ox + 7, oy + 4, oz + 5, hanging, flags);
        set(level, clip, ox + 3, oy + 8, oz + 3, hanging, flags);
        set(level, clip, ox + 7, oy + 8, oz + 3, hanging, flags);
        set(level, clip, ox + 5, oy + 3, oz + d, FrontierTownPalette.LANTERN, flags);
    }

    /** Small carter yard with stacked crates and hay beside the west road. TODO(claude-art) */
    private static void buildCarterYard(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip, int flags) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
        set(level, clip, ox, oy + 1, oz, FrontierTownPalette.SHED_STRAW, flags);
        set(level, clip, ox + 1, oy + 1, oz, FrontierTownPalette.SHED_STRAW, flags);
        set(level, clip, ox, oy + 1, oz + 1, FrontierTownPalette.SHED_CRATE, flags);
        set(level, clip, ox + 2, oy + 1, oz, FrontierTownPalette.FENCE, flags);
        set(level, clip, ox + 2, oy + 2, oz, FrontierTownPalette.LANTERN, flags);
    }

    /** Placeholder forge corner for the smith's helper (anvil, blast furnace, water cauldron, roof). TODO(claude-art) */
    private static void buildForgeCorner(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip, int flags) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
        for (int dx = 0; dx <= 3; dx++) {
            for (int dz = 0; dz <= 3; dz++) {
                set(level, clip, ox + dx, oy, oz + dz, FrontierTownPalette.FORGE_STONE, flags);
                set(level, clip, ox + dx, oy + 4, oz + dz, FrontierTownPalette.SHED_ROOF_SLAB, flags);
            }
        }
        int[][] posts = {{0, 0}, {3, 0}, {0, 3}, {3, 3}};
        for (int[] p : posts) {
            for (int dy = 1; dy <= 3; dy++) {
                set(level, clip, ox + p[0], oy + dy, oz + p[1], FrontierTownPalette.SHED_POST, flags);
            }
        }
        set(level, clip, ox + 2, oy + 1, oz, Blocks.BLAST_FURNACE.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH), flags);
        set(level, clip, ox + 1, oy + 1, oz + 2, Blocks.ANVIL.defaultBlockState(), flags);
        set(level, clip, ox + 2, oy + 1, oz + 2, Blocks.WATER_CAULDRON.defaultBlockState(), flags);
        set(level, clip, ox + 1, oy + 3, oz + 1, FrontierTownPalette.LANTERN.setValue(
                net.minecraft.world.level.block.LanternBlock.HANGING, true), flags);
    }

    /** Small plaza market stall for the town shopkeep. TODO(claude-art) */
    private static void buildMarketStall(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip, int flags) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
        for (int dz = 0; dz <= 2; dz++) {
            set(level, clip, ox + 1, oy + 1, oz + dz, FrontierTownPalette.SHED_CRATE, flags);
            BlockState wool = (dz % 2 == 0) ? FrontierTownPalette.STALL_AWNING_A : FrontierTownPalette.STALL_AWNING_B;
            set(level, clip, ox, oy + 3, oz + dz, wool, flags);
            set(level, clip, ox + 1, oy + 3, oz + dz, wool, flags);
        }
        set(level, clip, ox, oy + 1, oz, FrontierTownPalette.FENCE, flags);
        set(level, clip, ox, oy + 2, oz, FrontierTownPalette.FENCE, flags);
        set(level, clip, ox, oy + 1, oz + 2, FrontierTownPalette.FENCE, flags);
        set(level, clip, ox, oy + 2, oz + 2, FrontierTownPalette.FENCE, flags);
        set(level, clip, ox + 1, oy + 2, oz, FrontierTownPalette.LANTERN, flags);
    }

    private static void buildGableRoof(LevelAccessor level, @Nullable BoundingBox clip,
                                       int ox, int baseY, int oz, int w, int d,
                                       BlockState stairs, BlockState fill, int flags) {
        int half = d / 2;
        for (int step = 0; step <= half; step++) {
            int y = baseY + step;
            for (int dx = -1; dx <= w; dx++) {
                set(level, clip, ox + dx, y, oz + step,
                        stairs.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.BOTTOM), flags);
                set(level, clip, ox + dx, y, oz + (d - 1 - step),
                        stairs.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH).setValue(StairBlock.HALF, Half.BOTTOM), flags);
            }
            if (step < half) {
                for (int dz = step + 1; dz < d - 1 - step; dz++) {
                    set(level, clip, ox, y, oz + dz, fill, flags);
                    set(level, clip, ox + w - 1, y, oz + dz, fill, flags);
                }
            }
        }
        // Ridge slab cap
        for (int dx = -1; dx <= w; dx++) {
            set(level, clip, ox + dx, baseY + half + 1, oz + half,
                    FrontierTownPalette.SHED_ROOF_SLAB.setValue(net.minecraft.world.level.block.SlabBlock.TYPE, SlabType.BOTTOM), flags);
        }
    }

    private static void buildPerimeterFences(LevelAccessor level, BlockPos center, @Nullable BoundingBox clip, int flags) {
        int cx = center.getX(), cy = center.getY(), cz = center.getZ();
        int r = 31;
        for (int d = -r; d <= r; d++) {
            if (Math.abs(d) <= 3) continue; // road entrances N/S/E/W
            set(level, clip, cx + d, cy + 1, cz + r, FrontierTownPalette.FENCE, flags);
            set(level, clip, cx + r, cy + 1, cz + d, FrontierTownPalette.FENCE, flags);
            set(level, clip, cx - r, cy + 1, cz + d, FrontierTownPalette.FENCE, flags);
            if (Math.abs(d) > 13) {
                set(level, clip, cx + d, cy + 1, cz - r, FrontierTownPalette.FENCE, flags);
            }
        }
    }

    private static void placeBed(LevelAccessor level, @Nullable BoundingBox clip,
                                 int footX, int y, int footZ, Direction headDir, net.minecraft.world.level.block.Block bed, int flags) {
        BlockState base = bed.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, headDir);
        set(level, clip, footX, y, footZ, base.setValue(BedBlock.PART, BedPart.FOOT), flags);
        set(level, clip, footX + headDir.getStepX(), y, footZ + headDir.getStepZ(),
                base.setValue(BedBlock.PART, BedPart.HEAD), flags);
    }

    private static void set(LevelAccessor level, @Nullable BoundingBox clip, int x, int y, int z, BlockState state, int flags) {
        if (clip != null && !clip.isInside(x, y, z)) return;
        level.setBlock(new BlockPos(x, y, z), state, flags);
    }
}
