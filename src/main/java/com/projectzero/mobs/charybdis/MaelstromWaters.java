package com.projectzero.mobs.charybdis;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.jormungand.SerpentWaters;
import com.projectzero.registry.ModEntities;
import com.projectzero.sea.SeaLeviathanTracker;
import com.projectzero.sea.SeaSites;
import com.projectzero.sea.swell.SeaService;
import com.projectzero.transport.SeaLanes;
import com.projectzero.worldgen.continent.Continent;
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

/** Where Charybdis drinks (DESIGN-DOCUMENT §36o): one deep of the fourth continent's sea, well away from the World Serpent. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MaelstromWaters {
    private MaelstromWaters() {}

    private static final double SPAWN_RANGE = 190, FROM_SERPENT = 900, BERTH = 130;

    private static @Nullable CompletableFuture<BlockPos> site;

    /** The middle of her pit at still water; ZERO when this world's sea has no deep for it. */
    public static synchronized CompletableFuture<BlockPos> site(ServerLevel level) {
        if (site == null) {
            SeaLanes.Ground ground = SeaLanes.ground(level.getChunkSource().randomState());
            long seed = level.getSeed();
            site = SerpentWaters.site(level).thenApplyAsync(serpent -> SeaSites.find(ground, seed, 2.0, MaelstromWaters::bed, 170, serpent, FROM_SERPENT), net.minecraft.Util.backgroundExecutor());
        }
        return site;
    }

    /** How high the sea bed may stand this far from the middle, so that no rock breaks through the wall of the pit. */
    private static double bed(double r) { return r < 30 ? 32 : r <= 70 ? 44 : 58; }

    /** The sea as a skipper sees it, both great beasts given a wide berth. Waits for the sites; not for the server thread. */
    public static SeaLanes.Ground avoided(ServerLevel level, SeaLanes.Ground ground) {
        SeaLanes.Ground most = SerpentWaters.avoided(level, ground);
        CompletableFuture<BlockPos> where = site(level);
        return (x, z) -> SeaSites.shunned(most.at(x, z), x, z, where.join(), BERTH);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) { site = null; }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level) || level.getGameTime() % 40 != 20 || Continent.of(level) != Continent.FOURTH
                || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL || level.players().isEmpty()) return;
        BlockPos p = site(level).getNow(BlockPos.ZERO);
        if (p == BlockPos.ZERO) return;
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().distToCenterSqr(p.getX(), player.getY(), p.getZ()) > SPAWN_RANGE * SPAWN_RANGE) continue;
            if (level.isLoaded(p) && SeaLeviathanTracker.get(level).canSpawnInRegion(level, CharybdisEntity.MOB_KEY, p.getX(), p.getZ())) lay(level, p);
            return;
        }
    }

    private static @Nullable CharybdisEntity lay(ServerLevel level, BlockPos p) {
        CharybdisEntity c = ModEntities.CHARYBDIS.get().create(level);
        if (c == null) return null;
        SeaService.Sea sea = SeaService.of(level);
        c.sleepAt(new BlockPos(p.getX(), sea == null ? p.getY() : Mth.floor(sea.cover.still()), p.getZ()));
        c.setPersistenceRequired();
        SeaLeviathanTracker.get(level).claim(level, CharybdisEntity.MOB_KEY, p.getX(), p.getZ(), c.getUUID());
        level.addFreshEntity(c);
        return c;
    }

    // ------------------------------------------------------------------ /pz charybdis

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2))
                .then(Commands.literal("charybdis")
                        .executes(ctx -> where(ctx.getSource()))
                        .then(Commands.literal("tp").executes(ctx -> go(ctx.getSource())))
                        .then(Commands.literal("here").executes(ctx -> lay(ctx.getSource().getLevel(), BlockPos.containing(ctx.getSource().getPosition())) == null ? 0 : 1))));
    }

    private static int where(CommandSourceStack src) {
        ServerLevel level = src.getServer().getLevel(Continent.FOURTH.dimension());
        site(level).thenAccept(p -> src.getServer().execute(() -> src.sendSuccess(() -> Component.literal(p == BlockPos.ZERO
                ? "This world's sea has no deep for her." : "She drinks at " + p.getX() + " " + p.getZ() + " on the fourth continent."), false)));
        return 1;
    }

    private static int go(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = src.getServer().getLevel(Continent.FOURTH.dimension());
        site(level).thenAccept(p -> src.getServer().execute(() -> {
            if (p != BlockPos.ZERO) player.teleportTo(level, p.getX() + 0.5, 64, p.getZ() + 85.5, 180, 0);
        }));
        return 1;
    }
}
