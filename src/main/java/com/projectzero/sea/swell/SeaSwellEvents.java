package com.projectzero.sea.swell;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SeaStatePacket;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Runs the sea on the server: the storm that builds and dies, boats and swimmers on the waves, {@code /pz sea}. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SeaSwellEvents {
    private SeaSwellEvents() {}

    /** Set by {@code /pz sea rough}; below 0 the weather decides. */
    private static float forced = -1;
    /** The boats of each level and side; walking all entities for them every tick would cost more than the sea. */
    private static final Map<Level, List<Boat>> BOATS = new WeakHashMap<>();

    /** The game counts how long a player hangs in the air and throws them out as a flyer; a swimmer on a wave isn't one. */
    private static final @Nullable VarHandle IN_AIR = inAir();

    private static @Nullable VarHandle inAir() {
        try {
            return MethodHandles.privateLookupIn(ServerGamePacketListenerImpl.class, MethodHandles.lookup())
                    .findVarHandle(ServerGamePacketListenerImpl.class, "aboveGroundTickCount", int.class);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Sea: swimmers on high waves may be taken for flyers", e);
            return null;
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Boat boat && SeaService.of(event.getLevel()) != null) boats(event.getLevel()).add(boat);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof Boat boat) boats(event.getLevel()).remove(boat);
    }

    private static synchronized List<Boat> boats(Level level) {
        return BOATS.computeIfAbsent(level, l -> new CopyOnWriteArrayList<>());
    }

    /** Both sides: whichever moves a boat also lifts it. */
    public static void carryBoats(Level level, SeaService.Sea sea) {
        for (Boat boat : boats(level)) if (boat.isControlledByLocalInstance()) SeaSwimming.carry(sea, boat);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level)) return;
        SeaService.Sea sea = SeaService.of(level);
        if (sea == null) return;
        float want = forced >= 0 ? forced : Math.max(level.getRainLevel(1F) * 0.45F, level.getThunderLevel(1F));
        boolean stirred = level.getGameTime() < sea.stirredUntil;
        if (stirred) want = Math.max(want, 1F);
        sea.roughBefore = sea.rough;
        float step = (forced >= 0 ? 8F : stirred ? 6F : 1F) / SwellRules.STORM_TICKS;
        sea.rough = sea.rough < want ? Math.min(want, sea.rough + step) : Math.max(want, sea.rough - step);
        sea.swell.set(sea.rough, sea.share, level.getGameTime());
        WhirlService.tick(level, sea);
        if (level.getGameTime() % 10 == 0 && !level.players().isEmpty()) {
            SeaStatePacket packet = new SeaStatePacket(sea.rough);
            for (ServerPlayer p : level.players()) ModNetwork.sendToPlayer(p, packet);
        }
        carryBoats(level, sea);
        for (ServerPlayer p : level.players()) {
            if (!SeaSwimming.swims(p) || SeaSwimming.under(sea, p) <= 0) continue;
            p.resetFallDistance();
            if (IN_AIR != null) IN_AIR.set(p.connection, 0);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) tell(p);
    }

    @SubscribeEvent
    public static void onTravel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) tell(p);
    }

    private static void tell(ServerPlayer p) {
        SeaService.Sea sea = SeaService.of(p.level());
        ModNetwork.sendToPlayer(p, new SeaStatePacket(sea == null ? 0 : sea.rough));
    }

    // ------------------------------------------------------------------ /pz sea

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2))
                .then(Commands.literal("sea").executes(ctx -> report(ctx.getSource()))
                        .then(Commands.literal("auto").executes(ctx -> force(ctx.getSource(), -1)))
                        .then(Commands.literal("whirl").then(Commands.argument("open", FloatArgumentType.floatArg(0, 1))
                                .executes(ctx -> whirl(ctx.getSource(), FloatArgumentType.getFloat(ctx, "open")))))
                        .then(Commands.literal("rough").then(Commands.argument("amount", FloatArgumentType.floatArg(0, 1))
                                .executes(ctx -> force(ctx.getSource(), FloatArgumentType.getFloat(ctx, "amount")))))));
    }

    /** A whirlpool with nothing in it, for ten minutes. */
    private static int whirl(CommandSourceStack src, float open) {
        SeaService.Sea sea = SeaService.of(src.getLevel());
        if (sea == null) return 0;
        Whirl w = sea.swell.whirl;
        Vec3 p = w.shut() ? src.getPosition() : new Vec3(w.x, 0, w.z);
        WhirlService.hold(src.getLevel(), p.x, p.z, open, 0.008F, 1F, 0F, 20 * 600);
        src.sendSuccess(() -> Component.literal("The whirlpool goes to " + open + "."), true);
        return 1;
    }

    private static int force(CommandSourceStack src, float to) {
        forced = to;
        src.sendSuccess(() -> Component.literal(to < 0 ? "The weather moves the sea again." : "The sea goes to " + to + "."), true);
        return 1;
    }

    private static int report(CommandSourceStack src) {
        SeaService.Sea sea = SeaService.of(src.getLevel());
        if (sea == null) {
            src.sendFailure(Component.literal("There is no moving sea here."));
            return 0;
        }
        Vec3 p = src.getPosition();
        src.sendSuccess(() -> Component.literal(String.format(java.util.Locale.ROOT,
                "Sea: rough %.2f, water %.0f deep, open %.2f, surface %.2f (still %.2f)", sea.rough, sea.cover.depth(p.x, p.z),
                sea.cover.open(p.x, p.z), sea.surface(p.x, p.z), sea.cover.still())), false);
        return 1;
    }
}
