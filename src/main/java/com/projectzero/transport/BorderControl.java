package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.economy.WalletService;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.npc.schedule.NpcFooting;
import com.projectzero.npc.schedule.NpcPlaces;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModSkyline;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.civ.building.Airport;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.town.TownJob;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The airport's staff (DESIGN-DOCUMENT §16f, owner 2026-12-30): a clerk at the check-in counter below sells boarding passes,
 * and a border officer at the mouth of the boarding bridge looks at them. Whoever walks onto the bridge or into the plane
 * without one is stopped ({@link TicketStop}). Passengers coming off a plane are never asked. The two are placed when a
 * player first comes near, so airports built before them get them too. A small airstrip has no staff: there the fare is
 * taken in the plane, as before.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BorderControl {
    private BorderControl() {}

    private static final String TAG_PASS = "pz_boarding_pass";
    private static final int NEAR = 64, FLOOR = Airliner.FLOOR + 1, SPEAK_AGAIN = 20 * 20;
    /** The mouth of the bridge and the officer's post beside it, on the lot (see {@link Airport}). */
    private static final int GATE_X = Airport.PLANE_X + Airliner.DOOR_X0, WALL_Z = 13;
    private static final int[] OFFICER = {GATE_X + 3, FLOOR, WALL_Z - 2}, CLERK = {Airport.PLANE_X + 7, 1, 8};

    /** Players seen on the lounge side, and at which airport: only they can slip past. */
    private static final Map<UUID, String> CAME_IN = new HashMap<>();
    private static final Map<UUID, Long> SPOKEN = new HashMap<>();

    // ------------------------------------------------------------------ places

    /** On the bridge or in the plane. */
    private static boolean airside(TrainStationLayout.LotGeom lot, BlockPos feet) {
        int[] l = lot.toLocal(feet);
        if (l[1] < FLOOR || l[1] > FLOOR + 3) return false;
        int x = l[0] - Airport.PLANE_X, z = l[2] - Airport.PLANE_Z;
        boolean bridge = l[2] > WALL_Z && z <= Airliner.DOOR_Z && (x == Airliner.DOOR_X0 || x == Airliner.DOOR_X1);
        return bridge || Math.abs(z) <= 2 && Math.abs(x) <= 15;
    }

    private static @Nullable TownsfolkEntity find(ServerLevel level, AirportSavedData.Airport a, TownJob job, int[] post) {
        for (TownsfolkEntity e : level.getEntitiesOfClass(TownsfolkEntity.class, new AABB(a.lot().toWorld(post[0], post[1], post[2])).inflate(48.0),
                e -> e.isAlive() && e.job() == job)) return e;
        return null;
    }

    static @Nullable TownsfolkEntity officer(ServerLevel level, AirportSavedData.Airport a) {
        return a.strip() ? null : find(level, a, TownJob.BORDER_OFFICER, OFFICER);
    }

    // ------------------------------------------------------------------ boarding passes

    static void givePass(ServerPlayer player, AirportSavedData.Airport a) {
        CompoundTag t = new CompoundTag();
        t.putString("Airport", a.townId());
        t.putUUID("Holder", player.getUUID());
        CompoundTag root = new CompoundTag();
        root.put(TAG_PASS, t);
        ItemStack pass = new ItemStack(Items.PAPER);
        pass.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        pass.set(DataComponents.CUSTOM_NAME, Component.translatable("item.projectzero.boarding_pass", a.townName()));
        pass.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        pass.set(DataComponents.MAX_STACK_SIZE, 1);
        pass.set(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("item.projectzero.boarding_pass.use"),
                Component.translatable("item.projectzero.boarding_pass.holder", player.getGameProfile().getName()))));
        if (!player.getInventory().add(pass)) player.drop(pass, false);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.9F, 1.1F);
        SystemNotices.system(player, NoticeType.ITEM, Component.translatable("notice.projectzero.flight.pass_bought", a.townName()));
    }

    /** The player's own pass for this airport, or an empty stack. */
    private static ItemStack pass(ServerPlayer player, AirportSavedData.Airport a) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            CustomData cd = s.is(Items.PAPER) ? s.get(DataComponents.CUSTOM_DATA) : null;
            if (cd == null) continue;
            CompoundTag t = cd.copyTag().getCompound(TAG_PASS);
            if (t.hasUUID("Holder") && t.getUUID("Holder").equals(player.getUUID()) && t.getString("Airport").equals(a.townId())) return s;
        }
        return ItemStack.EMPTY;
    }

    static boolean hasPass(ServerPlayer player, AirportSavedData.Airport a) {
        return !pass(player, a).isEmpty();
    }

    /** Takes the pass at take-off; false when the player had none. */
    static boolean usePass(ServerPlayer player, AirportSavedData.Airport a) {
        ItemStack s = pass(player, a);
        if (s.isEmpty()) return false;
        s.shrink(1);
        return true;
    }

    // ------------------------------------------------------------------ the watch

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level) || level.getGameTime() % 10 != 5 || level.players().isEmpty()) return;
        if (!Continent.isContinent(level)) return;
        for (AirportSavedData.Airport a : AirportSavedData.get(level).all()) {
            if (a.strip()) continue;
            BlockPos gate = a.lot().toWorld(GATE_X, FLOOR, WALL_Z);
            boolean staffed = false;
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(gate.getX(), gate.getY(), gate.getZ()) > NEAR * NEAR) {
                    CAME_IN.remove(p.getUUID(), a.townId());
                    continue;
                }
                if (!staffed) {
                    staffed = true;
                    if (level.getGameTime() % 100 == 5) staff(level, a);
                }
                watch(level, a, p, gate);
            }
        }
    }

    private static void watch(ServerLevel level, AirportSavedData.Airport a, ServerPlayer p, BlockPos gate) {
        if (p.isSpectator() || p.isCreative() || TicketStop.stopping(p)) return;
        BlockPos feet = p.blockPosition();
        if (!airside(a.lot(), feet)) {
            CAME_IN.put(p.getUUID(), a.townId());
            if (feet.distSqr(gate) <= 25 && Math.abs(feet.getY() - gate.getY()) <= 1) greet(level, a, p);
            return;
        }
        // Seated passengers were looked at when they sat down; one not seen in the lounge came off a plane.
        if (p.isPassenger() || !a.townId().equals(CAME_IN.get(p.getUUID())) || hasPass(p, a)) return;
        if (officer(level, a) != null) TicketStop.start(p, new Gate(level, a));
    }

    /** At the desk: the officer asks for the pass, or stamps it. */
    private static void greet(ServerLevel level, AirportSavedData.Airport a, ServerPlayer p) {
        long now = level.getGameTime();
        if (SPOKEN.getOrDefault(p.getUUID(), 0L) > now) return;
        TownsfolkEntity o = officer(level, a);
        if (o == null || TicketStop.onDuty(o) || DialogueService.isEntityTalking(o) || !o.hasLineOfSight(p)) return;
        SPOKEN.put(p.getUUID(), now + SPEAK_AGAIN);
        o.getLookControl().setLookAt(p, 40.0F, 30.0F);
        boolean ok = hasPass(p, a);
        (ok ? StaffGestures.STAMP : StaffGestures.ASK_TICKET).play(o);
        if (ok) level.playSound(null, o.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.NEUTRAL, 0.7F, 1.1F);
        TicketStop.speak(p, o, Component.translatable("dialogue.projectzero.border." + (ok ? "stamp" : "papers"), a.townName()));
    }

    /** Somebody sits down in the plane: true when the officer has been called instead. */
    static boolean refuseSeat(ServerPlayer player, ServerLevel level, AirportSavedData.Airport a) {
        if (player.isCreative() || hasPass(player, a) || officer(level, a) == null) return false;
        CAME_IN.put(player.getUUID(), a.townId());
        TicketStop.start(player, new Gate(level, a));
        return true;
    }

    // ------------------------------------------------------------------ placing the staff

    private static void staff(ServerLevel level, AirportSavedData.Airport a) {
        place(level, a, TownJob.BORDER_OFFICER, OFFICER, Direction.WEST);
        place(level, a, TownJob.CHECK_IN_CLERK, CLERK, Direction.NORTH);
    }

    private static void place(ServerLevel level, AirportSavedData.Airport a, TownJob job, int[] post, Direction look) {
        BlockPos at = a.lot().toWorld(post[0], post[1], post[2]);
        // Their chunk and the ones round it must have their people loaded, or a second officer would join the first.
        for (int dx = -48; dx <= 48; dx += 16) for (int dz = -48; dz <= 48; dz += 16) {
            if (!level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(at.offset(dx, 0, dz)))) return;
        }
        if (!level.isPositionEntityTicking(at) || find(level, a, job, post) != null) return;
        BlockPos free = NpcFooting.nearestStandable(level, at, 3);
        if (free == null) return;       // the terminal is not built yet
        TownsfolkEntity npc = ModEntities.TOWNSFOLK.get().create(level);
        if (npc == null) return;
        float yaw = a.lot().worldDir(look).toYRot();
        npc.moveTo(free.getX() + 0.5, free.getY(), free.getZ() + 0.5, yaw, 0.0F);
        boolean modern = level.getBlockState(a.lot().toWorld(GATE_X - 1, Airliner.FLOOR, WALL_Z + 1)).is(ModSkyline.BRUSHED_STEEL.get());
        npc.setVariant(level.random.nextInt(3) + (modern ? TownsfolkEntity.MODERN_UNIFORM : 0));
        npc.assignJobAndPlaces(job, new NpcPlaces(a.townId(), null, free, null, null, null, yaw));
        level.addFreshEntity(npc);
    }

    // ------------------------------------------------------------------ talking to them

    /** A player speaks to the clerk or the officer. */
    public static void onInteract(ServerPlayer player, TownsfolkEntity npc) {
        ServerLevel level = player.serverLevel();
        AirportSavedData.Airport a = AirportSavedData.get(level).byTown(npc.npcPlaces().townId());
        if (a == null || TicketStop.onDuty(npc)) return;
        DialogueService.openWithSpeaker(npc, new Desk(npc, new Gate(level, a)), player);
    }

    private record Desk(TownsfolkEntity npc, Gate gate) implements DialogueSpeaker {
        @Override
        public DialogueView open(ServerPlayer p) {
            boolean clerk = npc.job() == TownJob.CHECK_IN_CLERK;
            Component refusal = FlightService.mayNotFly(p, gate.level(), gate.airport());
            String line = clerk ? "clerk" : "officer";
            if (hasPass(p, gate.airport())) return view(p, Component.translatable("dialogue.projectzero.border." + line + "_ready", gate.place()));
            return view(p, refusal != null ? refusal : Component.translatable("dialogue.projectzero.border." + line, gate.place(), FlightService.FARE));
        }

        @Override
        public @Nullable DialogueView choose(ServerPlayer p, String id) {
            if ("where".equals(id)) return view(p, Component.translatable("dialogue.projectzero.border.where"));
            for (Checkpoint.Offer o : gate.offers(p)) {
                if (!o.id().equals(id) || hasPass(p, gate.airport())) continue;
                if (!WalletService.charge(p, o.price())) return view(p, Component.translatable("dialogue.projectzero.train.not_enough_marks", o.price()));
                gate.give(p, id);
                StaffGestures.STAMP.play(npc);
                return view(p, Component.translatable("dialogue.projectzero.border.sold"));
            }
            return null;
        }

        private DialogueView view(ServerPlayer p, Component line) {
            List<DialogueOption> l = new ArrayList<>();
            if (!hasPass(p, gate.airport())) for (Checkpoint.Offer o : gate.offers(p)) {
                l.add(new DialogueOption(o.id(), Component.translatable("dialogue.projectzero.stop.option.buy", o.label(), o.price()), OptionKind.TRADE));
            }
            l.add(new DialogueOption("where", Component.translatable("dialogue.projectzero.border.option.where"), OptionKind.TALK));
            l.add(new DialogueOption("bye", Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE));
            return new DialogueView(npc.getId(), Component.literal(npc.folkName()), Component.literal(npc.job().displayName()), line, l);
        }
    }

    /** The officer's gate as a {@link Checkpoint}. */
    private record Gate(ServerLevel level, AirportSavedData.Airport airport) implements Checkpoint {
        @Override
        public String lines() {
            return "border";
        }

        @Override
        public String place() {
            return airport.townName();
        }

        @Override
        public @Nullable TownsfolkEntity staff() {
            return officer(level, airport);
        }

        @Override
        public boolean inside(ServerPlayer p) {
            return airside(airport.lot(), p.blockPosition());
        }

        @Override
        public boolean cleared(ServerPlayer p) {
            return hasPass(p, airport);
        }

        @Override
        public BlockPos outside() {
            return airport.lot().toWorld(GATE_X, FLOOR, WALL_Z - 4);
        }

        @Override
        public String outsideName() {
            return "The lounge";
        }

        @Override
        public float outsideYaw() {
            return airport.lot().worldDir(Direction.NORTH).toYRot();
        }

        /** In the plane: by the front door and along the aisle, not over the seats. */
        @Override
        public Vec3 way(TownsfolkEntity staff, ServerPlayer p) {
            int[] s = cabin(staff.blockPosition()), to = cabin(p.blockPosition());
            if (s != null && s[1] != 0 && s[0] < Airliner.DOOR_X0) return aisle(s[0]);
            if (to == null) return s != null && s[0] < Airliner.DOOR_X0 ? aisle(Airliner.DOOR_X0) : p.position();
            return aisle(s == null || s[1] != 0 ? Airliner.DOOR_X0 : to[0]);
        }

        @Override
        public @Nullable Vec3 homeward(TownsfolkEntity staff) {
            int[] s = cabin(staff.blockPosition());
            if (s == null) return null;
            if (s[0] < Airliner.DOOR_X0) return aisle(s[1] != 0 ? s[0] : Airliner.DOOR_X0);
            return Vec3.atBottomCenterOf(airport.lot().toWorld(GATE_X, FLOOR, WALL_Z + 2));
        }

        /** Position along and across the cabin (0 is the aisle), or null outside it. */
        private int @Nullable [] cabin(BlockPos feet) {
            int[] l = airport.lot().toLocal(feet);
            int x = l[0] - Airport.PLANE_X, z = l[2] - Airport.PLANE_Z;
            return l[1] >= FLOOR && l[1] <= FLOOR + 2 && Math.abs(z) <= 2 && Math.abs(x) <= 15 ? new int[]{x, z} : null;
        }

        private Vec3 aisle(int x) {
            return Vec3.atBottomCenterOf(airport.lot().toWorld(Airport.PLANE_X + x, FLOOR, Airport.PLANE_Z));
        }

        @Override
        public List<Offer> offers(ServerPlayer p) {
            if (FlightService.mayNotFly(p, level, airport) != null) return List.of();
            return List.of(new Offer("pass", Component.translatable("dialogue.projectzero.border.pass"), FlightService.FARE));
        }

        @Override
        public void give(ServerPlayer p, String offerId) {
            givePass(p, airport);
        }
    }

    // ------------------------------------------------------------------ housekeeping

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CAME_IN.remove(event.getEntity().getUUID());
        SPOKEN.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        CAME_IN.clear();
        SPOKEN.clear();
    }
}
