package com.projectzero.koi;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/** How koi swim and what they want: food, each other, company, and otherwise nothing much (DESIGN-DOCUMENT §46). */
final class KoiGoals {
    private KoiGoals() {}

    static void register(KoiEntity koi, GoalSelector goals) {
        goals.addGoal(0, new Startle(koi));
        goals.addGoal(1, new EatPellet(koi));
        goals.addGoal(2, new Pair(koi));
        goals.addGoal(3, new Beg(koi));
        goals.addGoal(4, new Idle(koi));
    }

    /** Swims forward along its own nose and turns like a heavy fish: no sideways sliding, no snapping round. */
    static final class Swim extends MoveControl {
        private final KoiEntity koi;

        Swim(KoiEntity koi) {
            super(koi);
            this.koi = koi;
        }

        @Override
        public void tick() {
            if (!koi.isInWater()) {
                koi.thrust = 0;
                return;
            }
            double want = 0, up = 0;
            if (operation == Operation.MOVE_TO && !koi.getNavigation().isDone()) {
                double dx = wantedX - koi.getX(), dy = wantedY - koi.getY(), dz = wantedZ - koi.getZ();
                double flat = Math.sqrt(dx * dx + dz * dz);
                float off = flat < 0.05 ? 0 : Mth.wrapDegrees((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90F - koi.getYRot());
                turn(off);
                // Brake into a sharp turn, or it circles its target for ever.
                want = speedModifier * Math.max(0.12, Mth.cos(Math.min(Math.abs(off), 90F) * Mth.DEG_TO_RAD));
                up = Mth.clamp(dy * 0.10, -0.035, 0.035);
            }
            koi.thrust += (want - koi.thrust) * (want > koi.thrust ? 0.18 : 0.06);
            float yaw = koi.getYRot() * Mth.DEG_TO_RAD;
            Vec3 v = koi.getDeltaMovement();
            // Water takes a tenth of the speed each tick, so a tenth of the wanted speed holds it.
            koi.setDeltaMovement(v.x + (-Mth.sin(yaw) * koi.thrust - v.x) * 0.25, v.y + (up - v.y) * 0.2, v.z + (Mth.cos(yaw) * koi.thrust - v.z) * 0.25);
        }

        private void turn(float off) {
            float step = Mth.clamp(off * 0.18F, -KoiRules.MAX_TURN, KoiRules.MAX_TURN);
            koi.setYRot(koi.getYRot() + step);
            koi.yBodyRot = koi.yHeadRot = koi.getYRot();
        }

        /** Turns on the spot to face a point. */
        void face(double x, double z) {
            turn(Mth.wrapDegrees((float) (Mth.atan2(z - koi.getZ(), x - koi.getX()) * Mth.RAD_TO_DEG) - 90F - koi.getYRot()));
        }
    }

