package com.projectzero.shrine.guardian;

import com.projectzero.fx.GroundRipple;
import com.projectzero.registry.ModEntities;
import com.projectzero.shrine.ShrineContent;
import com.projectzero.skills.SkillFx;
import com.projectzero.ui.NoticeType;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Keeps a guardian at its place and runs its test (DESIGN-DOCUMENT §28c). */
public class GuardianHeartBlockEntity extends BlockEntity {
    /** Players in the middle of a test, so that a blow they strike reaches the heart that is watching them. */
    private static final Map<UUID, GuardianHeartBlockEntity> TRIALS = new HashMap<>();

    private static final class Trial {
        int ticks, slack;
        double best;
        /** Counts up once the white wolf has leapt. */
        int lunge = -1;
        Vec3 stood = Vec3.ZERO;
    }

    private final Map<UUID, Trial> trials = new HashMap<>();
    private final Map<UUID, Long> hinted = new HashMap<>();
    private final Set<UUID> visitors = new HashSet<>();
    private @Nullable GuardianEntity guest;
    private @Nullable WhaleCalfEntity calf;
    private final List<BlockPos> watched = new ArrayList<>();
    private boolean scanned;
    private long clearedAt;
    private int release = -1, clock;

    public GuardianHeartBlockEntity(BlockPos pos, BlockState state) {
        super(ShrineContent.GUARDIAN_HEART_ENTITY.get(), pos, state);
    }

    public GuardianKind kind() { return getBlockState().getValue(GuardianHeartBlock.GUARDIAN); }
    private Direction facing() { return getBlockState().getValue(GuardianHeartBlock.FACING); }

    /** The player struck something. Every one of these tests is a test of keeping still. */
    static void struck(ServerPlayer player) {
        GuardianHeartBlockEntity heart = TRIALS.get(player.getUUID());
        if (heart != null && !heart.isRemoved()) heart.fail(player, "struck");
        else TRIALS.remove(player.getUUID());
    }

    /** True while this player sits the vigil, so that the night's visitors leave them be. */
    static boolean leftInPeace(Entity e) {
        GuardianHeartBlockEntity heart = TRIALS.get(e.getUUID());
        return heart != null && !heart.isRemoved() && heart.kind() == GuardianKind.MOSS_SHELL_SLEEPER;
    }

    public static void forget(UUID player) {
        GuardianHeartBlockEntity heart = TRIALS.remove(player);
        if (heart != null) heart.trials.remove(player);
    }

    static void clearAll() { TRIALS.clear(); }

    // ---------------------------------------------------------------- keeping the place

    public static void tick(Level level, BlockPos pos, BlockState state, GuardianHeartBlockEntity heart) {
        if (level instanceof ServerLevel sl) heart.tick(sl);
    }

