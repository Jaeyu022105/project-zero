package com.projectzero.reach;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.reach.folk.ReachTalk;
import com.projectzero.reach.world.ReachMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Hooks the hidden realms into the game's events, and puts their monsters out. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ReachEvents {
    private ReachEvents() {}

    /** Everything hostile of a realm's own. */
    private static final TagKey<EntityType<?>> UPPER = tag("upper_reach"), UNDER = tag("under_reach");
    private static final int MOST_LAND = 7, MOST_FLOOR = 6, LEVEL_LAND = 100, LEVEL_FLOOR = 106;

    private static TagKey<EntityType<?>> tag(String id) { return TagKey.create(Registries.ENTITY_TYPE, ProjectZero.id(id)); }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) { ReachRules.tick(event.getServer()); }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel l) || l.players().isEmpty()) return;
        long t = l.getGameTime();
        if (t % 40 == 7) ReachPeople.tick(l);
        if (!Realm.anywhere(l)) return;
        if (t % 20 == 3 && l.dimension().equals(Realm.FLOORS)) ReachTowers.tick(l);
        if (t % 50 == 11) for (ServerPlayer p : l.players()) if (!p.isSpectator() && l.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) people(l, p);
    }

    /** One more monster near this player, if there is room and a place. */
    private static void people(ServerLevel l, ServerPlayer p) {
        Realm land = Realm.of(l);
        int cell = land == null ? ReachMap.cell(p.getX(), p.getZ()) : -1;
        if (land == null && (cell < 0 || (cell & 3) == 3)) return;
        boolean above = land == Realm.UPPER || land == null && cell < 4;
        int near = l.getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(72, 40, 72), m -> m.getType().is(above ? UPPER : UNDER)).size();
        if (near >= (land == null ? MOST_FLOOR : MOST_LAND)) return;
        RandomSource r = l.random;
        double a = r.nextDouble() * Math.PI * 2, d = 26 + r.nextDouble() * 24;
        int x = (int) (p.getX() + Math.cos(a) * d), z = (int) (p.getZ() + Math.sin(a) * d);
        if (land != null) {
            ReachMap.Site t = ReachMap.town(land), s = ReachMap.arrival(land);
            if (Math.hypot(x - t.x(), z - t.z()) < 104 || Math.hypot(x - s.x(), z - s.z()) < 34) return;
        } else {
            BlockPos ring = ReachMap.arena(above ? Realm.UPPER : Realm.UNDER, cell & 3);
            if (ReachMap.cell(x, z) != cell || Math.hypot(x - ring.getX(), z - ring.getZ()) < ReachMap.ARENA_R + 6 || Math.abs(x - ReachMap.floorX(above ? Realm.UPPER : Realm.UNDER, cell & 3) - ReachMap.ENTER) < 14) return;
        }
        if (!l.isLoaded(new BlockPos(x, 64, z))) return;
        BlockPos at = ground(l, x, z, p.getBlockY(), above);
        if (at == null) return;
        int roll = r.nextInt(10);
        EntityType<? extends Mob> type = above ? roll < 4 ? ReachContent.PLUMB_WARDEN.get() : roll < 7 ? ReachContent.VIGIL_LION.get() : ReachContent.WATCHWHEEL.get()
                : roll < 4 ? ReachContent.ASHLISTENER.get() : roll < 7 ? ReachContent.CHAINHAUL.get() : ReachContent.CINDERWING.get();
        boolean flies = type == ReachContent.WATCHWHEEL.get() || type == ReachContent.CINDERWING.get();
        Mob m = type.create(l);
        if (m == null) return;
        m.moveTo(x + 0.5, at.getY() + (flies ? 5 : 0), z + 0.5, r.nextFloat() * 360F, 0);
        if (!l.noCollision(m)) return;
        MobScaling.apply(m, GateRank.S, land == null ? LEVEL_FLOOR + (cell & 3) * 2 : LEVEL_LAND + r.nextInt(5));
        l.addFreshEntity(m);
    }

    /** Above, the top of the land; below, the first floor under the player's own height. */
    private static @org.jetbrains.annotations.Nullable BlockPos ground(ServerLevel l, int x, int z, int y, boolean above) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, above ? l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1 : y + 14, z);
        for (int i = 0; i < 44 && p.getY() > 4; i++, p.move(0, -1, 0)) {
            if (l.getBlockState(p).getCollisionShape(l, p).isEmpty() && l.getFluidState(p).isEmpty() && l.getBlockState(p.below()).isFaceSturdy(l, p.below(), net.minecraft.core.Direction.UP)) {
                return Math.abs(p.getY() - y) > 34 ? null : p.immutable();
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) { if (event.player instanceof ServerPlayer p) ReachRules.tickPlayer(p); }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer p && event.getEntity() instanceof Mob m && Realm.anywhere(p.level())) ReachRules.onHurt(p, m, event.getAmount());
    }

    /** Below, what is not given does not heal: small steady healing does nothing, a potion or a spell still does. */
    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && !p.isCreative() && ReachRules.isUnder(p) && event.getAmount() <= Math.max(1.01F, p.getMaxHealth() * 0.02F)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) { ReachRules.forget(p); p.getPersistentData().remove(ReachTravel.FALLING); }
        if (!(event.getSource().getEntity() instanceof ServerPlayer p)) return;
        EntityType<?> t = event.getEntity().getType();
        if (t.is(UPPER)) ReachTalk.onKill(p, Realm.UPPER);
        if (t.is(UNDER)) ReachTalk.onKill(p, Realm.UNDER);
    }

    /** Nobody digs through a floor of the towers or builds round its keeper. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() != null && !event.getPlayer().isCreative() && event.getPlayer().level().dimension().equals(Realm.FLOORS)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && !p.isCreative() && p.level().dimension().equals(Realm.FLOORS)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) { if (event.getEntity() instanceof ServerPlayer p) ReachPacts.apply(p); }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) { if (event.getEntity() instanceof ServerPlayer p) ReachPacts.apply(p); }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) { ReachRules.forget(event.getEntity()); }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        ReachRules.clear();
        ReachTowers.clear();
    }

    @SubscribeEvent
    public static void onCommands(net.minecraftforge.event.RegisterCommandsEvent event) { ReachCommands.register(event.getDispatcher()); }
}