    private static boolean water(Level level, BlockPos p) {
        return level.getFluidState(p).is(FluidTags.WATER) && level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    /** How the surface stands over water at p, or NaN if there is none. */
    private static double surface(Level level, BlockPos p) {
        BlockPos.MutableBlockPos m = p.mutable();
        if (!water(level, m)) return Double.NaN;
        while (water(level, m.move(0, 1, 0)) && m.getY() - p.getY() < 24) { }
        return m.getY() - 0.12;
    }

    private abstract static class KoiGoal extends Goal {
        final KoiEntity koi;

        KoiGoal(KoiEntity koi) {
            this.koi = koi;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void stop() {
            koi.setDoing(KoiEntity.GLIDE);
            koi.getNavigation().stop();
        }

        /** {@code speed} in blocks a tick. */
        void go(Vec3 p, double speed) {
            koi.getNavigation().moveTo(p.x, p.y, p.z, 1, speed);
            koi.getNavigation().setSpeedModifier(speed);
        }

        void hoverUnderSurface() {
            double top = surface(koi.level(), koi.blockPosition());
            if (!Double.isNaN(top)) lift(top - koi.getBbHeight() - 0.02);
        }

        void lift(double y) {
            Vec3 v = koi.getDeltaMovement();
            koi.setDeltaMovement(v.x, v.y + (Mth.clamp((y - koi.getY()) * 0.12, -0.03, 0.03) - v.y) * 0.3, v.z);
        }

        /** Open water near a point, away from the banks if there is a choice. y runs from 0 at the bottom to 1 at the surface. */
        @Nullable
        Vec3 openWater(Vec3 near, int range, double y) {
            Level level = koi.level();
            Vec3 best = null;
            int bestScore = -1;
            for (int i = 0; i < 10; i++) {
                BlockPos p = BlockPos.containing(near.x + (koi.getRandom().nextDouble() * 2 - 1) * range, koi.getY(), near.z + (koi.getRandom().nextDouble() * 2 - 1) * range);
                double top = surface(level, p);
                if (Double.isNaN(top)) continue;
                int score = koi.getRandom().nextInt(2);
                for (BlockPos q : new BlockPos[]{p.north(), p.south(), p.east(), p.west()}) if (water(level, q)) score += 2;
                if (score <= bestScore) continue;
                BlockPos.MutableBlockPos low = p.mutable();
                for (int k = 0; k < 4 && water(level, low.move(0, -1, 0)); k++) { }
                double floor = low.getY() + 1.08;
                bestScore = score;
                best = new Vec3(p.getX() + 0.5, Mth.lerp(y, floor, Math.max(floor, top - koi.getBbHeight() - 0.1)), p.getZ() + 0.5);
            }
            return best;
        }
    }

    /** Bolts from a blow, and from strangers wading in or running along the bank. */
    private static final class Startle extends KoiGoal {
        private Vec3 from = Vec3.ZERO;
        private int left;

        Startle(KoiEntity koi) { super(koi); }

        @Override
        public boolean canUse() {
            if (koi.hurtTime > 0) {
                from = koi.getLastHurtByMob() != null ? koi.getLastHurtByMob().position() : koi.position();
                return true;
            }
            if (koi.tickCount % 5 != koi.getId() % 5) return false;
            double r = KoiRules.STARTLE_RANGE;
            Player p = koi.level().getNearestPlayer(koi.getX(), koi.getY(), koi.getZ(), r, e -> !e.isSpectator()
                    && (e.isSprinting() || !koi.trusts() && e.isInWater()));
            if (p == null) return false;
            from = p.position();
            return true;
        }

        @Override
        public void start() {
            left = 35 + koi.getRandom().nextInt(20);
            Vec3 best = null;
            for (int i = 0; i < 6; i++) {
                Vec3 v = openWater(koi.position(), 8, 0.2);
                if (v != null && (best == null || v.distanceToSqr(from) > best.distanceToSqr(from))) best = v;
            }
            if (best != null) go(best, KoiRules.STARTLED);
        }

        @Override
        public boolean canContinueToUse() { return left > 0; }

        @Override
        public void tick() {
            if (--left == 20) koi.getNavigation().setSpeedModifier(KoiRules.EAGER);
        }
    }

    /** Swims to a pellet on the water and takes it. */
    private static final class EatPellet extends KoiGoal {
        @Nullable private ItemEntity food;
        private int left;

        EatPellet(KoiEntity koi) { super(koi); }

        @Override
        public boolean canUse() {
            if (koi.tickCount % 10 != koi.getId() % 10) return false;
            List<ItemEntity> near = koi.level().getEntitiesOfClass(ItemEntity.class, koi.getBoundingBox().inflate(KoiRules.FOOD_SIGHT, 4, KoiRules.FOOD_SIGHT),
                    e -> e.isAlive() && e.isInWater() && e.getItem().is(KoiContent.KOI_FOOD));
            // Not always the closest one, so a pond does not race for a single crumb.
            food = near.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(koi) + ((e.getId() * 31 + koi.getId() * 17) % 7) * 2)).orElse(null);
            return food != null;
        }

        @Override
        public void start() { left = 200; }

        @Override
        public boolean canContinueToUse() { return left > 0 && food != null && food.isAlive() && food.isInWater(); }

        @Override
        public void tick() {
            if (food == null) return;
            if (left-- % 8 == 0) go(food.position().add(0, -0.2, 0), KoiRules.EAGER);
            double dx = food.getX() - koi.getX(), dz = food.getZ() - koi.getZ(), d = dx * dx + dz * dz;
            koi.setDoing(d < 2.2 ? KoiEntity.GULP : KoiEntity.GLIDE);
            if (d < 0.55 * 0.55 + koi.getBbWidth() * 0.3 && Math.abs(food.getY() - koi.getY()) < 1.1) {
                food.getItem().shrink(1);
                if (food.getItem().isEmpty()) food.discard();
                koi.eat((ServerLevel) koi.level());
                food = null;
            } else if (d < 1.4) {
                hoverUnderSurface();
            }
        }
    }

