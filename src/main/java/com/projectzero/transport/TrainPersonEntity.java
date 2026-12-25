package com.projectzero.transport;

import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.worldgen.town.TownJob;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Someone aboard a train that stands at a platform (DESIGN-DOCUMENT §16f): a passenger in a seat, the conductor or the
 * engine crew. Put in and taken out with the train by {@link TrainCrewLive}, never saved, and without any AI: they stay
 * where the train has them and only turn their head. The client also uses this class for the people it draws in moving
 * trains ({@code TrainCrewRenderer}); those are never added to a level.
 */
public class TrainPersonEntity extends TownsfolkEntity {
    private static final EntityDataAccessor<Long> LOOK = SynchedEntityData.defineId(TrainPersonEntity.class, EntityDataSerializers.LONG);
    private static final int CHAT_LINES = 12;

    private NpcAnimId habit = NpcAnimId.TRAIN_SIT;
    private float headTurn;
    private int gestureLeft;
    private int lineCursor;
    private @Nullable Player watching;
    /** What the passengers and the conductor can say about the ride: "up", "down", "stop" at a station, "ride" on the way. */
    private String line = "";
    private String destName = "";

    public TrainPersonEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LOOK, 0L);
    }

    @Override
    protected void registerGoals() {}

    /** Turns this into {@code m}, wherever it stands. */
    public void become(TrainCrew.Member m) {
        setJob(m.job());
        setVariant((int) Math.floorMod(m.look(), 3L) + (m.modern() ? MODERN_UNIFORM : 0));
        entityData.set(LOOK, m.look());
        nameFolk(m.name());
        habit = m.act().anim;
        headTurn = m.headTurn();
        setSyncedAnim(habit);
        setItemSlot(EquipmentSlot.MAINHAND, m.act().prop());
    }

    void bound(String line, String destName) {
        this.line = line;
        this.destName = destName;
    }

    @Override
    public long skinHash() {
        long l = entityData.get(LOOK);
        return l ^ (l >>> 17);
    }

    /** Puts the person somewhere at once, nothing to interpolate (the client's drawn people, and the first placing). */
    public void stand(double x, double y, double z, float yaw, float head) {
        setPos(x, y, z);
        xo = xOld = x;
        yo = yOld = y;
        zo = zOld = z;
        setYRot(yaw);
        yRotO = yBodyRot = yBodyRotO = yaw;
        yHeadRot = yHeadRotO = yaw + head;
    }

    /** The conductor on the move (server): the client walks them between the places. */
    void walkTo(double x, double y, double z, float yaw, NpcAnimId anim) {
        setPos(x, y, z);
        setYRot(yaw);
        habit = anim;
    }

    // ------------------------------------------------------------------ no AI

    @Override
    public void tick() {
        if (level().isClientSide()) {
            super.tick();
            return;
        }
        // nothing of a mob's tick is needed here, and a full train would cost forty of them
        if (gestureLeft > 0) gestureLeft--;
        else setSyncedAnim(habit);
        if ((tickCount + getId()) % 10 == 0) {
            Player p = level().getNearestPlayer(getX(), getY() + 1, getZ(), habit.trainSeat() ? 3.5 : 6.0, e -> !e.isSpectator());
            // readers and sleepers only look up when spoken to
            boolean busy = habit == NpcAnimId.TRAIN_READ || habit == NpcAnimId.TRAIN_DOZE || habit == NpcAnimId.TRAIN_STOKE;
            boolean talking = com.projectzero.npc.dialogue.DialogueService.isEntityTalking(this);
            watching = talking || !busy && (tickCount / 60 + getId()) % 3 == 0 ? p : null;
        }
        float want = headTurn;
        if (watching != null && watching.isAlive()) {
            double dx = watching.getX() - getX(), dz = watching.getZ() - getZ();
            float rel = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - getYRot());
            if (Math.abs(rel) < 110) want = Mth.clamp(rel, -72, 72);
        }
        float now = Mth.wrapDegrees(yHeadRot - getYRot());
        yHeadRot = getYRot() + now + Mth.clamp(want - now, -9, 9);
        yBodyRot = getYRot();
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                TrainPersonEntity.this.yBodyRot = TrainPersonEntity.this.getYRot();
            }
        };
    }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public boolean isPushable() { return false; }

    /** Someone in a seat is in the way like the seat is; those on their feet let people by in the narrow aisle. */
    @Override
    public boolean canBeCollidedWith() { return isAlive() && syncedAnim().trainSeat(); }

    @Override
    public boolean canBeLeashed() { return false; }

    @Override
    public boolean isForcedAnim() { return false; }

    /** Talking gestures are made standing up; someone in a seat chats sitting down. */
    @Override
    public void playTimedAnim(NpcAnimId anim, int durationTicks) {
        setSyncedAnim(habit.trainSeat() ? NpcAnimId.TRAIN_CHAT : anim);
        gestureLeft = Math.max(1, durationTicks);
    }

    // ------------------------------------------------------------------ talk

    private DialogueView say(Component body) {
        boolean conductor = job() == TownJob.CONDUCTOR;
        return new DialogueView(getId(), Component.literal(folkName()), Component.literal(job().displayName()), body, List.of(
                new DialogueOption("chat", Component.translatable(conductor
                        ? "dialogue.projectzero.train.choice.work" : "dialogue.projectzero.train.choice.chat"), OptionKind.TALK),
                new DialogueOption("where", Component.translatable(conductor
                        ? "dialogue.projectzero.train.choice.which" : "dialogue.projectzero.train.choice.where"), OptionKind.TALK),
                new DialogueOption("bye", Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE)));
    }

    /** Each person starts at their own line, so neighbours don't repeat each other. */
    private Component chat() {
        int i = lineCursor++ + (int) Math.floorMod(entityData.get(LOOK), 97L);
        if (job() == TownJob.CONDUCTOR || job() == TownJob.TRAIN_DRIVER) return Component.translatable(job().ambientLineKey(i));
        return Component.translatable("dialogue.projectzero.train.passenger." + Math.floorMod(i, CHAT_LINES));
    }

    private Component where() {
        String to = destName;
        if (to.isEmpty() && level() instanceof ServerLevel sl && ("up".equals(line) || "down".equals(line))) {
            TrainSavedData.StationRecord s = TrainNetwork.findNearestStation(sl, blockPosition(), TrainRules.STATION_INTERACT_RADIUS * 2.0);
            TrainSavedData.TrainLink link = s == null ? null : "up".equals(line) ? s.upLink() : s.downLink();
            if (link != null) to = link.destTownName();
        }
        String who = job() == TownJob.CONDUCTOR ? "conductor" : job() == TownJob.TRAIN_DRIVER ? "driver" : "passenger";
        if (to.isEmpty()) return Component.translatable("dialogue.projectzero.train." + who + ".where_stop");
        if ("conductor".equals(who) && !"ride".equals(line)) {
            return Component.translatable("dialogue.projectzero.train.conductor.where", to,
                    TrainRules.formatGameClock(TrainRules.nextScheduledDepartureDayTime(level().getDayTime())));
        }
        return Component.translatable("dialogue.projectzero.train." + who + ("conductor".equals(who) ? ".where_ride" : ".where"), to);
    }

    @Override
    public DialogueView open(ServerPlayer player) {
        return say(chat());
    }

    @Override
    public @Nullable DialogueView choose(ServerPlayer player, String optionId) {
        return switch (optionId) {
            case "chat" -> say(chat());
            case "where" -> say(where());
            default -> null;
        };
    }

    /** Someone other than a player is in this seat. */
    static boolean seatTaken(Level level, BlockPos seat) {
        return !level.getEntitiesOfClass(TrainPersonEntity.class, new net.minecraft.world.phys.AABB(seat).deflate(0.2),
                p -> p.syncedAnim().trainSeat()).isEmpty();
    }
}
