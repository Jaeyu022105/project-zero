package com.projectzero.gates.red.world;

import com.projectzero.registry.ModStreetscape;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.red.KeepsakeBlock;
import com.projectzero.gates.red.RedBlocks;
import com.projectzero.gates.red.RedEntities;
import com.projectzero.gates.red.RedGateSavedData;
import com.projectzero.gates.red.RedGateService;
import com.projectzero.gates.red.RedWorldRegistry;
import com.projectzero.gates.red.mob.LingeringEntity;
import com.projectzero.gates.red.mob.WireShrikeEntity;
import com.projectzero.registry.ModCity;
import com.projectzero.registry.ModFurniture;
import com.projectzero.registry.ModSkyline;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/**
 * The Quiet After (§29f), an A rank world: our own land some time from now, with nobody left in it. Power lines over
 * pale wheat, a chapel in a sea of flowers, streets that came loose and hang in the sky, and a lighthouse leaning over a
 * sea that went away. Almost nothing here fights. The danger is that the place is being forgotten, and whoever stays
 * is forgotten with it: the fade only ever grows, and only the keepsakes people left behind push it back. With
 * {@link #KEEPSAKES_FOR_LAMP} of them found the lamp in the lighthouse is lit, and its keeper comes down.
 */
public final class QuietAfterWorld extends ChunkedRedWorld {
    public static final String ID = "quiet_after";
    public static final int KEEPSAKES_FOR_LAMP = 3;
    /** Ticks until everything has faded, if nobody finds anything. */
    private static final float FADE_TICKS = 20 * 60 * 14;
    private static final float KEEPSAKE_GIVES = 0.22F;
    private static final int LINES = 6;

    private static final BlockPos CROSSING = new BlockPos(0, 1, 236), FARM = new BlockPos(-104, 1, 150), CHAPEL = new BlockPos(96, 1, 62), HALT = new BlockPos(-22, 1, 52),
            FAIR = new BlockPos(-128, 1, -28), HARBOUR = new BlockPos(104, -3, -112), LIGHT = new BlockPos(0, -3, -214);
    /** The land ends north of here and the old sea bed begins. */
    private static final int SHORE = -86;
    private static final int[][] SKY = {{44, 58, 148, 15, 0}, {-54, 74, 96, 19, 1}, {-30, 50, 10, 13, 2}, {70, 82, -14, 17, 3}, {-88, 92, -80, 21, 1}, {30, 66, -120, 14, 0}, {150, 70, 130, 18, 2}, {-170, 62, 60, 16, 3}};

    public QuietAfterWorld() { super(ID); }

    @Override protected BlockPos arrival() { return CROSSING.south(6); }
    @Override protected BlockPos bossSpot() { return LIGHT.south(26); }
    @Override protected EntityType<? extends Mob> boss() { return RedEntities.LAST_KEEPER.get(); }
    @Override protected boolean bossMayCome(RedGateSavedData.RedGateRecord rec) { return found(rec) >= KEEPSAKES_FOR_LAMP; }
    @Override protected List<BlockPos> landmarks() { return List.of(LIGHT, CHAPEL, FARM, FAIR, HARBOUR); }

    @Override
    protected List<Place> places() {
        return List.of(new Place("crossing", CROSSING), new Place("farm", FARM.offset(0, 0, 12)), new Place("chapel", CHAPEL.offset(0, 0, 22)), new Place("halt", HALT.offset(4, 0, 0)),
                new Place("fair", FAIR.offset(14, 0, 6)), new Place("harbour", HARBOUR.offset(0, 0, 18)), new Place("lighthouse", LIGHT.offset(0, 0, 40)));
    }

    private static final Supplier<EntityType<? extends Mob>> WALKER = () -> RedEntities.PALE_WALKER.get();

    private static final List<Zone> ZONES = List.of(zone(-54, 190, 2), zone(58, 178, 2), zone(-150, 104, 3), zone(40, 112, 2), zone(-70, 78, 3), zone(150, 96, 3), zone(-176, 20, 2),
            zone(36, 6, 3), zone(-60, -20, 3), zone(156, 0, 2), zone(-190, -60, 2), zone(60, -58, 3), zone(-40, -130, 3), zone(140, -160, 2), zone(-120, -170, 2));

    private static Zone zone(int x, int z, int n) { return new Zone(new BlockPos(x, z < SHORE ? -3 : 1, z), n, List.of(WALKER)); }
    @Override protected List<Zone> zones() { return ZONES; }
    @Override public List<EntityType<? extends Mob>> surgeMobs() { return List.of(WALKER.get(), RedEntities.WIRE_SHRIKE.get()); }

    // ---------------------------------------------------------------- the fade

    private static int found(RedGateSavedData.RedGateRecord rec) { return rec.world.getInt("Found"); }

    @Override public float hazardLevel(RedGateSavedData.RedGateRecord rec, ServerPlayer player) { return rec.world.getFloat("Fade"); }