    /** Two well fed koi circle together and leave a fry. */
    private static final class Pair extends KoiGoal {
        @Nullable private KoiEntity mate;
        private int together;

        Pair(KoiEntity koi) { super(koi); }

        @Override
        public boolean canUse() {
            if (!koi.inLove() || koi.tickCount % 10 != 0) return false;
            mate = koi.level().getEntitiesOfClass(KoiEntity.class, koi.getBoundingBox().inflate(9, 4, 9), koi::canPairWith).stream()
                    .min(Comparator.comparingDouble(koi::distanceToSqr)).orElse(null);
            together = 0;
            return mate != null;
        }

        @Override
        public boolean canContinueToUse() { return mate != null && koi.canPairWith(mate); }

        @Override
        public void tick() {
            if (mate == null) return;
            if (koi.tickCount % 6 == 0) {
                double a = koi.tickCount * 0.12 + (koi.getId() < mate.getId() ? 0 : Math.PI);
                go(mate.position().add(Math.cos(a) * 0.7, 0, Math.sin(a) * 0.7), KoiRules.EAGER * 0.8);
            }
            if (koi.distanceToSqr(mate) < 2.6 && ++together > 60 && koi.getId() < mate.getId()) koi.spawnFry((ServerLevel) koi.level(), mate);
        }
    }

    /** Gathers at the bank by someone with food, or by anyone standing still once it trusts people, and gulps at the surface. */
    private static final class Beg extends KoiGoal {
        @Nullable private Player player;
        @Nullable private Vec3 spot;
        private int left, bored;

        Beg(KoiEntity koi) { super(koi); }

        private boolean interesting(Player p) {
            if (p.isSpectator() || p.isSprinting() || !p.isAlive()) return false;
            if (p.getMainHandItem().is(KoiContent.KOI_FOOD) || p.getOffhandItem().is(KoiContent.KOI_FOOD)) return true;
            return koi.trusts() && bored <= 0 && !p.isInWater() && p.getDeltaMovement().horizontalDistanceSqr() < 0.003;
        }

        @Override
        public boolean canUse() {
            if (bored > 0) bored--;
            if (koi.tickCount % 15 != koi.getId() % 15) return false;
            player = koi.level().getNearestPlayer(koi.getX(), koi.getY(), koi.getZ(), KoiRules.PLAYER_SIGHT, e -> interesting((Player) e));
            return player != null && (spot = bank()) != null;
        }

        /** Water at the player's feet; each fish keeps its own place in the crowd. */
        @Nullable
        private Vec3 bank() {
            if (player == null) return null;
            Level level = koi.level();
            double best = 1e9;
            Vec3 at = null;
            int y = koi.getBlockY();
            for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
                BlockPos p = new BlockPos(player.getBlockX() + dx, y, player.getBlockZ() + dz);
                double top = surface(level, p);
                if (Double.isNaN(top) || Math.abs(top - player.getY()) > 4) continue;
                double d = p.getCenter().subtract(player.position()).horizontalDistance() + Math.floorMod(koi.getId() * 7 + dx * 5 + dz * 3, 9) * 0.28;
                if (d < best) {
                    best = d;
                    at = new Vec3(p.getX() + 0.5, top - koi.getBbHeight() - 0.05, p.getZ() + 0.5);
                }
            }
            return at;
        }