    private void tick(ServerLevel level) {
        clock++;
        if (clock % 20 == 1) {
            if (!level.isPositionEntityTicking(worldPosition)) return;
            boolean near = level.getNearestPlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 260, false) != null;
            if (!near) return;
            keep(level);
        }
        if (guest == null || guest.isRemoved()) return;
        switch (kind()) {
            case MOSS_SHELL_SLEEPER -> spring(level);
            case LANTERNWHALE -> grove(level);
            case HOARFANG -> causeway(level);
        }
    }

    private Vec3 seat() {
        Vec3 at = Vec3.atBottomCenterOf(worldPosition).add(0, 1, 0);
        return kind() == GuardianKind.LANTERNWHALE ? at.add(24, 24, 0) : at;
    }

    private void keep(ServerLevel level) {
        if (guest == null || guest.isRemoved() || guest.kind() != kind()) {
            if (guest != null) guest.discard();
            guest = kind().entity().create(level);
            if (guest == null) return;
            guest.heart = this;
            guest.settle(seat(), facing().toYRot(), GuardianEntity.REST);
            if (kind() == GuardianKind.MOSS_SHELL_SLEEPER) guest.act(WaveAnimated.ACT_SLEEP, 1 << 24);
            level.addFreshEntity(guest);
        }
        if (!scanned && kind() != GuardianKind.HOARFANG) {
            scanned = true;
            if (watched.isEmpty()) {
                Block wanted = kind() == GuardianKind.LANTERNWHALE ? ShrineContent.CALF_STAKE.get() : ShrineContent.BLIGHT_BLOOM.get();
                for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-26, -4, -26), worldPosition.offset(26, 12, 26))) {
                    if (level.getBlockState(p).is(wanted)) watched.add(p.immutable());
                }
                setChanged();
            }
        }
        if (kind() == GuardianKind.LANTERNWHALE && clearedAt == 0 && (calf == null || calf.isRemoved())) {
            calf = ShrineContent.WHALE_CALF.get().create(level);
            if (calf != null) {
                calf.heart = this;
                calf.settle(Vec3.atBottomCenterOf(worldPosition).add(0, 1.6, 0), facing().toYRot(), GuardianEntity.TEST);
                level.addFreshEntity(calf);
            }
        }
        if (clearedAt != 0 && trials.isEmpty() && level.getGameTime() - clearedAt > GuardianRules.HEART_REST_TICKS * 3L
                && level.getNearestPlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 48, false) == null) regrow(level);
    }

    /** Three days later the trouble is back, for whoever comes next. */
    private void regrow(ServerLevel level) {
        BlockState bad = (kind() == GuardianKind.LANTERNWHALE ? ShrineContent.CALF_STAKE : ShrineContent.BLIGHT_BLOOM).get().defaultBlockState();
        for (BlockPos p : watched) if (level.getBlockState(p).canBeReplaced()) level.setBlockAndUpdate(p, bad);
        if (kind() == GuardianKind.LANTERNWHALE) {
            for (int i = 0; i < 4; i++) spawn(level, ModEntities.ASHEN_ROGUE.get(), worldPosition.offset(i < 2 ? 11 : -11, 1, i % 2 == 0 ? 9 : -9));
        }
        clearedAt = 0;
        release = -1;
        setChanged();
    }

    private int left(ServerLevel level) {
        int n = 0;
        for (BlockPos p : watched) if (level.getBlockState(p).is(ShrineContent.CALF_STAKE.get()) || level.getBlockState(p).is(ShrineContent.BLIGHT_BLOOM.get())) n++;
        return n;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (guest != null) guest.discard();
        if (calf != null) calf.discard();
        TRIALS.values().removeIf(h -> h == this);
    }

    private static <T extends Mob> @Nullable T spawn(ServerLevel level, EntityType<T> type, BlockPos at) {
        BlockPos ground = at;
        for (int i = 0; i < 8 && !level.getBlockState(ground).getCollisionShape(level, ground).isEmpty(); i++) ground = ground.above();
        for (int i = 0; i < 8 && level.getBlockState(ground.below()).getCollisionShape(level, ground.below()).isEmpty(); i++) ground = ground.below();
        return type.spawn(level, ground, MobSpawnType.TRIGGERED);
    }

    // ---------------------------------------------------------------- words and outcomes

    private void tell(ServerPlayer p, String key, Object... args) {
        GuardianService.say(p, NoticeType.STORY, Component.translatable("message.projectzero.guardian.test." + key, args));
    }

    private void hint(ServerPlayer p, String key) {
        long now = p.serverLevel().getGameTime();
        if (now - hinted.getOrDefault(p.getUUID(), -100000L) < 1200) return;
        hinted.put(p.getUUID(), now);
        tell(p, key);
    }

    /** Someone put a hand on the guardian. */
    void touched(ServerPlayer p) {
        if (TRIALS.containsKey(p.getUUID())) return;
        if (GuardianBonds.get(p.server).passed(kind(), p.getUUID())) {
            if (!p.getInventory().contains(new net.minecraft.world.item.ItemStack(kind().token()))) GuardianService.pass(p, kind());
            else tell(p, "known", kind().title());
        } else if (p.level() instanceof ServerLevel level) {
            int left = left(level);
            switch (kind()) {
                case MOSS_SHELL_SLEEPER -> tell(p, left > 0 ? "spring.blight" : "spring.wait", left);
                case LANTERNWHALE -> tell(p, "grove.chained", left);
                case HOARFANG -> tell(p, "causeway.from_start");
            }
        }
    }

    private Trial begin(ServerPlayer p, String key) {
        Trial t = new Trial();
        trials.put(p.getUUID(), t);
        TRIALS.put(p.getUUID(), this);
        tell(p, key);
        return t;
    }

    private void end(ServerPlayer p) {
        trials.remove(p.getUUID());
        TRIALS.remove(p.getUUID());
    }

    private void pass(ServerPlayer p) {
        end(p);
        GuardianService.pass(p, kind());
    }

    private void fail(ServerPlayer p, String why) {
        end(p);
        tell(p, "failed." + why);
        if (kind() != GuardianKind.HOARFANG || !(level instanceof ServerLevel sl)) return;
        Vec3 out = Vec3.atLowerCornerOf(facing().getNormal());               // thrown back the way they came, softly
        p.push(out.x * 1.7, 0.95, out.z * 1.7);
        p.hurtMarked = true;
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 260, 0, false, false, true));
        sl.playSound(null, p.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.NEUTRAL, 2F, 0.6F);
        sl.sendParticles(ParticleTypes.GUST, p.getX(), p.getY() + 1, p.getZ(), 3, 0.5, 0.5, 0.5, 0);
        if (guest != null) guest.act(WaveAnimated.ACT_ALERT, 40);
    }

    private List<ServerPlayer> around(ServerLevel level, double range) {
        return level.getEntitiesOfClass(ServerPlayer.class, new AABB(worldPosition).inflate(range, range, range), p -> p.isAlive() && !p.isSpectator());
    }

    private @Nullable ServerPlayer present(ServerLevel level, UUID id) {
        return level.getPlayerByUUID(id) instanceof ServerPlayer p && p.isAlive() && !p.isSpectator() ? p : null;
    }

    // ---------------------------------------------------------------- the Sleeper's Spring

    /** Clear the blight from the banks, then keep still beside the water from dusk until dawn. */
    private void spring(ServerLevel level) {
        if (clock % 10 != 0) return;
        int left = left(level), time = (int) (level.getDayTime() % 24000);
        if (left == 0 && clearedAt == 0 && !watched.isEmpty()) {
            clearedAt = level.getGameTime();
            setChanged();
            for (ServerPlayer p : around(level, 40)) tell(p, "spring.clean");
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX(), worldPosition.getY() + 7, worldPosition.getZ(), 60, 10, 1, 10, 0);
        }
        boolean dusk = time >= GuardianRules.VIGIL_FROM && time <= GuardianRules.VIGIL_LAST_START;
        boolean night = time >= GuardianRules.VIGIL_FROM && time < GuardianRules.VIGIL_TO;
        for (ServerPlayer p : around(level, GuardianRules.VIGIL_RANGE)) {
            if (trials.containsKey(p.getUUID()) || TRIALS.containsKey(p.getUUID()) || GuardianBonds.get(p.server).passed(kind(), p.getUUID())) continue;
            if (left > 0) hint(p, "spring.sick");
            else if (dusk && p.isCrouching() && !p.isPassenger()) begin(p, "spring.begin");
            else hint(p, night && !dusk ? "spring.late" : "spring.wait");
        }
        for (UUID id : List.copyOf(trials.keySet())) {
            Trial t = trials.get(id);
            ServerPlayer p = present(level, id);
            if (p == null) {
                forget(id);
                trials.remove(id);
                continue;
            }
            t.ticks += 10;
            boolean still = p.isCrouching() && p.position().distanceTo(Vec3.atCenterOf(worldPosition)) <= GuardianRules.VIGIL_RANGE + 2;
            t.slack = still ? Math.max(0, t.slack - 2) : t.slack + 10;
            if (!still && t.slack == 10) p.displayClientMessage(Component.translatable("message.projectzero.guardian.test.spring.sit"), true);
            if (t.slack > GuardianRules.VIGIL_GRACE) fail(p, "rose");
            else if (!night) {
                if (t.ticks < 6000) fail(p, "slept");
                else dawn(level, p);
            } else vigil(level, p, t);
        }
        if (trials.isEmpty() && !visitors.isEmpty()) {
            for (UUID v : visitors) if (level.getEntity(v) instanceof Mob m) {
                level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 0.5, m.getZ(), 8, 0.3, 0.3, 0.3, 0.02);
                m.discard();
            }
            visitors.clear();
        }
    }

    /** Things come out of the dark to look. None of them bite, if nobody bites first. */
    private void vigil(ServerLevel level, ServerPlayer p, Trial t) {
        if (t.ticks % 40 == 0) level.sendParticles(ParticleTypes.GLOW, worldPosition.getX(), worldPosition.getY() + 8, worldPosition.getZ(), 6, 9, 1.5, 9, 0);
        if (t.ticks % 900 == 300) {
            level.playSound(null, worldPosition, SoundEvents.SNIFFER_IDLE, SoundSource.NEUTRAL, 1.6F, 0.4F);
            level.sendParticles(ParticleTypes.BUBBLE_POP, worldPosition.getX() + 0.5, worldPosition.getY() + 7, worldPosition.getZ() + 0.5, 30, 3, 0.1, 3, 0.02);
        }
        if (t.ticks % 1500 != 600 || visitors.size() >= 4) return;
        double a = level.random.nextDouble() * Math.PI * 2;
        BlockPos at = p.blockPosition().offset((int) (Math.cos(a) * 11), 2, (int) (Math.sin(a) * 11));
        EntityType<? extends Mob> who = switch ((t.ticks / 1500) % 4) {
            case 0 -> EntityType.FOX;
            case 1 -> ModEntities.SNAPJAW.get();
            case 2 -> EntityType.FROG;
            default -> ModEntities.THORNWALKER.get();
        };
        Mob m = spawn(level, who, at);
        if (m == null) return;
        visitors.add(m.getUUID());
        m.setPersistenceRequired();
        m.getNavigation().moveTo(p, 0.7);
        p.displayClientMessage(Component.translatable("message.projectzero.guardian.test.spring.visitor"), true);
    }

    private void dawn(ServerLevel level, ServerPlayer p) {
        if (guest != null) {
            guest.act(WaveAnimated.ACT_ALERT, 90);
            GuardianEntity g = guest;
            SkillFx.later(100, () -> { if (!g.isRemoved()) g.act(WaveAnimated.ACT_SLEEP, 1 << 24); });
        }
        level.playSound(null, worldPosition, SoundEvents.SNIFFER_SEARCHING, SoundSource.NEUTRAL, 2.5F, 0.4F);
        GroundRipple.send(level, Vec3.atCenterOf(worldPosition).add(0, 6, 0), 12);
        tell(p, "spring.dawn");
        pass(p);
    }

    // ---------------------------------------------------------------- the Drowned Grove

    /** The calf is chained to the lake floor. Break the chains, drive the Ashen Hand off, and hear its mother sing. */
    private void grove(ServerLevel level) {
        Vec3 c = Vec3.atBottomCenterOf(worldPosition);
        double a = clock * 0.009;
        boolean low = release >= 0 && release < 260;
        double r = low ? 15 : 27, up = low ? 13 : 25;
        guest.glide(new Vec3(c.x + Math.cos(a) * r, c.y + up + 2 * Math.sin(clock * 0.03), c.z + Math.sin(a) * r), low ? 0.5 : 0.36, 2);
        if (clock % 240 == 60) {
            guest.act(WaveAnimated.ACT_ALERT, 80);
            level.playSound(null, guest.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 5F, 0.5F);
        }
        if (release >= 0) {
            released(level, c);
            return;
        }
        if (clearedAt != 0 || calf == null || calf.isRemoved()) return;
        int left = left(level);
        double pull = Math.sin(clock * 0.07);
        calf.place(c.add(0.5 * Math.sin(clock * 0.05), 1.6 + 0.5 * pull + (4 - Math.min(4, left)) * 0.45, 0.4 * Math.cos(clock * 0.043)), facing().toYRot() + (float) (6 * pull));
        if (clock % 4 == 0) for (BlockPos p : watched) {
            if (!level.getBlockState(p).is(ShrineContent.CALF_STAKE.get())) continue;
            Vec3 from = Vec3.atCenterOf(p).add(0, 0.4, 0), to = calf.position().add(0, 2.2, 0);
            SkillFx.line(level, from, to, 0.75, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHAIN.defaultBlockState()));
        }
        if (clock % 90 == 0) {
            calf.act(WaveAnimated.ACT_ALERT, 40);
            level.playSound(null, calf.blockPosition(), SoundEvents.DOLPHIN_HURT, SoundSource.NEUTRAL, 1.4F, 0.5F);
        }
        if (clock % 20 != 0) return;
        for (ServerPlayer p : around(level, 34)) hint(p, "grove.see");
        if (left > 0 || watched.isEmpty()) return;
        List<? extends Mob> guards = level.getEntitiesOfClass(Mob.class, new AABB(worldPosition).inflate(40, 20, 40), m -> m.getType() == ModEntities.ASHEN_ROGUE.get() && m.isAlive());
        if (!guards.isEmpty()) {
            for (ServerPlayer p : around(level, 34)) p.displayClientMessage(Component.translatable("message.projectzero.guardian.test.grove.guards", guards.size()), true);
            return;
        }
        release = 0;
    }

    private void released(ServerLevel level, Vec3 c) {
        if (release++ == 0) {
            for (ServerPlayer p : around(level, 44)) tell(p, "grove.free");
            level.playSound(null, worldPosition, SoundEvents.CHAIN_BREAK, SoundSource.NEUTRAL, 3F, 0.6F);
        }
        if (calf != null && !calf.isRemoved()) {
            Vec3 f = Vec3.directionFromRotation(0, guest.getYRot());
            calf.glide(release < 60 ? c.add(0, 9, 0) : guest.position().add(-f.z * 9, -2, f.x * 9), release < 60 ? 0.14 : 0.62, 5);
            if (release % 5 == 0) level.sendParticles(ParticleTypes.GLOW, calf.getX(), calf.getY() + 1, calf.getZ(), 4, 1.2, 0.5, 1.2, 0);
        }
        if (release == 170) {
            guest.act(WaveAnimated.ACT_ALERT, 80);
            level.playSound(null, guest.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 6F, 0.4F);
            level.playSound(null, guest.blockPosition(), SoundEvents.DOLPHIN_AMBIENT, SoundSource.NEUTRAL, 6F, 0.3F);
            for (ServerPlayer p : around(level, 44)) if (!GuardianBonds.get(p.server).passed(kind(), p.getUUID())) GuardianService.pass(p, kind());
            clearedAt = level.getGameTime();
            setChanged();
        }
        if (release > 1200) {
            release = -1;
            if (calf != null) calf.discard();
        }
    }

    // ---------------------------------------------------------------- the White Causeway

    private static boolean bare(ServerPlayer p) {
        if (!p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty()) return false;
        for (EquipmentSlot s : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) if (!p.getItemBySlot(s).isEmpty()) return false;
        return true;
    }

    private static boolean walking(ServerPlayer p) {
        return !p.isSprinting() && !p.isFallFlying() && !p.getAbilities().flying && !p.isPassenger();
    }

    /** Walk the whole white road with empty hands and no armour, and stand when the wolf leaps. */
    private void causeway(ServerLevel level) {
        Vec3 c = Vec3.atBottomCenterOf(worldPosition).add(0, 1, 0), dir = Vec3.atLowerCornerOf(facing().getNormal()), side = new Vec3(-dir.z, 0, dir.x);
        for (UUID id : List.copyOf(trials.keySet())) if (present(level, id) == null) {
            trials.remove(id);
            TRIALS.remove(id);
        }
        if (clock % 5 == 0) for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            Vec3 d = p.position().subtract(c);
            double along = d.dot(dir), across = Math.abs(d.dot(side));
            if (along > GuardianRules.NERVE_LENGTH + 14 || along < -20 || across > 24 || Math.abs(d.y) > 40) {
                if (trials.containsKey(p.getUUID())) fail(p, "left");
                continue;
            }
            Trial t = trials.get(p.getUUID());
            if (t == null) {
                if (GuardianBonds.get(p.server).passed(kind(), p.getUUID()) || TRIALS.containsKey(p.getUUID())) continue;
                if (along > GuardianRules.NERVE_LENGTH - 26 && across < GuardianRules.NERVE_WIDTH) {
                    if (bare(p) && walking(p) && !p.isCreative()) begin(p, "causeway.begin").best = along;
                    else hint(p, "causeway.lay_down");
                } else if (along < 45 && across < 18) hint(p, "causeway.from_start");
                continue;
            }
            if (t.lunge >= 0) continue;
            t.best = Math.min(t.best, along);
            if (!bare(p)) fail(p, "armed");
            else if (!walking(p)) {
                t.slack += 5;
                if (t.slack == 5) p.displayClientMessage(Component.translatable("message.projectzero.guardian.test.causeway.slow"), true);
                if (t.slack > GuardianRules.NERVE_GRACE) fail(p, "ran");
            } else {
                t.slack = Math.max(0, t.slack - 1);
                if (along > t.best + 14) fail(p, "turned");
                else if (along < 14) {
                    t.lunge = 0;
                    t.stood = p.position();
                }
            }
        }
        stalk(level, c, dir, side);
    }

    /** The wolf keeps pace in the cloud beside the road, waits at its end, and leaps at whoever gets there. */
    private void stalk(ServerLevel level, Vec3 c, Vec3 dir, Vec3 side) {
        ServerPlayer who = null;
        Trial t = null;
        double best = Double.MAX_VALUE;
        for (Iterator<Map.Entry<UUID, Trial>> it = trials.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            double rank = e.getValue().lunge >= 0 ? -1 : e.getValue().best;
            if (rank < best && present(level, e.getKey()) != null) {
                best = rank;
                who = present(level, e.getKey());
                t = e.getValue();
            }
        }
        if (who == null) {
            Vec3 home = c.subtract(dir.scale(5));
            if (guest.position().distanceToSqr(home) > 1) guest.glide(home, 0.45, 5);
            else guest.place(guest.position(), net.minecraft.util.Mth.approachDegrees(guest.getYRot(), facing().toYRot(), 3));
            return;
        }
        double along = who.position().subtract(c).dot(dir);
        if (t.lunge < 0) {
            if (along > 48) {                                               // a shape in the cloud, now ahead, now beside
                Vec3 at = c.add(dir.scale(along - 16)).add(side.scale(18 * (Math.sin(clock * 0.004) > 0 ? 1 : -1))).add(0, -3, 0);
                guest.glide(at, 0.7, 5);
                if (clock % 9 == 0) level.sendParticles(ParticleTypes.CLOUD, guest.getX(), guest.getY() + 1, guest.getZ(), 5, 2, 0.4, 2, 0.02);
                if (clock % 150 == 0) level.playSound(null, guest.blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.NEUTRAL, 3F, 0.4F);
            } else {
                guest.glide(c.subtract(dir.scale(5)), 0.8, 7);
                if (guest.position().distanceToSqr(c.subtract(dir.scale(5))) < 2) guest.place(guest.position(), net.minecraft.util.Mth.approachDegrees(guest.getYRot(), GuardianEntity.yawTo(who.position().subtract(guest.position())), 6));
            }
            guest.lookToward(who);
            return;
        }
        int k = t.lunge++;
        Vec3 to = t.stood.subtract(guest.position()).multiply(1, 0, 1);
        double far = to.length();
        to = far < 0.1 ? dir : to.normalize();
        if (k < 16) guest.place(guest.position(), net.minecraft.util.Mth.approachDegrees(guest.getYRot(), GuardianEntity.yawTo(to), 14));
        if (k == 1) {
            guest.act(WaveAnimated.ACT_COIL, 16, "pounce");
            level.playSound(null, guest.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.NEUTRAL, 3F, 0.5F);
        }
        if (k == 17) guest.act(WaveAnimated.ACT_STRIKE, 10, "pounce");
        if (k >= 17 && far > 4.5) {
            double arc = k < 22 ? 0.35 : -0.35;
            guest.place(new Vec3(guest.getX() + to.x * Math.min(far - 4.4, 2.2), Math.max(c.y, guest.getY() + arc), guest.getZ() + to.z * Math.min(far - 4.4, 2.2)), guest.getYRot());
        } else if (k >= 17 && guest.getY() > c.y) guest.place(new Vec3(guest.getX(), Math.max(c.y, guest.getY() - 0.4), guest.getZ()), guest.getYRot());
        if (k == 27) {
            guest.act(WaveAnimated.ACT_RECOVER, 16, "pounce");
            GroundRipple.send(level, guest.position(), 14);
            level.playSound(null, guest.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.NEUTRAL, 3F, 0.5F);
            level.sendParticles(ParticleTypes.CLOUD, who.getX(), who.getY() + 1, who.getZ(), 50, 1.5, 1, 1.5, 0.15);
        }
        if (!bare(who)) fail(who, "armed");
        else if (who.position().multiply(1, 0, 1).distanceTo(t.stood.multiply(1, 0, 1)) > GuardianRules.LUNGE_SLACK || who.isBlocking()) fail(who, "flinched");
        else if (k > GuardianRules.LUNGE_TICKS + 12) {
            tell(who, "causeway.stood");
            pass(who);
        }
    }

    // ---------------------------------------------------------------- saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putLong("ClearedAt", clearedAt);
        tag.putLongArray("Watched", watched.stream().mapToLong(BlockPos::asLong).toArray());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        clearedAt = tag.getLong("ClearedAt");
        watched.clear();
        for (long l : tag.getLongArray("Watched")) watched.add(BlockPos.of(l));
    }
}
