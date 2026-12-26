package com.projectzero.mobs.jormungand;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModEntities;
import com.projectzero.sea.SeaLeviathanTracker;
import com.projectzero.sea.swell.SeaService;
import com.projectzero.transport.SeaLanes;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

/**
 * Where Jormungand sleeps (DESIGN-DOCUMENT §36n): one ring of deep open sea in the fourth continent, always the same one
 * for a seed, found from the land's own formula. It is put there when somebody comes near and none lives there now.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SerpentWaters {
    private SerpentWaters() {}

    private static final double NEAREST = 1600, FARTHEST = 9000;
    /** No land and no shoal this near the middle of the ring; no island this near. */
    private static final int CLEAR = 70, OFFING = 170;
    private static final double SPAWN_RANGE = 190;

    private static @Nullable CompletableFuture<BlockPos> site;

    /** The middle of its ring at still water; ZERO when this world's sea has no such place. */
    public static synchronized CompletableFuture<BlockPos> site(ServerLevel level) {
        if (site == null) {
            SeaLanes.Ground ground = SeaLanes.ground(level.getChunkSource().randomState());
            long seed = level.getSeed();
            site = CompletableFuture.supplyAsync(() -> find(ground, seed), Util.backgroundExecutor());
        }
        return site;
    }

    private static BlockPos find(SeaLanes.Ground ground, long seed) {
        double turn = (Mth.murmurHash3Mixer((int) (seed ^ seed >>> 32)) & 0xFFFF) / 65536.0 * Math.PI * 2;
        for (int i = 0; i < 900; i++) {
            double r = Mth.lerp(i / 900.0, NEAREST, FARTHEST), a = turn + i * 2.399963;
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            if (open(ground, x, z)) return new BlockPos(x, 62, z);
        }
        return BlockPos.ZERO;
    }

    private static boolean open(SeaLanes.Ground ground, int x, int z) {
        if (ground.at(x, z) > 34) return false;
        for (int r = CLEAR / 2; r <= OFFING; r += r < CLEAR ? CLEAR / 2 : 50) {
            for (int k = 0; k < 12; k++) {
                double a = k * Math.PI / 6;
                if (ground.at(x + (int) (Math.cos(a) * r), z + (int) (Math.sin(a) * r)) > (r <= CLEAR ? 40 : 58)) return false;
            }
        }
        return true;
    }

    /** The sea as a skipper sees it: nobody lays a course over those islets. Waits for the site; not for the server thread. */
    public static SeaLanes.Ground avoided(ServerLevel level, SeaLanes.Ground ground) {
        CompletableFuture<BlockPos> where = site(level);
        return (x, z) -> {
            BlockPos p = where.join();
            double h = ground.at(x, z);
            return p != BlockPos.ZERO && Mth.square((double) x - p.getX()) + Mth.square((double) z - p.getZ()) < 110 * 110 ? Math.max(h, 70) : h;
        };
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        site = null;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level) || level.getGameTime() % 40 != 0 || Continent.of(level) != Continent.FOURTH
                || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        if (level.players().isEmpty()) return;
        BlockPos p = site(level).getNow(BlockPos.ZERO);
        if (p == BlockPos.ZERO) return;
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().distToCenterSqr(p.getX(), player.getY(), p.getZ()) > SPAWN_RANGE * SPAWN_RANGE) continue;
            if (level.isLoaded(p)) settle(level, p);
            return;
        }
    }

    private static void settle(ServerLevel level, BlockPos p) {
        SeaLeviathanTracker tracker = SeaLeviathanTracker.get(level);
        if (!tracker.canSpawnInRegion(level, JormungandEntity.MOB_KEY, p.getX(), p.getZ())) return;
        lay(level, p);
    }

    private static @Nullable JormungandEntity lay(ServerLevel level, BlockPos p) {
        JormungandEntity serpent = ModEntities.JORMUNGAND.get().create(level);
        if (serpent == null) return null;
        SeaService.Sea sea = SeaService.of(level);
        serpent.sleepAt(new BlockPos(p.getX(), sea == null ? p.getY() : Mth.floor(sea.cover.still()), p.getZ()));
        serpent.setPersistenceRequired();
        SeaLeviathanTracker.get(level).claim(level, JormungandEntity.MOB_KEY, p.getX(), p.getZ(), serpent.getUUID());
        level.addFreshEntity(serpent);
        return serpent;
    }

    // ------------------------------------------------------------------ /pz serpent

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2))
                .then(Commands.literal("serpent")
                        .executes(ctx -> where(ctx.getSource()))
                        .then(Commands.literal("tp").executes(ctx -> go(ctx.getSource())))
                        .then(Commands.literal("here").executes(ctx -> here(ctx.getSource())))));
    }

    private static int where(CommandSourceStack src) {
        ServerLevel level = src.getServer().getLevel(Continent.FOURTH.dimension());
        site(level).thenAccept(p -> src.getServer().execute(() -> src.sendSuccess(() -> Component.literal(p == BlockPos.ZERO
                ? "This world's sea has no place for it." : "It sleeps at " + p.getX() + " " + p.getZ() + " on the fourth continent."), false)));
        return 1;
    }

    private static int go(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = src.getServer().getLevel(Continent.FOURTH.dimension());
        site(level).thenAccept(p -> src.getServer().execute(() -> {
            if (p != BlockPos.ZERO) player.teleportTo(level, p.getX() + 0.5, 64, p.getZ() + 75.5, 180, 0);
        }));
        return 1;
    }

    /** Lays another one round the player, to fight at once. */
    private static int here(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        return lay(player.serverLevel(), BlockPos.containing(src.getPosition())) == null ? 0 : 1;
    }
}