        @Override
        public void start() { left = 200 + koi.getRandom().nextInt(160); }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && player != null && spot != null && interesting(player) && player.distanceToSqr(koi) < 150;
        }

        @Override
        public void stop() {
            super.stop();
            bored = 40 + koi.getRandom().nextInt(80);
        }

        @Override
        public void tick() {
            left--;
            if (player == null || spot == null) return;
            if (left % 25 == 0) {
                Vec3 next = bank();
                if (next != null) spot = next;
            }
            double dx = spot.x - koi.getX(), dz = spot.z - koi.getZ();
            if (dx * dx + dz * dz > 0.5) {
                if (left % 10 == 0 || koi.getNavigation().isDone()) go(spot, KoiRules.EAGER * 0.75);
                koi.setDoing(KoiEntity.GLIDE);
            } else {
                koi.getNavigation().stop();
                ((Swim) koi.getMoveControl()).face(player.getX(), player.getZ());
                hoverUnderSurface();
                koi.setDoing(KoiEntity.GULP);
            }
        }
    }

    /** The rest of the day: glide somewhere, hang still, nose along the bottom, come up for a gulp; at night lie low. */
    private static final class Idle extends KoiGoal {
        private int left;
        private double y;

        Idle(KoiEntity koi) { super(koi); }

        @Override
        public boolean canUse() { return koi.isInWater(); }

        @Override
        public void start() { left = 0; }

        @Override
        public void tick() {
            if (--left <= 0) next();
            byte d = koi.doing();
            if (d == KoiEntity.GULP) hoverUnderSurface();
            else if (d != KoiEntity.GLIDE) lift(y);
        }

        private void next() {
            var r = koi.getRandom();
            boolean night = koi.level().isNight();
            float roll = r.nextFloat();
            koi.setDoing(KoiEntity.GLIDE);
            y = koi.getY();
            if (night ? roll < 0.75F : roll < 0.22F) {
                koi.getNavigation().stop();
                koi.setDoing(KoiEntity.REST);
                y = night ? floor() : Mth.lerp(0.6 + r.nextDouble() * 0.3, floor(), top());
                left = (night ? 160 : 40) + r.nextInt(120);
            } else if (roll < 0.34F) {
                koi.getNavigation().stop();
                koi.setDoing(KoiEntity.GULP);
                left = 40 + r.nextInt(50);
            } else if (roll < 0.42F) {
                koi.getNavigation().stop();
                koi.setDoing(KoiEntity.ROOT);
                y = floor() + 0.12;
                left = 50 + r.nextInt(60);
            } else {
                // Often after another koi, so a pond drifts about in loose company.
                Vec3 near = koi.position();
                int range = 7;
                if (r.nextFloat() < 0.45F) {
                    List<KoiEntity> others = koi.level().getEntitiesOfClass(KoiEntity.class, koi.getBoundingBox().inflate(9, 3, 9), k -> k != koi);
                    if (!others.isEmpty()) {
                        KoiEntity o = others.get(r.nextInt(others.size()));
                        near = o.position().add(o.getDeltaMovement().scale(30));
                        range = 2;
                    }
                }
                Vec3 to = openWater(near, range, night ? 0.1 : 0.4 + r.nextDouble() * 0.6);
                if (to != null) go(to, KoiRules.CRUISE * (0.75 + r.nextDouble() * 0.6));
                left = 60 + r.nextInt(90);
            }
        }

        /** Where a fish swims just under the surface. */
        private double top() {
            double t = surface(koi.level(), koi.blockPosition());
            return Double.isNaN(t) ? koi.getY() : t - koi.getBbHeight() - 0.05;
        }

        private double floor() {
            BlockPos.MutableBlockPos p = koi.blockPosition().mutable();
            for (int k = 0; k < 6 && water(koi.level(), p.move(0, -1, 0)); k++) { }
            return p.getY() + 1.06;
        }
    }
}
