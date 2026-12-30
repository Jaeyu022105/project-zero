package com.projectzero.association.escort;

import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Someone a hunter is walking to their destination ({@link EscortService}). They keep close behind, hang back from a
 * fight, can be hurt by monsters, and wait where they are when left behind.
 */
public class EscortClientEntity extends TownsfolkEntity {
    private @Nullable UUID hunter;
    private boolean waiting;
    private int leaving = -1;

    public EscortClientEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TownsfolkEntity.createAttributes()
                .add(Attributes.MAX_HEALTH, EscortRules.CLIENT_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, EscortRules.CLIENT_SPEED)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(2, new FollowHunterGoal(this));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    public void hire(ServerPlayer player) {
        hunter = player.getUUID();
    }

    public @Nullable ServerPlayer hunter() {
        return hunter != null && level() instanceof ServerLevel sl && sl.getPlayerByUUID(hunter) instanceof ServerPlayer p ? p : null;
    }

    public boolean isLeaving() {
        return leaving >= 0;
    }

    /** Thanks given, they go their own way: out of the world a few seconds later. */
    public void leave(int ticks) {
        if (leaving < 0) leaving = ticks;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        if (leaving >= 0) {
            getNavigation().stop();
            if (leaving-- == 0) {
                sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.9, getZ(), 12, 0.25, 0.5, 0.25, 0.02);
                discard();
            }
            return;
        }
        if (tickCount % 20 != 0) return;
        if (tickCount - getLastHurtByMobTimestamp() > EscortRules.REST_AFTER_TICKS && getHealth() < getMaxHealth()) heal(EscortRules.REST_HEAL);
        ServerPlayer p = hunter();
        if (p != null && !EscortService.isClientOf(p, this)) leave(20);   // given up, or a new contract
    }

    @Override
    protected boolean feelsHits(DamageSource source) {
        return !(source.getEntity() instanceof Player);
    }

    @Override
    public void die(DamageSource source) {
        ServerPlayer p = hunter();
        super.die(source);
        if (p != null) EscortService.clientDied(p, this);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) DialogueService.open(this, sp);
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    public DialogueView open(ServerPlayer player) {
        boolean mine = player.getUUID().equals(hunter);
        Component line = Component.translatable("dialogue.projectzero.escort." + (!mine ? "other" : waiting ? "waiting"
                : "road_" + Math.floorMod(tickCount / 40, 4)));
        List<DialogueOption> opts = mine && !isLeaving()
                ? List.of(new DialogueOption("wait", Component.translatable("dialogue.projectzero.escort.choice." + (waiting ? "come" : "wait")), OptionKind.ACTION),
                        new DialogueOption("bye", Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE))
                : List.of(new DialogueOption("bye", Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE));
        return new DialogueView(getId(), Component.literal(folkName()), Component.translatable("entity.projectzero.escort_client"), line, opts);
    }

    @Override
    public @Nullable DialogueView choose(ServerPlayer player, String optionId) {
        if (!"wait".equals(optionId) || !player.getUUID().equals(hunter)) return null;
        waiting = !waiting;
        playTimedAnim(NpcAnimId.TALK_NOD, 20);
        return null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hunter != null) tag.putUUID("Hunter", hunter);
        tag.putBoolean("Waiting", waiting);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Hunter")) hunter = tag.getUUID("Hunter");
        waiting = tag.getBoolean("Waiting");
    }

    /** Walks behind the hunter, runs when they are ahead, and never strays further than they can be called back. */
    private static final class FollowHunterGoal extends Goal {
        private final EscortClientEntity me;
        private int repath;

        FollowHunterGoal(EscortClientEntity me) {
            this.me = me;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private @Nullable ServerPlayer near(double atLeast) {
            if (me.waiting || me.isLeaving() || DialogueService.isEntityTalking(me)) return null;
            ServerPlayer p = me.hunter();
            if (p == null || p.isSpectator()) return null;
            double d = p.distanceTo(me);
            return d >= atLeast && d <= EscortRules.LOST ? p : null;
        }

        @Override
        public boolean canUse() {
            return near(EscortRules.FOLLOW_START) != null;
        }

        @Override
        public boolean canContinueToUse() {
            return near(EscortRules.FOLLOW_STOP) != null;
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void stop() {
            me.getNavigation().stop();
        }

        @Override
        public void tick() {
            ServerPlayer p = me.hunter();
            if (p == null) return;
            me.getLookControl().setLookAt(p, 20, 20);
            if (--repath > 0) return;
            repath = 10;
            double d = p.distanceTo(me);
            boolean walking = me.getNavigation().moveTo(p, d > 9 ? 1.45 : 1.1);
            if (!walking && d > EscortRules.CATCH_UP && p.onGround()) {
                BlockPos at = EscortService.standingSpot(p.serverLevel(), p.blockPosition(), 2, 4, me.getRandom());
                if (at != null) me.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            }
        }
    }
}
