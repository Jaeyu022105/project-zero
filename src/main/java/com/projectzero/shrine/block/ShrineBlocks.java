package com.projectzero.shrine.block;

import com.mojang.serialization.MapCodec;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateService;
import com.projectzero.gates.GateSize;
import com.projectzero.leveling.LevelingService;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import com.projectzero.shrine.MoonGate;
import com.projectzero.shrine.ShrineContent;
import com.projectzero.shrine.ShrineMarks;
import com.projectzero.shrine.ShrineRules;
import com.projectzero.shrine.guardian.GuardianRules;
import com.projectzero.skills.SkillFx;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** The small blocks of the shrines, the manor and the Unfinished Spire (DESIGN-DOCUMENT §28d, §32e, §32f). */
public final class ShrineBlocks {
    private ShrineBlocks() {}

    /** The orb between the Upturned Palms: a short sight of the old war, and the sun's blessing. */
    public static class SunOrb extends Block {
        private static final VoxelShape SHAPE = Block.box(2, 2, 2, 14, 14, 14);
        public SunOrb(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return SHAPE; }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(player instanceof ServerPlayer p) || !(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
            MobEffectInstance has = p.getEffect(ShrineContent.SUN_BLESSING.getHolder().orElseThrow());
            if (has != null && has.getDuration() > ShrineRules.SUN_BLESSING_TICKS - 1200) return InteractionResult.CONSUME;
            p.addEffect(new MobEffectInstance(ShrineContent.SUN_BLESSING.getHolder().orElseThrow(), ShrineRules.SUN_BLESSING_TICKS, 0, false, false, true));
            level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.4F, 1.2F);
            sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 50, 0.4, 0.4, 0.4, 0.16);
            SkillFx.column(sl, p.position(), 8, 0.9, 40, ParticleTypes.WAX_ON);
            for (int i = 0; i < 4; i++) {
                Component line = Component.translatable("message.projectzero.sun_orb.vision." + i);
                SkillFx.later(1 + i * ShrineRules.VISION_LINE_TICKS, () -> { if (p.isAlive() && !p.hasDisconnected()) SystemNotices.system(p, NoticeType.STORY, line); });
            }
            return InteractionResult.CONSUME;
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            if (r.nextInt(2) == 0) level.addParticle(ParticleTypes.END_ROD, pos.getX() + r.nextDouble() * 2 - 0.5, pos.getY() + r.nextDouble() * 1.6 - 0.3, pos.getZ() + r.nextDouble() * 2 - 0.5, 0, 0.015, 0);
        }
    }

    /** What the Dominion wrote down last, on the top of the spire it never finished. */
    public static class DominionRecord extends Block {
        private static final VoxelShape SHAPE = Block.box(2, 0, 4, 14, 14, 12);
        public DominionRecord(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return SHAPE; }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            for (int i = 0; i < 4; i++) {
                Component line = Component.translatable("message.projectzero.dominion_record." + i);
                SkillFx.later(1 + i * ShrineRules.VISION_LINE_TICKS, () -> { if (p.isAlive() && !p.hasDisconnected()) SystemNotices.system(p, NoticeType.STORY, line); });
            }
            level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.2F, 0.6F);
            if (!ShrineMarks.did(p, ShrineMarks.RECORD)) {
                ShrineMarks.mark(p, ShrineMarks.RECORD);
                LevelingService.grantXp(p, ShrineRules.RECORD_XP);
            }
            return InteractionResult.CONSUME;
        }
    }

    /** Capwood rot by the Sleeper's Spring. What lives in it comes out when it is cut. */
    public static class BlightBloom extends Block {
        private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 13, 14);
        public BlightBloom(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return SHAPE; }

        @Override
        public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 60, 1.5, 0.8, 1.5, 0.05);
                sl.playSound(null, pos, SoundEvents.SHROOMLIGHT_BREAK, SoundSource.BLOCKS, 1.5F, 0.5F);
                for (int i = 0; i < GuardianRules.BLOOM_MOBS && !player.isCreative(); i++) {
                    EntityType<? extends Mob> who = switch (i % 3) { case 0 -> ModEntities.SNAPJAW.get(); case 1 -> ModEntities.THORNWALKER.get(); default -> ModEntities.SPITBLOOM.get(); };
                    double a = Math.PI * 2 * i / GuardianRules.BLOOM_MOBS + 0.5;
                    BlockPos.MutableBlockPos at = pos.offset((int) Math.round(Math.cos(a) * 3), 3, (int) Math.round(Math.sin(a) * 3)).mutable();
                    for (int k = 0; k < 7 && sl.getBlockState(at.below()).getCollisionShape(sl, at.below()).isEmpty(); k++) at.move(0, -1, 0);
                    Mob m = who.spawn(sl, at.immutable(), MobSpawnType.TRIGGERED);
                    if (m != null) m.setTarget(player);
                }
            }
            return super.playerWillDestroy(level, pos, state, player);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            level.addParticle(ParticleTypes.WARPED_SPORE, pos.getX() + r.nextDouble() * 3 - 1, pos.getY() + r.nextDouble() * 1.6, pos.getZ() + r.nextDouble() * 3 - 1, 0, 0.01, 0);
        }
    }

    /** An iron stake with a chain on it: one of the four that hold the calf. */
    public static class CalfStake extends Block {
        private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 15, 12);
        public CalfStake(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return SHAPE; }
    }

    /** The moon on the water inside the Moon Gate. On a clear night it can be walked into. */
    public static class MoonReflection extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);
        public MoonReflection(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return SHAPE; }
        @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return Shapes.empty(); }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity e) {
            if (e instanceof ServerPlayer p && level instanceof ServerLevel sl) MoonGate.step(sl, pos, p);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            if (MoonGate.shining(level, pos)) level.addParticle(ParticleTypes.END_ROD, pos.getX() + r.nextDouble() * 3 - 1, pos.getY() + 0.15, pos.getZ() + r.nextDouble() * 3 - 1, 0, 0.012, 0);
        }
    }

    /** Asleep under Hollowpine Manor. At night, with someone near, a small gate opens out of it. */
    public static class GateSeed extends BaseEntityBlock {
        public static final MapCodec<GateSeed> CODEC = simpleCodec(GateSeed::new);
        private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 10, 13);
        public GateSeed(Properties p) { super(p); }
        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return SHAPE; }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new GateSeedEntity(pos, state); }

        @Override
        public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide ? null : createTickerHelper(type, ShrineContent.GATE_SEED_ENTITY.get(), GateSeedEntity::tick);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            level.addParticle(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, r.nextDouble() - 0.5, r.nextDouble() * 0.6, r.nextDouble() - 0.5);
        }
    }

    public static class GateSeedEntity extends BlockEntity {
        private long restsUntil;
        private int stirring;

        public GateSeedEntity(BlockPos pos, BlockState state) { super(ShrineContent.GATE_SEED_ENTITY.get(), pos, state); }

        static void tick(Level level, BlockPos pos, BlockState state, GateSeedEntity seed) {
            if (!(level instanceof ServerLevel sl) || (sl.getGameTime() + pos.asLong()) % 20 != 0) return;
            if (sl.getGameTime() < seed.restsUntil) return;
            long time = sl.getDayTime() % 24000;
            Player near = sl.getNearestPlayer(pos.getX(), pos.getY() + 6, pos.getZ(), ShrineRules.SEED_WAKE_RANGE, e -> !e.isSpectator());
            if (time < 13500 || time > 22500 || near == null) {
                seed.stirring = 0;
                return;
            }
            if (seed.stirring++ == 0) for (ServerPlayer p : sl.players()) if (p.distanceToSqr(pos.getCenter()) < 40 * 40) SystemNotices.system(p, NoticeType.STORY, Component.translatable("message.projectzero.gate_seed.stirs"));
            sl.playSound(null, pos, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 2.5F, 0.6F);
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 30, 0.8, 0.8, 0.8, 0.05);
            if (seed.stirring < 12) return;
            // The rift stands behind the seed, over the round of black stone; the cellar is cut to its height.
            BlockPos base = pos.offset(-2, 0, 2);
            if (sl.getBlockState(base).is(ModBlocks.GATE_PORTAL.get())) base = null;
            if (base != null && GateService.spawnGate(sl, base, GateRank.C, GateSize.SMALL, true) != null) {
                for (ServerPlayer p : sl.players()) if (p.distanceToSqr(pos.getCenter()) < 48 * 48) {
                    Component line = Component.translatable("message.projectzero.gate_seed.opens");
                    SystemNotices.system(p, NoticeType.WARNING, Component.translatable("block.projectzero.gate_seed"), line, line);
                }
            }
            seed.stirring = 0;
            seed.restsUntil = sl.getGameTime() + ShrineRules.SEED_REST_TICKS;
            seed.setChanged();
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
            super.saveAdditional(tag, lookup);
            tag.putLong("RestsUntil", restsUntil);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
            super.loadAdditional(tag, lookup);
            restsUntil = tag.getLong("RestsUntil");
        }
    }
}