    /** Somebody picks a keepsake up. False when this is not one that belongs to the Quiet After. */
    public static boolean takeUp(ServerLevel level, BlockPos pos, ServerPlayer by) {
        if (!level.dimension().equals(RedGateService.RED_GATE)) return false;
        RedGateSavedData data = RedGateSavedData.get(level);
        RedGateSavedData.RedGateRecord rec = data.findContaining(pos);
        if (rec == null || !ID.equals(rec.worldId)) return false;
        int n = found(rec) + 1;
        rec.world.putInt("Found", n);
        rec.world.putFloat("Fade", Math.max(0F, rec.world.getFloat("Fade") - KEEPSAKE_GIVES));
        data.setDirty();
        Vec3 at = Vec3.atCenterOf(pos);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 60, 0.5, 0.5, 0.5, 0.12);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.6F, 0.8F);
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1.2F, 0.9F);
        for (ServerPlayer p : level.getPlayers(p -> p.blockPosition().closerThan(rec.regionOrigin(), rec.worldRadius + 100))) {
            p.sendSystemMessage(Component.translatable("red_world.projectzero.quiet_after.keepsake", Math.min(n, KEEPSAKES_FOR_LAMP), KEEPSAKES_FOR_LAMP).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            if (n == KEEPSAKES_FOR_LAMP) {
                SystemNotices.system(p, NoticeType.WARNING, Component.translatable("red_world.projectzero.quiet_after.lamp"));
                level.playSound(null, p.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 1.4F, 0.5F);
            }
        }
        if (n == KEEPSAKES_FOR_LAMP) light(level, rec.regionOrigin());
        return true;
    }

    private static final double LEAN = 0.13;
    private static final int TOWER = 46;

    /** Lights the lamp room of the lighthouse. */
    private static void light(ServerLevel level, BlockPos o) {
        int cx = LIGHT.getX() + (int) Math.round(TOWER * LEAN), y = LIGHT.getY() + TOWER + 3;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int k = 0; k < 3; k++) level.setBlock(o.offset(cx + x, y + k, LIGHT.getZ() + z), Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void live(ServerLevel level, RedGateSavedData data, RedGateSavedData.RedGateRecord rec, List<ServerPlayer> players) {
        long now = level.getGameTime();
        if (now % 20 != 0) return;
        float fade = rec.world.getFloat("Fade");
        fade = rec.bossDefeated ? Math.max(0F, fade - 0.02F) : Math.min(1F, fade + 20F / FADE_TICKS);
        rec.world.putFloat("Fade", fade);
        if (now % 200 == 0) data.setDirty();
        var def = RedWorldRegistry.byId(ID);
        for (ServerPlayer p : players) {
            RedGateService.syncClockToPlayer(p, rec, def);
            if (p.isCreative() || p.isSpectator() || !p.isAlive() || rec.bossDefeated) continue;
            if (fade > 0.7F) p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, true, false, true));
            if (fade >= 1F) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, true, false, true));
                if (now % 80 == 0) p.hurt(p.damageSources().magic(), 2F);
                level.sendParticles(ParticleTypes.WHITE_ASH, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.8, 0.4, 0.01);
            }
        }
        if (!rec.bossDefeated && fade > 0.12F) for (ServerPlayer p : players) forget(level, p.blockPosition(), rec.regionOrigin(), (int) (fade * fade * 70));
        if (!rec.bossDefeated && now % 400 == 0) lingering(level, data, rec, players);
    }

    /** Things round the hunters lose what they were: leaves and flowers go, fields and roads turn the same pale grey. */
    private static void forget(ServerLevel level, BlockPos round, BlockPos o, int columns) {
        for (int i = 0; i < columns; i++) {
            double a = level.random.nextDouble() * Math.PI * 2, r = 6 + Math.sqrt(level.random.nextDouble()) * 44;
            int x = round.getX() + (int) (Math.cos(a) * r), z = round.getZ() + (int) (Math.sin(a) * r);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, Math.min(round.getY() + 26, o.getY() + 100), z);
            for (int k = 0; k < 40 && level.getBlockState(p).isAir(); k++) p.move(Direction.DOWN);
            BlockState was = level.getBlockState(p), now = faded(was);
            if (now == null) continue;
            level.setBlock(p, now, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (now.isAir()) level.sendParticles(ParticleTypes.WHITE_ASH, x + 0.5, p.getY() + 0.5, z + 0.5, 4, 0.3, 0.3, 0.3, 0.01);
        }
    }

    /** What a block fades into, or null when it stays. */
    private static BlockState faded(BlockState b) {
        if (b.is(net.minecraft.tags.BlockTags.LEAVES) || b.is(net.minecraft.tags.BlockTags.FLOWERS) || b.is(Blocks.SHORT_GRASS) || b.is(RedBlocks.PALE_WHEAT.get()) || b.is(Blocks.DEAD_BUSH)) return s(Blocks.AIR);
        if (b.is(Blocks.GRASS_BLOCK) || b.is(Blocks.DIRT_PATH) || b.is(Blocks.COARSE_DIRT) || b.is(Blocks.GRAVEL) || b.is(Blocks.SAND) || b.is(ModCity.ASPHALT.get()) || b.is(ModCity.ASPHALT_LINE.get())) return s(RedBlocks.FADED_TURF.get());
        if (b.is(RedBlocks.FADED_SHINGLES.get()) || b.is(Blocks.PINK_TERRACOTTA)) return s(RedBlocks.FADED_PLASTER.get());
        return null;
    }

    /** She comes to one hunter at a time, at the edge of what they see, and has only so much to say. */
    private void lingering(ServerLevel level, RedGateSavedData data, RedGateSavedData.RedGateRecord rec, List<ServerPlayer> players) {
        ServerPlayer p = players.get(level.random.nextInt(players.size()));
        if (rec.world.getInt("Told") >= LINES || p.isSpectator() || near(List.of(p), rec.bossHallPos, 60)
                || !level.getEntitiesOfClass(LingeringEntity.class, p.getBoundingBox().inflate(50)).isEmpty()) return;
        LingeringEntity her = RedEntities.LINGERING.get().create(level);
        if (her == null) return;
        for (int tries = 0; tries < 10; tries++) {
            double turn = Math.toRadians(46 + level.random.nextInt(24)) * (level.random.nextBoolean() ? 1 : -1);
            Vec3 way = p.getLookAngle().multiply(1, 0, 1).normalize().yRot((float) turn).scale(11 + level.random.nextInt(8));
            BlockPos at = BlockPos.containing(p.getX() + way.x, p.getY(), p.getZ() + way.z);
            for (int dy = 3; dy >= -4; dy--) {
                BlockPos b = at.above(dy);
                if (level.getBlockState(b.below()).getCollisionShape(level, b.below()).isEmpty()) continue;
                AABB room = RedEntities.LINGERING.get().getSpawnAABB(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
                if (!level.noCollision(room)) break;
                her.moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 0, 0);
                her.appearTo(p, q -> {
                    int n = rec.world.getInt("Told");
                    if (n >= LINES) return;
                    rec.world.putInt("Told", n + 1);
                    data.setDirty();
                    q.sendSystemMessage(Component.translatable("red_world.projectzero.quiet_after.lingering." + n).withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC));
                });
                level.addFreshEntity(her);
                return;
            }
        }
    }

    // ---------------------------------------------------------------- drawing

    private static BlockState s(Block b) { return b.defaultBlockState(); }
    private static double reach(BlockPos p, double x, double z) { return Math.hypot(x - p.getX(), z - p.getZ()); }

    /** The ground at a place: gentle fields, then down over the old beach on to the sea bed. */
    private static int ground(RedCanvas c, int x, int z) {
        double shore = SHORE + c.noise(x * 0.02, 3, 1) * 12;
        double flat = Math.min(1, Math.min(Math.abs(x), 14) / 14.0);
        double fields = Math.max(0, c.noise(x * 0.012, z * 0.012, 2) * 3.4 + 0.6) * flat;
        for (BlockPos p : new BlockPos[]{FARM, CHAPEL, HALT, FAIR, CROSSING}) fields *= Math.min(1, Math.max(0, reach(p, x, z) - 24) / 18);
        if (z >= shore + 10) return (int) Math.round(fields * Math.min(1, (z - shore - 10) / 30));
        if (z > shore - 8) return (int) Math.round(-4 * (shore + 10 - z) / 18);
        double bed = -4 + c.noise(x * 0.03, z * 0.03, 4) * 1.3 * Math.min(1, Math.max(0, Math.min(reach(LIGHT, x, z) - 44, reach(HARBOUR, x, z) - 30)) / 14);
        return (int) Math.round(Math.max(-6, bed));
    }

    @Override
    protected void draw(RedCanvas c, int radius, GateRank rank) {
        land(c);
        road(c);
        powerLines(c);
        farm(c, rank);
        chapel(c, rank);
        halt(c);
        fair(c, rank);
        harbour(c, rank);
        lighthouse(c, rank);
        for (int[] i : SKY) street(c, i, rank);
        sundries(c, rank);
    }

    private void land(RedCanvas c) {
        for (int x = c.minX; x <= c.maxX; x++) for (int z = c.minZ; z <= c.maxZ; z++) {
            int g = ground(c, x, z);
            boolean bed = z < SHORE + c.noise(x * 0.02, 3, 1) * 12 + 2;
            BlockState top, under = s(bed ? Blocks.SANDSTONE : Blocks.DIRT);
            double n = c.noise(x * 0.05, z * 0.05, 5);
            if (bed) top = s(n > 0.45 ? Blocks.GRAVEL : n < -0.5 ? Blocks.CALCITE : c.rnd(x, z, 6) < 0.05 ? Blocks.DEAD_BRAIN_CORAL_BLOCK : Blocks.SAND);
            else top = s(n > 0.55 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK);
            for (int y = RedCanvas.MIN_Y + 1; y < g; y++) c.set(x, y, z, y > g - 3 ? under : s(Blocks.STONE));
            c.set(x, g, z, top);
            if (bed) {
                double r = c.rnd(x, z, 7);
                if (r < 0.006) c.set(x, g + 1, z, s(Blocks.DEAD_BUSH));
                else if (r < 0.011) c.set(x, g + 1, z, s(Blocks.DEAD_TUBE_CORAL).setValue(BlockStateProperties.WATERLOGGED, false));
                else if (r < 0.014) c.set(x, g + 1, z, s(Blocks.DEAD_FIRE_CORAL_FAN).setValue(BlockStateProperties.WATERLOGGED, false));
                continue;
            }
            if (kept(x, z)) continue;
            // Fields in strips, each with its own height of wheat, some gone to flowers.
            double field = c.noise(x * 0.018 + 40, z * 0.018, 8), r = c.rnd(x, z, 9), chapel = reach(CHAPEL, x, z);
            if (chapel < 58 + n * 8) {
                if (r < 0.62) c.set(x, g + 1, z, s(r < 0.16 ? Blocks.OXEYE_DAISY : r < 0.28 ? Blocks.AZURE_BLUET : r < 0.38 ? Blocks.WHITE_TULIP : r < 0.46 ? Blocks.CORNFLOWER : r < 0.5 ? Blocks.PINK_TULIP : Blocks.SHORT_GRASS));
            } else if (field > -0.28) {
                if (r < 0.93 && !(Math.floorMod(x, 34) == 0 && field < 0.5)) {
                    c.set(x, g, z, r < 0.03 ? s(Blocks.COARSE_DIRT) : top);
                    c.set(x, g + 1, z, s(RedBlocks.PALE_WHEAT.get()));
                }
            } else if (r < 0.4) c.set(x, g + 1, z, s(r < 0.34 ? Blocks.SHORT_GRASS : r < 0.37 ? Blocks.OXEYE_DAISY : Blocks.DEAD_BUSH));
        }
        // Lone trees, bleached white
        for (int i = Math.floorDiv(c.minX - 6, 38); i <= Math.floorDiv(c.maxX + 6, 38); i++) for (int k = Math.floorDiv(c.minZ - 6, 38); k <= Math.floorDiv(c.maxZ + 6, 38); k++) {
            if (c.rnd(i, k, 10) > 0.33) continue;
            int x = i * 38 + 6 + (int) (c.rnd(i, k, 11) * 26), z = k * 38 + 6 + (int) (c.rnd(i, k, 12) * 26);
            if (z < SHORE + 26 || kept(x, z) || Math.abs(x) < 12) continue;
            tree(c, x, ground(c, x, z), z, 6 + (int) (c.rnd(i, k, 13) * 4), i * 31 + k);
        }
    }

    private static void tree(RedCanvas c, int x, int g, int z, int h, int id) {
        if (!c.near(x, z, 6)) return;
        for (int y = 1; y <= h; y++) c.set(x, g + y, z, s(Blocks.BIRCH_LOG));
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) for (int dy = -2; dy <= 3; dy++) {
            double d = Math.sqrt(dx * dx + dz * dz + dy * dy * 2.2);
            if (d < 4.2 - c.rnd(x + dx, dy + id, z + dz, 14) * 1.7) c.fill(x + dx, g + h + dy, z + dz, s(c.rnd(x + dx, dy, z + dz, 15) < 0.3 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.CHERRY_LEAVES).setValue(BlockStateProperties.PERSISTENT, true));
        }
    }

    private static boolean kept(int x, int z) {
        return Math.abs(x) <= 5 && z > SHORE - 60 || reach(CROSSING, x, z) < 15 || Math.abs(x - FARM.getX()) < 20 && Math.abs(z - FARM.getZ()) < 17 || Math.abs(x - CHAPEL.getX()) < 10 && Math.abs(z - CHAPEL.getZ()) < 18
                || Math.abs(x - HALT.getX()) < 9 && Math.abs(z - HALT.getZ()) < 6 || reach(FAIR, x, z) < 22;
    }

    /** One road from the crossing to the sea, cracked and grown over. */
    private void road(RedCanvas c) {
        for (int x = Math.max(c.minX, -5); x <= Math.min(c.maxX, 5); x++) for (int z = c.minZ; z <= c.maxZ; z++) if (z > SHORE - 40) road(c, x, z, x, z, Direction.Axis.Z);
        for (int z = Math.max(c.minZ, CROSSING.getZ() - 5); z <= Math.min(c.maxZ, CROSSING.getZ() + 5); z++) for (int x = c.minX; x <= c.maxX; x++) if (Math.abs(x) > 5) road(c, x, z, z - CROSSING.getZ(), x, Direction.Axis.X);
        // lanes to the places
        lane(c, FARM.getX() + 14, FARM.getZ(), 0);
        lane(c, CHAPEL.getX() - 8, CHAPEL.getZ() + 20, 0);
        lane(c, FAIR.getX() + 18, FAIR.getZ(), 0);
    }

    private void road(RedCanvas c, int x, int z, int across, int along, Direction.Axis way) {
        int g = ground(c, x, z);
        double worn = c.noise(x * 0.15, z * 0.15, 20) + c.rnd(x, z, 21) * 0.35;
        if (Math.abs(across) == 5 ? worn > -0.1 : worn > 0.85) return;
        c.set(x, g + 1, z, (BlockState) null);
        c.set(x, g, z, Math.abs(across) == 5 ? s(Blocks.GRAVEL) : worn > 0.62 ? s(Blocks.GRAVEL)
                : across == 0 && Math.floorMod(along, 8) < 4 ? ModCity.ASPHALT_LINE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, way) : s(ModCity.ASPHALT.get()));
    }

    private void lane(RedCanvas c, int toX, int z, int salt) {
        int from = Math.min(0, toX), to = Math.max(0, toX);
        for (int x = Math.max(c.minX, from); x <= Math.min(c.maxX, to); x++) if (Math.abs(x) > 5) for (int k = -1; k <= 1; k++) {
            int zz = z + (int) Math.round(c.noise(x * 0.05, z, 22) * 3 * Math.sin(Math.PI * (x - from) / (double) (to - from))) + k, g = ground(c, x, zz);
            c.set(x, g, zz, c.rnd(x, zz, 23) < 0.25 ? s(Blocks.COARSE_DIRT) : s(Blocks.DIRT_PATH));
            c.set(x, g + 1, zz, (BlockState) null);
        }
    }

    /** Two lines of masts along the road and one across the fields, with the birds that sit on them. */
    private void powerLines(RedCanvas c) {
        line(c, 9, 300, 9, -70, 24, true);
        line(c, -200, 118, 200, 118, 26, false);
        line(c, -210, -6, 90, -6, 28, false);
    }

    private void line(RedCanvas c, int x0, int z0, int x1, int z1, int step, boolean north) {
        int len = Math.abs(north ? z1 - z0 : x1 - x0), n = len / step, high = 11;
        for (int i = 0; i <= n; i++) {
            int x = north ? x0 : x0 + i * step, z = north ? z0 - i * step : z0;
            int g = ground(c, x, z);
            if (c.near(x, z, 4) && !(kept(x, z) && !north)) {
                for (int y = 1; y <= high + 1; y++) c.set(x, g + y, z, y == 1 ? s(ModCity.CAST_CONCRETE.get()) : s(Blocks.STRIPPED_BIRCH_LOG));
                for (int k = -2; k <= 2; k++) c.set(north ? x + k : x, g + high, north ? z : z + k, s(Blocks.STRIPPED_BIRCH_WOOD).setValue(RotatedPillarBlock.AXIS, north ? Direction.Axis.X : Direction.Axis.Z));
                for (int k = -2; k <= 2; k += 4) c.set(north ? x + k : x, g + high + 1, north ? z : z + k, s(Blocks.LIGHTNING_ROD));
            }
            if (i == n || c.rnd(x, z, 24) < 0.1) continue;                                                      // some spans are down
            int nx = north ? x0 : x + step, nz = north ? z - step : z0, g1 = ground(c, nx, nz);
            Direction.Axis axis = north ? Direction.Axis.Z : Direction.Axis.X;
            BlockState cable = RedBlocks.HUNG_CABLE.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
            for (int side = -2; side <= 2; side += 4) for (int k = 1; k < step; k++) {
                double t = k / (double) step;
                int y = (int) Math.round(g + high + 2 + (g1 - g) * t - Math.sin(Math.PI * t) * 2.4);
                c.fill(north ? x + side : x + k, y, north ? z - k : z + side, cable);
            }
            if (c.rnd(x, z, 25) < 0.36) for (int k = 5; k < step - 4; k += 3) {                                   // a row of shrikes
                double t = k / (double) step;
                int y = (int) Math.round(g + high + 2 + (g1 - g) * t - Math.sin(Math.PI * t) * 2.4) + 1;
                c.then(north ? x - 2 : x + k, y, north ? z - k : z - 2, (level, pos) -> {
                    WireShrikeEntity b = RedEntities.WIRE_SHRIKE.get().create(level);
                    if (b == null) return;
                    b.moveTo(pos.getX() + 0.5, pos.getY() - 0.4, pos.getZ() + 0.5, level.random.nextFloat() * 360F, 0F);
                    b.setPersistenceRequired();
                    RedGateSavedData.RedGateRecord rec = RedGateSavedData.get(level).findContaining(pos);
                    if (rec != null) {
                        GateRank rank = com.projectzero.gates.red.RedWorld.combatRankFor(rec);
                        com.projectzero.gates.MobScaling.apply(b, rank, (rank.minLevel() + rank.maxLevel()) / 2);
                    }
                    b.perch();
                    level.addFreshEntity(b);
                });
            }
        }
    }

    private static void keepsake(RedCanvas c, int x, int y, int z, int kind, Direction d) {
        c.set(x, y, z, RedBlocks.KEEPSAKE.get().defaultBlockState().setValue(KeepsakeBlock.KIND, kind).setValue(BlockStateProperties.HORIZONTAL_FACING, d));
    }

    private static BlockState stair(Block b, Direction d) { return b.defaultBlockState().setValue(StairBlock.FACING, d); }

    /** A plain house of plaster and faded shingles, gable along x, half its windows gone. */
    private void house(RedCanvas c, int x0, int y, int z0, int w, int d, int wall, double ruin) {
        for (int x = Math.max(c.minX, x0 - 1); x <= Math.min(c.maxX, x0 + w); x++) for (int z = Math.max(c.minZ, z0 - 1); z <= Math.min(c.maxZ, z0 + d); z++) {
            boolean in = x >= x0 && x < x0 + w && z >= z0 && z < z0 + d, edge = in && (x == x0 || x == x0 + w - 1 || z == z0 || z == z0 + d - 1);
            boolean corner = (x == x0 || x == x0 + w - 1) && (z == z0 || z == z0 + d - 1);
            int up = wall + 1 + (int) Math.min(z - z0 + 1, z0 + d - z);
            boolean open = c.noise(x * 0.22, z * 0.22, 30) > 1 - ruin;
            if (in) {
                c.set(x, y, z, s(Blocks.BIRCH_PLANKS));
                for (int k = 1; k < up; k++) {
                    BlockState b = null;
                    if (edge && k <= wall || in && (x == x0 || x == x0 + w - 1)) {
                        int along = x == x0 || x == x0 + w - 1 ? z - z0 : x - x0;
                        b = corner ? s(Blocks.STRIPPED_BIRCH_LOG) : k == 2 && along % 4 == 2 ? (c.rnd(x, z, 31) < 0.5 ? s(Blocks.GLASS_PANE) : null) : k == 1 ? s(ModCity.CAST_CONCRETE.get()) : s(RedBlocks.FADED_PLASTER.get());
                        if (open && k > 2) b = null;
                    }
                    c.set(x, y + k, z, b);
                }
            }
            if (!open) {
                boolean ridge = d % 2 == 1 && z - z0 == d / 2;
                c.set(x, y + up, z, ridge || c.rnd(x, z, 32) < 0.86 ? s(RedBlocks.FADED_SHINGLES.get()) : null);
            }
        }
    }

    private static void door(RedCanvas c, int x, int y, int z) { c.box(x, y + 1, z, x, y + 2, z, null); }

    private void farm(RedCanvas c, GateRank rank) {
        int fx = FARM.getX(), fz = FARM.getZ();
        if (!c.near(fx, fz, 24)) return;
        house(c, fx - 12, 0, fz - 6, 13, 11, 4, 0.35);
        door(c, fx - 6, 0, fz + 4);
        c.set(fx - 9, 1, fz - 4, s(ModFurniture.DINING_TABLE.get()));
        c.set(fx - 8, 1, fz - 4, s(ModFurniture.WOODEN_CHAIR.get()));
        c.set(fx - 10, 1, fz - 4, s(ModFurniture.WOODEN_CHAIR.get()));
        c.set(fx - 3, 1, fz - 4, s(Blocks.CAULDRON));
        c.set(fx - 11, 1, fz + 2, s(Blocks.BOOKSHELF));
        c.set(fx - 11, 2, fz + 2, s(Blocks.WHITE_CANDLE));
        keepsake(c, fx - 9, 2, fz - 4, 2, Direction.SOUTH);
        // The barn has only its ribs left.
        for (int i = 0; i <= 4; i++) {
            int x = fx + 6 + i * 3;
            for (int y = 1; y <= 5; y++) { c.set(x, y, fz - 7, s(Blocks.STRIPPED_SPRUCE_LOG)); c.set(x, y, fz + 3, s(Blocks.STRIPPED_SPRUCE_LOG)); }
            for (int k = 0; k <= 5; k++) { c.set(x, 6 + k, fz - 7 + k, s(Blocks.SPRUCE_PLANKS)); c.set(x, 6 + k, fz + 3 - k, s(Blocks.SPRUCE_PLANKS)); }
        }
        for (int x = fx + 6; x <= fx + 18; x++) for (int z = fz - 6; z <= fz + 2; z++) if (c.rnd(x, z, 33) < 0.3) c.box(x, 1, z, x, 1 + (int) (c.rnd(x, z, 34) * 2.4), z, s(Blocks.HAY_BLOCK));
        // windmill, its sails stopped
        int wx = fx - 15, wz = fz + 11;
        for (int y = 1; y <= 13; y++) for (int a = 0; a < 4; a++) c.set(wx + (a % 2 == 0 ? -1 : 1) * (y < 7 ? 1 : 0), y, wz + (a < 2 ? -1 : 1) * (y < 7 ? 1 : 0), s(Blocks.STRIPPED_BIRCH_LOG));
        for (int k = 1; k <= 4; k++) for (Direction d : new Direction[]{Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST}) c.set(wx + d.getStepX() * k, 13 + d.getStepY() * k, wz + 1, s(k == 1 ? Blocks.STRIPPED_BIRCH_LOG : Blocks.BIRCH_TRAPDOOR).trySetValue(BlockStateProperties.OPEN, true).trySetValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        UndersideWorld.cache(c, fx + 11, 1, fz - 2, rank, false);
    }

    /** White chapel, open to the sky at one end, and the flowers have come in. */
    private void chapel(RedCanvas c, GateRank rank) {
        int cx = CHAPEL.getX(), cz = CHAPEL.getZ();
        if (!c.near(cx, cz, 26)) return;
        int x0 = cx - 6, z0 = cz - 15, w = 13, l = 28;
        for (int x = Math.max(c.minX, x0 - 1); x <= Math.min(c.maxX, x0 + w); x++) for (int z = Math.max(c.minZ, z0); z < Math.min(c.maxZ + 1, z0 + l); z++) {
            int dx = Math.abs(x - cx), dz = z - z0;
            boolean end = dz == 0 || dz == l - 1, side = dx == 6;
            int up = 9 + (6 - dx);
            boolean open = c.noise(x * 0.13, z * 0.13, 40) > 0.25 && dz > 4 && dz < 22;
            if (dx > 6) {
                if (!open) c.set(x, 8, z, stair(Blocks.QUARTZ_STAIRS, x > cx ? Direction.WEST : Direction.EAST));
                if (dz % 6 == 3) c.box(x, 1, z, x, 6, z, s(RedBlocks.FADED_PLASTER.get()));
                continue;
            }
            c.set(x, 0, z, s((x + z) % 2 == 0 ? Blocks.POLISHED_DIORITE : Blocks.CALCITE));
            for (int y = 1; y <= up; y++) {
                boolean window = side && dz % 6 == 0 && y >= 3 && y <= 7 || dz == 0 && dx <= 1 && y >= 5 && y <= 10;
                BlockState b = side && y <= 8 || end ? window ? s(c.rnd(x, y, z, 41) < 0.7 ? (dx + y) % 3 == 0 ? Blocks.PINK_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.WHITE_STAINED_GLASS) : s(RedBlocks.FADED_PLASTER.get()) : null;
                if (open && y > 6) b = null;
                c.set(x, y, z, b);
            }
            if (!open && !end) c.set(x, up, z, s(RedBlocks.FADED_SHINGLES.get()));
            if (!end && !side && c.rnd(x, z, 42) < (open ? 0.5 : 0.12) && dx > 0) c.set(x, 1, z, s(c.rnd(x, z, 43) < 0.5 ? Blocks.OXEYE_DAISY : Blocks.AZURE_BLUET));
            if (dz > 7 && dz < 22 && dz % 3 == 0 && dx >= 2 && dx <= 5) c.set(x, 1, z, stair(Blocks.BIRCH_STAIRS, Direction.SOUTH));
        }
        c.box(cx - 1, 1, z0 + l - 1, cx + 1, 3, z0 + l - 1, null);
        c.box(cx - 1, 1, z0 + 3, cx + 1, 1, z0 + 3, s(Blocks.QUARTZ_BLOCK));
        keepsake(c, cx, 2, z0 + 3, 0, Direction.SOUTH);
        // the tower over the door, with the bell still in it
        for (int y = 9; y <= 24; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2, arch = y > 16 && y < 21 && (Math.abs(x) < 2 || Math.abs(z) < 2);
            int k = y - 21;
            c.set(cx + x, y, z0 + l - 4 + z, y >= 21 ? (Math.max(Math.abs(x), Math.abs(z)) <= 2 - k / 2 ? s(RedBlocks.FADED_SHINGLES.get()) : null) : edge && !arch ? s(RedBlocks.FADED_PLASTER.get()) : y == 16 ? s(Blocks.BIRCH_PLANKS) : null);
        }
        c.set(cx, 20, z0 + l - 4, s(Blocks.BELL).setValue(BlockStateProperties.BELL_ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
        UndersideWorld.cache(c, cx - 4, 1, z0 + 2, rank, true);
    }

    /** A country bus stop. The timetable is still up. */
    private void halt(RedCanvas c) {
        int x = HALT.getX(), z = HALT.getZ();
        c.box(x - 4, 0, z - 3, x + 4, 0, z + 2, s(ModCity.PAVING_SLABS.get()));
        c.box(x - 4, 1, z - 3, x - 4, 3, z + 2, s(Blocks.WHITE_STAINED_GLASS));
        c.box(x - 4, 1, z - 3, x + 4, 3, z - 3, s(Blocks.WHITE_STAINED_GLASS));
        for (int[] p : new int[][]{{-4, -3}, {4, -3}, {-4, 2}, {4, 2}}) c.box(x + p[0], 1, z + p[1], x + p[0], 3, z + p[1], s(ModSkyline.BRUSHED_STEEL.get()));
        c.box(x - 4, 4, z - 3, x + 4, 4, z + 2, s(RedBlocks.FADED_SHINGLES.get()));
        for (int k = -2; k <= 2; k++) c.set(x + k, 1, z - 2, stair(Blocks.BIRCH_STAIRS, Direction.NORTH));
        keepsake(c, x + 3, 1, z - 2, 3, Direction.SOUTH);
        c.box(x + 6, 1, z + 2, x + 6, 3, z + 2, s(ModCity.LAMP_POLE.get()));
        c.set(x + 6, 4, z + 2, s(Blocks.LIGHT_BLUE_CONCRETE));
    }

    /** A little fair: the wheel stands, two of its cabins are down. */
    private void fair(RedCanvas c, GateRank rank) {
        int fx = FAIR.getX(), fz = FAIR.getZ(), r = 15, hub = 18;
        if (!c.near(fx, fz, 26)) return;
        for (int x = Math.max(c.minX, fx - 20); x <= Math.min(c.maxX, fx + 20); x++) for (int z = Math.max(c.minZ, fz - 20); z <= Math.min(c.maxZ, fz + 20); z++)
            if (reach(FAIR, x, z) < 20 + c.noise(x * 0.2, z * 0.2, 50) * 2) c.set(x, 0, z, s(c.rnd(x, z, 51) < 0.25 ? Blocks.GRASS_BLOCK : (x + z) % 5 == 0 ? Blocks.SMOOTH_STONE : ModCity.PAVING_SLABS.get()));
        for (int side = -1; side <= 1; side += 2) for (int y = 1; y <= hub; y++) {
            int off = Math.round((hub - y) * 0.42F);
            for (int k = -1; k <= 1; k += 2) c.set(fx + k * off, y, fz + side * 2, s(ModSkyline.BRUSHED_STEEL.get()));
        }
        for (int dx = -r - 1; dx <= r + 1; dx++) for (int dy = -r - 1; dy <= r + 1; dy++) {
            double d = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
            boolean rim = Math.abs(d - r) < 0.6, spoke = d < r && Math.abs(Math.sin(a * 4)) * d < 0.62;
            if (rim || spoke || d < 1.6) c.set(fx + dx, hub + dy, fz, s(rim ? Blocks.WHITE_CONCRETE : ModSkyline.BRUSHED_STEEL.get()));
        }
        Block[] paint = {Blocks.PINK_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.WHITE_TERRACOTTA};
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int x = fx + (int) Math.round(Math.cos(a) * r), y = hub + (int) Math.round(Math.sin(a) * r) - 3;
            if (i == 0 || i == 3) { x += i == 0 ? 3 : -4; y = 1; }                                                // these fell
            c.box(x - 1, y, fz - 1, x + 1, y + 2, fz + 1, s(paint[i % 4]));
            c.box(x, y + 1, fz - 1, x, y + 1, fz + 1, null);
            c.box(x - 1, y + 1, fz, x + 1, y + 1, fz, null);
        }
        keepsake(c, fx + r + 3, 2, fz, 0, Direction.SOUTH);
        // a small carousel without its horses
        int gx = fx - 4, gz = fz + 13;
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            double d = Math.hypot(x, z);
            if (d < 5.4) { c.set(gx + x, 1, gz + z, s(Blocks.BIRCH_SLAB)); c.set(gx + x, 6 + (int) ((5.4 - d) * 0.5), gz + z, s(((int) ((Math.atan2(z, x) + Math.PI) * 2.55) & 1) == 0 ? Blocks.PINK_WOOL : Blocks.WHITE_WOOL)); }
            if (d > 3.3 && d < 4.4 && (x + z) % 3 == 0) c.box(gx + x, 2, gz + z, gx + x, 5, gz + z, s(Blocks.LIGHTNING_ROD));
        }
        c.box(gx, 1, gz, gx, 7, gz, s(Blocks.STRIPPED_BIRCH_LOG));
        UndersideWorld.cache(c, fx - 16, 1, fz + 3, rank, false);
    }

    private void boat(RedCanvas c, int x0, int y, int z0, int len, int wide, boolean alongX, double tilt, Block paint) {
        for (int i = 0; i < len; i++) {
            double t = i / (double) (len - 1), half = wide * Math.sin(Math.PI * Math.min(0.94, t * 0.8 + 0.2)) + 0.4;
            for (int k = -(int) half; k <= (int) half; k++) {
                int floor = Math.abs(k) >= (int) half ? 1 : 0, lift = (int) Math.round(k * tilt) + (t < 0.12 ? 1 : 0);
                for (int h = floor; h <= 3; h++) {
                    boolean shell = Math.abs(k) == (int) half || h == floor || i == 0 || i == len - 1;
                    int x = x0 + (alongX ? i : k), z = z0 + (alongX ? k : i);
                    if (h > 0 && !shell || c.rnd(x, h, z, 60) < 0.05) continue;
                    c.set(x, y + h + lift, z, s(h == 3 ? Blocks.STRIPPED_SPRUCE_WOOD : h == 2 ? paint : Blocks.SPRUCE_PLANKS));
                }
            }
        }
    }

    /** The harbour: a quay over nothing, boats where the water left them. */
    private void harbour(RedCanvas c, GateRank rank) {
        int hx = HARBOUR.getX(), hz = HARBOUR.getZ();
        if (!c.near(hx, hz, 40)) return;
        for (int x = Math.max(c.minX, hx - 30); x <= Math.min(c.maxX, hx + 30); x++) for (int z = Math.max(c.minZ, hz + 12); z <= Math.min(c.maxZ, hz + 17); z++) {
            for (int y = -5; y <= 0; y++) c.set(x, y, z, s(ModStreetscape.QUAY_CONCRETE.get()));
            c.box(x, 1, z, x, 3, z, null);
            if (z == hz + 12 && x % 6 == 0) c.set(x, 1, z, s(Blocks.POLISHED_DEEPSLATE_WALL));
        }
        for (int z = Math.max(c.minZ, hz - 10); z <= Math.min(c.maxZ, hz + 11); z++) for (int x = hx - 1; x <= hx + 1; x++) {
            if (c.rnd(x, z, 61) > 0.12) c.set(x, 0, z, s(Blocks.SPRUCE_PLANKS));
            if (z % 5 == 0 && x != hx) c.box(x, -5, z, x, 0, z, s(Blocks.STRIPPED_SPRUCE_LOG));
        }
        for (int k = 0; k < 4; k++) c.box(hx - 8, -3 + k, hz + 11 - k, hx - 6, -3 + k, hz + 11 - k, stair(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH));
        boat(c, hx - 22, -4, hz - 6, 15, 3, true, 0.35, Blocks.LIGHT_BLUE_TERRACOTTA);
        boat(c, hx + 10, -4, hz - 16, 19, 4, false, -0.3, Blocks.WHITE_TERRACOTTA);
        boat(c, hx - 10, -4, hz - 24, 11, 2, true, 0.5, Blocks.PINK_TERRACOTTA);
        keepsake(c, hx - 15, -3, hz - 6, 1, Direction.EAST);
        c.set(hx - 15, -4, hz - 6, s(Blocks.SPRUCE_PLANKS));
        UndersideWorld.cache(c, hx + 10, -2, hz - 7, rank, true);
    }

    /** The lighthouse leans a little further every year. The keeper's floor is the old reef in front of it. */
    private void lighthouse(RedCanvas c, GateRank rank) {
        int lx = LIGHT.getX(), lz = LIGHT.getZ(), base = LIGHT.getY() - 1, ax = bossSpot().getX(), az = bossSpot().getZ();
        if (!c.near(lx, lz + 12, 46)) return;
        for (int x = Math.max(c.minX, ax - 26); x <= Math.min(c.maxX, ax + 26); x++) for (int z = Math.max(c.minZ, az - 26); z <= Math.min(c.maxZ, az + 26); z++) {
            double d = Math.hypot(x - ax, z - az);
            if (d > 25.5) continue;
            c.box(x, base + 1, z, x, base + 7, z, null);
            c.set(x, base, z, s(d > 23.5 ? Blocks.STONE_BRICKS : (int) d % 8 == 0 ? Blocks.POLISHED_DIORITE : c.rnd(x, z, 70) < 0.12 ? Blocks.CALCITE : c.rnd(x, z, 71) < 0.1 ? Blocks.SAND : Blocks.SMOOTH_SANDSTONE));
            for (int y = RedCanvas.MIN_Y + 1; y < base; y++) c.fill(x, y, z, s(Blocks.SANDSTONE));
            if (d > 23.5 && (int) Math.round(Math.atan2(z - az, x - ax) * 12) % 5 == 0) c.box(x, base + 1, z, x, base + 1 + (int) (c.rnd(x, z, 72) * 3), z, s(Blocks.STONE_BRICK_WALL));
        }
        for (int y = 0; y <= TOWER + 9; y++) {
            int cx = lx + (int) Math.round(y * LEAN);
            double r = y < 3 ? 7.5 : 6.4 - y * 0.05;
            for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) {
                double d = Math.hypot(dx, dz);
                int x = cx + dx, z = lz + dz, w = base + y;
                if (y > TOWER) {                                                                                // gallery, lamp room and cap
                    int k = y - TOWER;
                    if (k == 1) { if (d < 6.2) c.set(x, w, z, s(d > 5 ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE)); }
                    else if (k == 2 && d > 5 && d < 6.2) c.set(x, w, z, s(Blocks.IRON_BARS));
                    else if (k <= 5 && d > 2.7 && d < 3.7) c.set(x, w, z, s((dx + dz) % 3 == 0 ? ModSkyline.BRUSHED_STEEL.get() : Blocks.GLASS));
                    else if (k > 5 && d < 4.6 - (k - 6) * 1.5) c.set(x, w, z, s(RedBlocks.FADED_SHINGLES.get()));
                    continue;
                }
                if (d > r + 0.3) continue;
                boolean wall = d > r - 1.3;
                if (!wall) {
                    double a = Math.atan2(dz, dx) + Math.PI, turn = (y * 0.42) % (Math.PI * 2), off = Math.abs(Math.IEEEremainder(a - turn, Math.PI * 2));   // stairs round the wall
                    c.set(x, w, z, y == 0 ? s(Blocks.SMOOTH_STONE) : off < 0.42 && d > 1.4 ? s(Blocks.STONE_BRICK_SLAB) : d < 1.2 ? s(Blocks.POLISHED_DIORITE) : null);
                    continue;
                }
                boolean window = y > 4 && y % 11 > 7 && Math.abs(dx) < 2 && dz > 0, gone = c.noise(x * 0.18 + y * 0.1, z * 0.18 - y * 0.13, 73) > 0.82 && y > 14;
                c.set(x, w, z, gone ? null : window ? s(Blocks.GLASS) : s((y / 8) % 2 == 0 ? RedBlocks.FADED_PLASTER.get() : c.rnd(x, w, z, 74) < 0.75 ? Blocks.PINK_TERRACOTTA : Blocks.WHITE_TERRACOTTA));
            }
        }
        c.box(lx - 1, base + 1, lz + 5, lx + 1, base + 3, lz + 8, null);
        UndersideWorld.cache(c, lx - 3, base + 1, lz - 2, rank, true);
        keepsake(c, lx + 18, base + 1, lz + 10, 1, Direction.WEST);
    }

    /** A piece of street that came loose: road on top, pipes and earth hanging under it. */
    private void street(RedCanvas c, int[] i, GateRank rank) {
        int cx = i[0], y = i[1], cz = i[2], r = i[3], kind = i[4];
        if (!c.near(cx, cz, r + 5)) return;
        for (int x = Math.max(c.minX, cx - r - 4); x <= Math.min(c.maxX, cx + r + 4); x++) for (int z = Math.max(c.minZ, cz - r - 4); z <= Math.min(c.maxZ, cz + r + 4); z++) {
            double d = Math.hypot(x - cx, z - cz) + c.noise(x * 0.16, z * 0.16, 80 + kind) * 4;
            if (d > r) continue;
            int deep = 2 + (int) ((1 - d / r) * r * 0.7 + c.rnd(x, z, 81) * 2.5);
            int across = z - cz;
            c.set(x, y, z, Math.abs(across) <= 3 ? across == 0 && Math.floorMod(x, 8) < 4 ? ModCity.ASPHALT_LINE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X) : s(ModCity.ASPHALT.get()) : Math.abs(across) <= 5 ? s(ModCity.PAVING_SLABS.get()) : s(Blocks.GRASS_BLOCK));
            for (int k = 1; k <= deep; k++) c.set(x, y - k, z, s(k < 3 ? Blocks.DIRT : c.rnd(x, k, z, 82) < 0.15 ? Blocks.GRAVEL : Blocks.STONE));
            if (c.rnd(x, z, 83) < 0.03) for (int k = deep + 1; k < deep + 3 + c.rnd(x, z, 84) * 7; k++) c.set(x, y - k, z, k > deep + 1 ? s(RedBlocks.HUNG_CABLE.get()) : s(ModSkyline.BRUSHED_STEEL.get()));
            if (Math.abs(across) > 5 && c.rnd(x, z, 85) < 0.4) c.set(x, y + 1, z, s(c.rnd(x, z, 86) < 0.5 ? Blocks.SHORT_GRASS : Blocks.OXEYE_DAISY));
        }
        if (kind == 0) house(c, cx - 4, y, cz - r + 3, 8, 7, 4, 0.5);
        else if (kind == 1) { house(c, cx - 9, y, cz + 6, 9, 7, 5, 0.3); house(c, cx + 2, y, cz - 13, 8, 7, 4, 0.6); }
        else if (kind == 3) tree(c, cx + 3, y, cz + 8, 7, cx);
        for (int k = -r + 4; k < r - 3; k += 10) {
            c.box(cx + k, y + 1, cz + 5, cx + k, y + 6, cz + 5, s(ModCity.LAMP_POLE.get()));
            c.set(cx + k, y + 7, cz + 5, s(Blocks.SEA_LANTERN));
        }
    }

    /** A few keepsakes and lost things in the open fields, so nobody has to know the places. */
    private void sundries(RedCanvas c, GateRank rank) {
        int[][] at = {{64, 150, 3}, {-160, 60, 1}, {-52, -52, 2}, {40, -70, 0}};
        for (int[] p : at) {
            int g = ground(c, p[0], p[1]);
            if (!c.near(p[0], p[1], 4)) continue;
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (Math.abs(x) + Math.abs(z) < 4) c.box(p[0] + x, ground(c, p[0] + x, p[1] + z) + 1, p[1] + z, p[0] + x, g + 3, p[1] + z, null);
            c.set(p[0], g + 1, p[1], s(ModFurniture.WRITING_DESK.get()));
            keepsake(c, p[0], g + 2, p[1], p[2], Direction.SOUTH);
        }
        int cx = CROSSING.getX() + 10, cz = CROSSING.getZ() - 10;
        c.box(cx, 1, cz, cx, 4, cz, s(ModCity.LAMP_POLE.get()));
        c.box(cx - 2, 4, cz, cx + 2, 5, cz, s(Blocks.WHITE_CONCRETE));
        UndersideWorld.cache(c, 160, ground(c, 160, 40) + 1, 40, rank, false);
        UndersideWorld.cache(c, -80, ground(c, -80, -150) + 1, -150, rank, true);
    }
}
