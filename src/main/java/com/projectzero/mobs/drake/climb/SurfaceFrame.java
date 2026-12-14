package com.projectzero.mobs.drake.climb;

import com.projectzero.gates.RiftSealBlock;
import com.projectzero.instance.BoundStoneBlock;
import com.projectzero.mobs.drake.WyrmRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Tracks a climbing creature's local "up" vector (the outward normal of the floor, wall, or ceiling
 * it is clinging to) with smooth 6–10 tick interpolation and strict block-climbability checks
 * (DESIGN-DOCUMENT.md §26d, Task 2).
 */
public final class SurfaceFrame {
    private Vec3 targetNormal = new Vec3(0.0, 1.0, 0.0);
    private Vec3 currentNormal = new Vec3(0.0, 1.0, 0.0);
    private Vec3 prevNormal = new Vec3(0.0, 1.0, 0.0);
    private boolean attached = false;
    /** Axis of the last well-defined up-to-normal turn, so a full flip onto a ceiling keeps turning the same way. */
    private Vector3f flipAxis = new Vector3f(1.0F, 0.0F, 0.0F);
    private @Nullable Direction supportDirection = Direction.DOWN;
    private @Nullable BlockPos supportBlock = null;

    public Vec3 targetNormal() { return targetNormal; }
    public Vec3 currentNormal() { return currentNormal; }
    public boolean isAttached() { return attached; }
    /** The axis a full turn onto a ceiling rotates about (see tickSmooth). */
    public Vector3f flipAxis() { return new Vector3f(flipAxis); }
    public @Nullable Direction supportDirection() { return supportDirection; }
    public @Nullable BlockPos supportBlock() { return supportBlock; }

    /** True when attached to a wall or ceiling (anything other than flat ground). */
    public boolean isOnWallOrCeiling() {
        return attached && currentNormal.y < 0.72;
    }

    /**
     * True when holding a wall or ceiling by the target normal (the face just grabbed), not the smoothed one,
     * which takes several ticks to turn over. Ridden climbing and its server sync use this.
     */
    public boolean isGripping() {
        return attached && targetNormal.y < 0.72;
    }

    /** True when hanging upside-down on a ceiling. */
    public boolean isOnCeiling() {
        return attached && currentNormal.y < -0.5;
    }

    /** Attaches to a solid block face whose outward normal is {@code dir.getOpposite()} (support is in direction {@code dir}). */
    public void attach(BlockPos supportBlock, Direction towardSupport) {
        this.attached = true;
        this.supportBlock = supportBlock.immutable();
        this.supportDirection = towardSupport;
        Direction outward = towardSupport.getOpposite();
        this.targetNormal = new Vec3(outward.getStepX(), outward.getStepY(), outward.getStepZ());
    }

    /**
     * Holds a free surface normal, averaged over the rough stone around the body (ridden crawl), rather than
     * one block face. The support direction is the face nearest to it, for code that wants a Direction.
     */
    public void attachNormal(Vec3 normal) {
        Vec3 n = normal.normalize();
        this.attached = true;
        this.targetNormal = n;
        this.supportDirection = Direction.getNearest(-n.x, -n.y, -n.z);
        this.supportBlock = null;
    }

    /** Detaches back to normal gravity (normal smoothly rotates back to world +Y). */
    public void detach() {
        this.attached = false;
        this.supportBlock = null;
        this.supportDirection = Direction.DOWN;
        this.targetNormal = new Vec3(0.0, 1.0, 0.0);
    }

