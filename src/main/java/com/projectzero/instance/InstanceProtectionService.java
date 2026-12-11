package com.projectzero.instance;

import com.projectzero.ProjectZero;
import com.projectzero.domain.LibraryArena;
import com.projectzero.domain.LibraryDomain;
import com.projectzero.domain.VoidSeaArena;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRules;
import com.projectzero.gates.GateService;
import com.projectzero.gates.hidden.HiddenDungeonSavedData;
import com.projectzero.gates.proving.ProvingArenaBuilder;
import com.projectzero.gates.red.RedGateRules;
import com.projectzero.gates.red.RedGateSavedData;
import com.projectzero.gates.red.RedGateService;
import com.projectzero.gates.red.RedWorldDefinition;
import com.projectzero.gates.red.RedWorldRegistry;
import com.projectzero.registry.ModBlocks;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central server-side authority for instanced-dimension protection (DESIGN-DOCUMENT.md §14):
 * <ol>
 *     <li>Unbreakable outer skin recognition ({@link BoundStoneBlock}, {@code rift_seal}, bedrock, barrier, void sea).</li>
 *     <li>Break guard &amp; player-placed tracking ({@code #projectzero:instance_breakable} + player blocks only).</li>
 *     <li>Ender pearl / chorus fruit / elytra / flying-mount / red-world build-height containment.</li>
 *     <li>Void &amp; out-of-bounds safety net returning non-creative players to safe interior ground.</li>
 * </ol>
 *
 * <p>Deliberately scopes to {@code projectzero:dungeon}, {@code projectzero:red_gate}, and
 * {@code projectzero:library} (leaves {@code magic/}'s {@code blade_domain} untouched).
 */
public final class InstanceProtectionService {
    private InstanceProtectionService() {}

    public static final TagKey<Block> INSTANCE_BREAKABLE =
            TagKey.create(Registries.BLOCK, ProjectZero.id("instance_breakable"));

    /** Players who already saw the one-time "walls do not yield" notice during this instance visit. */
    private static final Set<UUID> WARNED_THIS_VISIT = ConcurrentHashMap.newKeySet();

    /** Last confirmed safe solid floor standing position per player inside an instance dimension. */
    private static final Map<UUID, SafeSpot> LAST_SAFE_FLOOR = new ConcurrentHashMap<>();

    private record SafeSpot(ResourceKey<Level> dim, BlockPos pos) {}

    public static void clearRuntimeState() {
        WARNED_THIS_VISIT.clear();
        LAST_SAFE_FLOOR.clear();
    }

    public static void onPlayerLeaveVisit(UUID playerId) {
        WARNED_THIS_VISIT.remove(playerId);
        LAST_SAFE_FLOOR.remove(playerId);
    }

    /** True for Project Zero's instanced void dimensions protected by this service. */
    public static boolean isInstanceDimension(ResourceKey<Level> dim) {
        return dim.equals(GateService.DUNGEON)
                || dim.equals(RedGateService.RED_GATE)
                || dim.equals(LibraryDomain.LIBRARY);
    }

    /** True if a block is part of an unbreakable instance skin or barrier. */
    public static boolean isUnbreakableSkin(BlockState state) {
        Block b = state.getBlock();
        return b instanceof BoundStoneBlock
                || state.is(ModBlocks.RIFT_SEAL.get())
                || state.is(Blocks.BEDROCK)
                || state.is(Blocks.BARRIER)
                || state.is(ModBlocks.VOID_SEA.get());
    }

    /** True if a block may be broken by survival/adventure players inside an instance dimension. */
    public static boolean canPlayerBreak(ServerLevel level, @Nullable ServerPlayer player, BlockPos pos) {
        if (!isInstanceDimension(level.dimension())) return true;
        if (player != null && (player.isCreative() || player.hasPermissions(2))) return true;

        BlockState state = level.getBlockState(pos);
        if (isUnbreakableSkin(state)) return false;
        if (state.is(INSTANCE_BREAKABLE)) return true;
        return InstanceSavedData.get(level).isPlayerPlaced(pos);
    }

    /** True if explosions may destroy this block inside an instance dimension. */
    public static boolean canExplosionDestroy(ServerLevel level, BlockPos pos) {
        if (!isInstanceDimension(level.dimension())) return true;
        BlockState state = level.getBlockState(pos);
        if (isUnbreakableSkin(state)) return false;
        if (state.is(INSTANCE_BREAKABLE)) return true;
        return InstanceSavedData.get(level).isPlayerPlaced(pos);
    }

    /** Shows the one-time System line when a survival player tries to mine instance walls/floors. */
    public static void notifyBreakBlocked(ServerPlayer player) {
        if (WARNED_THIS_VISIT.add(player.getUUID())) {
            SystemNotices.system(player, NoticeType.WARNING,
                    Component.translatable("message.projectzero.instance.walls_do_not_yield")
                            .withStyle(ChatFormatting.GRAY));
        }
    }

    /** Registers bounds for a standard or sea gate dungeon slot (and expands if a hidden section exists). */
    public static void registerDungeonBounds(ServerLevel dungeonLevel, int slot, BoundingBox box, BlockPos safeSpawn) {
        InstanceSavedData.get(dungeonLevel).putBounds(new InstanceSavedData.InstanceBounds(
                "dungeon_" + slot,
                box.minX(), box.minY(), box.minZ(),
                box.maxX(), box.maxY(), box.maxZ(),
                safeSpawn.immutable(),
                false, 0, 0, 0, Integer.MAX_VALUE));
    }

    /** Expands an existing dungeon slot's bounds to enclose its physical Hidden Section. */
    public static void expandDungeonBounds(ServerLevel dungeonLevel, int slot, BoundingBox extraBox) {
        InstanceSavedData.get(dungeonLevel).expandBounds(
                "dungeon_" + slot,
                extraBox.minX(), extraBox.minY(), extraBox.minZ(),
                extraBox.maxX(), extraBox.maxY(), extraBox.maxZ());
    }

    /** Registers bounds for a Red Gate world slot (circular perimeter + floor + sky ceiling + build cap). */
    public static void registerRedWorldBounds(ServerLevel redLevel, int slot, BlockPos origin,
                                              int radius, BlockPos safeSpawn) {
        int minY = origin.getY() - InstanceRules.RED_WORLD_FLOOR_DEPTH;
        int maxY = origin.getY() + InstanceRules.RED_WORLD_CEILING_OFFSET;
        int buildCap = origin.getY() + InstanceRules.RED_WORLD_BUILD_HEIGHT_CAP_OFFSET;
        InstanceSavedData.get(redLevel).putBounds(new InstanceSavedData.InstanceBounds(
                "red_gate_" + slot,
                origin.getX() - radius, minY, origin.getZ() - radius,
                origin.getX() + radius, maxY, origin.getZ() + radius,
                safeSpawn.immutable(),
                true, origin.getX(), origin.getZ(), radius - 1, buildCap));
    }

    /** Registers bounds for a Library or Void Sea slot in {@code projectzero:library}. */
    public static void registerLibrarySlotBounds(ServerLevel libraryLevel, int slot, boolean voidSea) {
        if (voidSea) {
            BlockPos c = VoidSeaArena.center(slot);
            int r = VoidSeaArena.RADIUS;
            InstanceSavedData.get(libraryLevel).putBounds(new InstanceSavedData.InstanceBounds(
                    "void_sea_" + slot,
                    c.getX() - r, VoidSeaArena.SEA_Y, c.getZ() - r,
                    c.getX() + r, VoidSeaArena.SEA_Y + 32, c.getZ() + r,
                    c.immutable(),
                    true, c.getX(), c.getZ(), r - 1, VoidSeaArena.SEA_Y + 28));
        } else {
            BlockPos c = LibraryArena.center(slot);
            int r = LibraryArena.RADIUS + 3;
            InstanceSavedData.get(libraryLevel).putBounds(new InstanceSavedData.InstanceBounds(
                    "library_" + slot,
                    c.getX() - r, LibraryArena.ABYSS_Y - 1, c.getZ() - r,
                    c.getX() + r, LibraryArena.WALL_TOP + LibraryArena.DOME_HEIGHT + 2, c.getZ() + r,
                    c.immutable(),
                    true, c.getX(), c.getZ(), r - 1, LibraryArena.WALL_TOP + LibraryArena.DOME_HEIGHT));
        }
    }

    /**
     * Resolves the authoritative {@link InstanceSavedData.InstanceBounds} for a position/player inside
     * any instanced dimension, computing deterministic fallback bounds for pre-existing saves.
     */
    public static @Nullable InstanceSavedData.InstanceBounds resolveBounds(
            ServerLevel level, double x, double y, double z, @Nullable ServerPlayer player) {
        ResourceKey<Level> dim = level.dimension();
        if (!isInstanceDimension(dim)) return null;

        InstanceSavedData saved = InstanceSavedData.get(level);
        InstanceSavedData.InstanceBounds found = saved.findContaining(x, y, z, 16.0);
        if (found != null) return found;

        // Deterministic fallbacks (covers pre-existing worlds and players who already fell out of bounds).
        if (dim.equals(GateService.DUNGEON)) {
            int slot = -1;
            if (player != null && player.getPersistentData().contains(GateService.ACTIVE_SLOT_KEY)) {
                slot = player.getPersistentData().getInt(GateService.ACTIVE_SLOT_KEY);
            }
            if (slot < 0) {
                slot = (int) Math.round(x / (double) GateRules.DUNGEON_SLOT_STRIDE);
            }
            InstanceSavedData.InstanceBounds byId = saved.getBounds("dungeon_" + slot);
            if (byId != null) return byId;

            DungeonSavedData data = DungeonSavedData.get(level);
            DungeonSavedData.DungeonRecord rec = data.record(slot);
            if (rec == null) {
                return saved.findNearest(x, z, GateRules.DUNGEON_SLOT_STRIDE * 0.45);
            }
            if (rec.proving) {
                BlockPos o = GateDungeonArena.origin(slot);
                Vec3 sp = ProvingArenaBuilder.entranceSpawn(slot);
                InstanceSavedData.InstanceBounds b = new InstanceSavedData.InstanceBounds(
                        "dungeon_" + slot,
                        o.getX() - 16, o.getY() - 1, o.getZ(),
                        o.getX() + 16, o.getY() + 16, o.getZ() + 106,
                        BlockPos.containing(sp),
                        false, 0, 0, 0, Integer.MAX_VALUE);
                saved.putBounds(b);
                return b;
            }
            BoundingBox box = GateDungeonArena.dungeonShellBox(slot, rec.size, rec.sea);
            HiddenDungeonSavedData.HiddenSection sec = HiddenDungeonSavedData.get(level).get(slot);
            if (sec != null) {
                int hMinX = Math.min(box.minX(), sec.trialMin.getX() - 4);
                int hMinY = Math.min(box.minY(), sec.trialMin.getY() - 3);
                int hMinZ = Math.min(box.minZ(), sec.doorCenter.getZ() - 6);
                int hMaxX = Math.max(box.maxX(), sec.trialMax.getX() + 10);
                int hMaxY = Math.max(box.maxY(), sec.doorCenter.getY() + 14);
                int hMaxZ = Math.max(box.maxZ(), sec.trialMax.getZ() + 3);
                box = new BoundingBox(hMinX, hMinY, hMinZ, hMaxX, hMaxY, hMaxZ);
            }
            Vec3 sp = GateDungeonArena.entranceSpawn(slot);
            InstanceSavedData.InstanceBounds b = new InstanceSavedData.InstanceBounds(
                    "dungeon_" + slot,
                    box.minX(), box.minY(), box.minZ(),
                    box.maxX(), box.maxY(), box.maxZ(),
                    BlockPos.containing(sp),
                    false, 0, 0, 0, Integer.MAX_VALUE);
            saved.putBounds(b);
            return b;
        }

        if (dim.equals(RedGateService.RED_GATE)) {
            RedGateSavedData data = RedGateSavedData.get(level);
            RedGateSavedData.RedGateRecord rec = data.findContaining(BlockPos.containing(x, y, z));
            if (rec == null && player != null && player.getPersistentData().contains(RedGateService.ACTIVE_RED_SLOT_KEY)) {
                rec = data.record(player.getPersistentData().getInt(RedGateService.ACTIVE_RED_SLOT_KEY));
            }
            if (rec == null) return saved.findNearest(x, z, RedGateRules.REGION_STRIDE * 0.45);
            InstanceSavedData.InstanceBounds byId = saved.getBounds("red_gate_" + rec.slot);
            if (byId != null) return byId;

            RedWorldDefinition def = RedWorldRegistry.byId(rec.worldId);
            int radius = rec.v2Chunked
                    ? rec.worldRadius
                    : (def != null ? Math.max(150, Math.min(600, def.radius())) : RedGateRules.DEFAULT_WORLD_RADIUS);
            BlockPos origin = rec.regionOrigin();
            registerRedWorldBounds(level, rec.slot, origin, radius, rec.arrivalPos);
            return saved.getBounds("red_gate_" + rec.slot);
        }

        if (dim.equals(LibraryDomain.LIBRARY)) {
            boolean voidSea = z < 0;
            int slot = (int) Math.round(x / (double) (voidSea ? VoidSeaArena.SLOT_SPACING : LibraryArena.SLOT_SPACING));
            String id = (voidSea ? "void_sea_" : "library_") + slot;
            InstanceSavedData.InstanceBounds byId = saved.getBounds(id);
            if (byId != null) return byId;
            registerLibrarySlotBounds(level, slot, voidSea);
            return saved.getBounds(id);
        }

        return null;
    }

    /**
     * Checks whether an Ender Pearl or Chorus Fruit teleport to {@code (tx, ty, tz)} must be blocked
     * because it exits instance bounds, lands in solid/skin rock, or passes through an unbreakable
     * wall or room seal.
     */
    public static boolean shouldBlockTeleport(ServerLevel level, Entity entity, double tx, double ty, double tz) {
        if (!isInstanceDimension(level.dimension())) return false;
        if (entity instanceof ServerPlayer sp && (sp.isCreative() || sp.isSpectator())) return false;

        ServerPlayer player = entity instanceof ServerPlayer sp ? sp : null;
        InstanceSavedData.InstanceBounds bounds = resolveBounds(level, entity.getX(), entity.getY(), entity.getZ(), player);
        if (bounds == null) return false;

        // 1. Target must lie comfortably inside the instance bounds.
        if (!bounds.contains(tx, ty, tz, -0.5) || ty < bounds.minY() || ty > bounds.maxY() - 1.0) {
            return true;
        }

        // 2. Target feet/head must not be inside an unbreakable skin or solid wall.
        BlockPos destPos = BlockPos.containing(tx, ty, tz);
        BlockState destFeet = level.getBlockState(destPos);
        BlockState destHead = level.getBlockState(destPos.above());
        if (isUnbreakableSkin(destFeet) || isUnbreakableSkin(destHead)
                || (destFeet.isSolidRender(level, destPos) && destHead.isSolidRender(level, destPos.above()))) {
            return true;
        }

        // 3. Reject teleports whose straight path crosses an unbreakable skin or active room seal
        //    (blocks pearling through thin walls, boss tunnel seals, Great Stone Door, or trial seals).
        Vec3 from = entity.getEyePosition();
        Vec3 to = new Vec3(tx, ty + 0.5, tz);
        Vec3 delta = to.subtract(from);
        double dist = delta.length();
        int steps = Math.max(1, (int) Math.ceil(dist / 0.4));
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int i = 1; i <= steps; i++) {
            double f = i / (double) steps;
            cursor.set(from.x + delta.x * f, from.y + delta.y * f, from.z + delta.z * f);
            if (isUnbreakableSkin(level.getBlockState(cursor))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Per-player tick inside an instance dimension: tracks last safe floor, clamps elytra/flying mounts
     * inside bounds, and runs the void &amp; out-of-bounds safety net.
     */
    public static void tickPlayer(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        if (!isInstanceDimension(level.dimension())) return;
        if (player.isCreative() || player.isSpectator()) return;

        InstanceSavedData.InstanceBounds bounds = resolveBounds(level, player.getX(), player.getY(), player.getZ(), player);
        if (bounds == null) return;

        // Track last confirmed safe standing floor inside bounds.
        if (player.onGround() && !player.isInWall()
                && bounds.contains(player.getX(), player.getY(), player.getZ(), -1.0)) {
            BlockPos foot = player.blockPosition();
            if (!level.getBlockState(foot.below()).isAir()
                    && !level.getBlockState(foot).isSolidRender(level, foot)
                    && !level.getBlockState(foot.above()).isSolidRender(level, foot.above())) {
                LAST_SAFE_FLOOR.put(player.getUUID(), new SafeSpot(level.dimension(), foot.immutable()));
            }
        }

        // Stop elytra and flying mounts from flying outside bounds (run every tick while flying/riding).
        boolean flying = player.isFallFlying() || (player.isPassenger() && player.getVehicle() != null && !player.getVehicle().onGround());
        if (flying && !bounds.contains(player.getX(), player.getY(), player.getZ(), -0.8)) {
            if (player.isFallFlying()) {
                player.stopFallFlying();
            }
            clampInsideBounds(player, bounds);
        }

        // Immediate void check every tick when below minY, otherwise check at interval.
        boolean urgentVoid = player.getY() < bounds.minY() - InstanceRules.VOID_FALL_MARGIN;
        if (!urgentVoid && (player.tickCount % InstanceRules.SAFETY_CHECK_INTERVAL_TICKS) != 0) {
            return;
        }

        boolean outOfBounds = !bounds.contains(player.getX(), player.getY(), player.getZ(), InstanceRules.OUT_OF_BOUNDS_MARGIN);
        if (urgentVoid || outOfBounds) {
            rescuePlayer(level, player, bounds);
        }
    }

    private static void clampInsideBounds(ServerPlayer player, InstanceSavedData.InstanceBounds bounds) {
        Entity mover = player.getVehicle() != null ? player.getVehicle() : player;
        double cx = bounds.circular() ? bounds.centerX() + 0.5 : (bounds.minX() + bounds.maxX()) * 0.5;
        double cz = bounds.circular() ? bounds.centerZ() + 0.5 : (bounds.minZ() + bounds.maxZ()) * 0.5;
        double dx = cx - mover.getX();
        double dz = cz - mover.getZ();
        double len = Math.max(1.0E-4, Math.hypot(dx, dz));
        double vx = (dx / len) * 0.5;
        double vz = (dz / len) * 0.5;
        double vy = mover.getY() > bounds.maxY() - 2.0 ? -0.35 : 0.05;
        mover.setDeltaMovement(vx, vy, vz);
        mover.hurtMarked = true;
    }

    private static void rescuePlayer(ServerLevel level, ServerPlayer player, InstanceSavedData.InstanceBounds bounds) {
        BlockPos fromPos = player.blockPosition();
        BlockPos dest = bounds.safeSpawn();

        SafeSpot lastSafe = LAST_SAFE_FLOOR.get(player.getUUID());
        if (lastSafe != null && lastSafe.dim().equals(level.dimension())
                && bounds.containsBlock(lastSafe.pos())
                && !level.getBlockState(lastSafe.pos().below()).isAir()
                && !level.getBlockState(lastSafe.pos()).isSolidRender(level, lastSafe.pos())
                && !level.getBlockState(lastSafe.pos().above()).isSolidRender(level, lastSafe.pos().above())) {
            dest = lastSafe.pos();
        }

        ProjectZero.LOGGER.debug(
                "[Instance] Safety net rescued {} from {} in {} (instance={}, bounds=[{}, {}, {}]..[{}, {}, {}]) -> {}",
                player.getGameProfile().getName(), fromPos.toShortString(), level.dimension().location(),
                bounds.id(), bounds.minX(), bounds.minY(), bounds.minZ(),
                bounds.maxX(), bounds.maxY(), bounds.maxZ(), dest.toShortString());

        if (player.isPassenger()) {
            player.stopRiding();
        }
        player.stopFallFlying();
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        player.teleportTo(level, dest.getX() + 0.5, dest.getY() + 0.1, dest.getZ() + 0.5,
                player.getYRot(), player.getXRot());
        player.resetFallDistance();
        player.hurtMarked = true;

        SystemNotices.system(player, NoticeType.WARNING,
                Component.translatable("message.projectzero.instance.returned_interior")
                        .withStyle(ChatFormatting.AQUA));
    }
}
