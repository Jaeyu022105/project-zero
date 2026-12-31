package com.projectzero.mobs.drake;

import com.projectzero.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tracks incubation progress for a placed {@link WyrmEggBlock} and hatches a tamed hatchling
 * after 3 in-game days ({@value WyrmRules#EGG_HATCH_TICKS} ticks) of matching conditions.
 */
public class WyrmEggBlockEntity extends BlockEntity {
    private int hatchTicks = 0;

    public WyrmEggBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WYRM_EGG.get(), pos, state);
    }

    public int hatchTicks() {
        return hatchTicks;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("HatchTicks", hatchTicks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.hatchTicks = Math.max(0, tag.getInt("HatchTicks"));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WyrmEggBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (!(state.getBlock() instanceof WyrmEggBlock eggBlock)) return;
        WyrmKind kind = eggBlock.wyrmKind();

        // Check condition every 20 ticks to stay cheap; add 20 ticks of incubation when valid.
        if (sl.getGameTime() % 20L != 0L) return;
        if (!isIncubationConditionMet(sl, pos, kind)) return;

        be.hatchTicks += 20;
        be.setChanged();

        if (be.hatchTicks % 160 == 0) {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5,
                    2, 0.25, 0.2, 0.25, 0.01);
        }

        if (be.hatchTicks >= WyrmRules.EGG_HATCH_TICKS) {
            hatch(sl, pos, kind);
        }
    }

    private static void hatch(ServerLevel sl, BlockPos pos, WyrmKind kind) {
        sl.removeBlock(pos, false);
        AbstractWyrmEntity baby = kind.entityType().create(sl);
        if (baby == null) return;
        baby.moveTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, sl.random.nextFloat() * 360.0F, 0.0F);
        baby.finalizeSpawn(sl, sl.getCurrentDifficultyAt(pos), MobSpawnType.BREEDING, null);
        baby.setGrowth(AbstractWyrmEntity.Growth.HATCHLING);

        Player nearest = sl.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 32.0,
                e -> e instanceof Player p && p.isAlive() && !p.isSpectator());
        if (nearest != null) {
            baby.tameTo(nearest);
            nearest.displayClientMessage(Component.literal(
                    "A " + kind.displayName() + " hatchling emerges and bonds to you!").withStyle(ChatFormatting.AQUA), true);
        }

        sl.addFreshEntity(baby);
        sl.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.NEUTRAL, 1.0F, 0.9F);
        sl.sendParticles(ParticleTypes.HEART, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                10, 0.35, 0.35, 0.35, 0.04);
    }

    /** Per-kind incubation requirement (DESIGN-DOCUMENT.md §26d Task 3). */
    public static boolean isIncubationConditionMet(ServerLevel level, BlockPos pos, WyrmKind kind) {
        return switch (kind) {
            case CINDERHORN_DRAKE, KILNHEART_DRAKE -> hasNearbyBlock(level, pos, 2, st ->
                    st.is(BlockTags.FIRE) || st.is(BlockTags.CAMPFIRES)
                            || st.getFluidState().is(FluidTags.LAVA) || st.is(Blocks.MAGMA_BLOCK));
            case RIMECREST_WYVERN, HAILWING -> hasNearbyBlock(level, pos, 1, st ->
                    st.is(BlockTags.SNOW) || st.is(BlockTags.ICE));
            case REEDMIRE_WYVERN, SKERRYFIN_DRAKE -> level.isRainingAt(pos.above()) || hasNearbyBlock(level, pos, 2, st ->
                    st.getFluidState().is(FluidTags.WATER));
            case GLOOMHOLLOW_WYVERN -> level.getMaxLocalRawBrightness(pos) <= 4;
            case CRAGBACK_DRAKE -> pos.getY() < 40 && isStoneFloor(level.getBlockState(pos.below()));
            case SUNCOWL_DRAKE -> level.canSeeSky(pos) && hasNearbyBlock(level, pos, 1, st -> st.is(BlockTags.SAND) || st.is(BlockTags.TERRACOTTA));
            case BELLMANE_DRAKE -> hasNearbyBlock(level, pos, 3, st -> st.is(Blocks.BELL));
            case STORMTHREAD_SERPENT -> pos.getY() > 120 && level.canSeeSky(pos);
        };
    }

    public static String conditionHint(WyrmKind kind) {
        return switch (kind) {
            case CINDERHORN_DRAKE, KILNHEART_DRAKE -> "needs fire or lava nearby";
            case RIMECREST_WYVERN, HAILWING -> "needs snow or ice";
            case REEDMIRE_WYVERN, SKERRYFIN_DRAKE -> "needs water nearby";
            case GLOOMHOLLOW_WYVERN -> "needs darkness (light <= 4)";
            case CRAGBACK_DRAKE -> "needs stone below y=40";
            case SUNCOWL_DRAKE -> "needs sand or terracotta under open sky";
            case BELLMANE_DRAKE -> "needs a bell within three blocks";
            case STORMTHREAD_SERPENT -> "needs open sky above y=120";
        };
    }

    private static boolean isStoneFloor(BlockState st) {
        return st.is(BlockTags.BASE_STONE_OVERWORLD)
                || st.is(BlockTags.STONE_ORE_REPLACEABLES)
                || st.is(Blocks.COBBLESTONE)
                || st.is(Blocks.STONE_BRICKS)
                || st.is(Blocks.DEEPSLATE_BRICKS);
    }

    private static boolean hasNearbyBlock(ServerLevel level, BlockPos origin, int r,
                                          java.util.function.Predicate<BlockState> pred) {
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (pred.test(level.getBlockState(origin.offset(dx, dy, dz)))) return true;
                }
            }
        }
        return false;
    }
}