    /** Applies server-synced normal on the client without snapping. */
    public void syncFromServer(float nx, float ny, float nz, boolean attached) {
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1.0E-4) {
            this.targetNormal = new Vec3(nx / len, ny / len, nz / len);
        } else {
            this.targetNormal = new Vec3(0.0, 1.0, 0.0);
        }
        this.attached = attached;
    }

    /** Smoothly rotates {@link #currentNormal} toward {@link #targetNormal} over ~6–10 ticks (no snap). */
    public void tickSmooth() {
        this.prevNormal = this.currentNormal;
        double dot = Mth.clamp(currentNormal.dot(targetNormal), -1.0, 1.0);
        if (dot > 0.9995) {
            currentNormal = targetNormal;
            return;
        }
        Vec3 blended;
        if (dot < -0.98) {
            // 180-degree flip (floor <-> ceiling): nudge sideways so the vector never collapses through zero.
            blended = currentNormal.add(new Vec3(0.25, 0.0, 0.0)).lerp(targetNormal, WyrmRules.SURFACE_NORMAL_LERP);
        } else {
            blended = currentNormal.lerp(targetNormal, WyrmRules.SURFACE_NORMAL_LERP);
        }
        double len = blended.length();
        currentNormal = len > 1.0E-4 ? blended.scale(1.0 / len) : targetNormal;
        // Y x n: the axis rotationTo(up, n) turns about. Kept while defined (wall -> ceiling keeps its heading).
        Vector3f ax = new Vector3f((float) currentNormal.z, 0.0F, (float) -currentNormal.x);
        if (ax.lengthSquared() > 0.0025F) flipAxis = ax.normalize();
    }

    public Vec3 interpolatedNormal(float partialTick) {
        Vec3 lerp = prevNormal.lerp(currentNormal, Mth.clamp(partialTick, 0.0F, 1.0F));
        double len = lerp.length();
        return len > 1.0E-4 ? lerp.scale(1.0 / len) : currentNormal;
    }

    /**
     * Rotation quaternion that tilts the model's local +Y up axis onto the entity's surface normal
     * so the creature sticks belly-down to walls and upside-down to ceilings.
     */
    public Quaternionf surfaceTiltQuaternion(float partialTick) {
        Vec3 up = interpolatedNormal(partialTick);
        Vector3f from = new Vector3f(0.0F, 1.0F, 0.0F);
        Vector3f to = new Vector3f((float) up.x, (float) up.y, (float) up.z);
        if (to.lengthSquared() < 1.0E-4F) return new Quaternionf();
        to.normalize();
        float dot = from.dot(to);
        if (dot > 0.999F) return new Quaternionf();
        if (dot < -0.999F) {
            return new Quaternionf().fromAxisAngleRad(flipAxis, (float) Math.PI);
        }
        return new Quaternionf().rotationTo(from, to);
    }

    /**
     * Returns true if {@code pos} has a climbable sturdy face toward {@code airSide}.
     * Explicitly rejects glass, leaves, fences, walls, fluids, and Project Zero {@code bound_stone}/{@code rift_seal}
     * instance walls (Task 2 point 5).
     */
    public static boolean isClimbableFace(Level level, BlockPos supportPos, Direction airSide) {
        if (!level.isLoaded(supportPos)) return false;
        BlockState st = level.getBlockState(supportPos);
        if (st.isAir() || !st.getFluidState().isEmpty()) return false;
        if (st.getBlock() instanceof BoundStoneBlock || st.getBlock() instanceof RiftSealBlock) return false;
        if (st.is(BlockTags.LEAVES) || st.is(BlockTags.FENCES) || st.is(BlockTags.FENCE_GATES)
                || st.is(BlockTags.WALLS) || st.is(BlockTags.IMPERMEABLE)) {
            return false;
        }
        if (st.getBlock() instanceof TransparentBlock
                || st.getBlock() instanceof StainedGlassBlock
                || st.getBlock() instanceof StainedGlassPaneBlock
                || st.getBlock() instanceof IronBarsBlock
                || st.is(Blocks.GLASS) || st.is(Blocks.GLASS_PANE) || st.is(Blocks.TINTED_GLASS)) {
            return false;
        }
        return st.isFaceSturdy(level, supportPos, airSide);
    }

    /** Probes adjacent climbable faces around {@code airPos}, preferring {@code preferredDir} if still valid. */
    public static @Nullable Direction findSupportFace(Level level, BlockPos airPos, @Nullable Direction preferredDir) {
        if (preferredDir != null && isClimbableFace(level, airPos.relative(preferredDir), preferredDir.getOpposite())) {
            return preferredDir;
        }
        // Check walls and ceiling first if already climbing, else floor first.
        Direction[] order = preferredDir != null && preferredDir != Direction.DOWN
                ? new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN}
                : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP};
        for (Direction d : order) {
            if (isClimbableFace(level, airPos.relative(d), d.getOpposite())) {
                return d;
            }
        }
        return null;
    }
}
