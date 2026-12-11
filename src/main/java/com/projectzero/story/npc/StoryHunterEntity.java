package com.projectzero.story.npc;

import com.projectzero.gates.GateService;
import com.projectzero.gates.hidden.HiddenDungeonSavedData;
import com.projectzero.gates.hidden.rules.LowArchRoom;
import com.projectzero.gates.hidden.rules.StillWaterRoom;
import com.projectzero.gates.hidden.rules.TurnedFacesRoom;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.story.StoryService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Named NPC party members for Act II ("The Hidden Test") and the Kneeling Court (DESIGN-DOCUMENT.md §24b).
 *
 * <ul>
 *   <li><b>Corwin Hale</b> — party leader, D rank, steady and kind to newcomers</li>
 *   <li><b>Tamsin Reed</b> — healer, nervous, talks too much (fate: {@code saved_tamsin})</li>
 *   <li><b>Garrick Doyle</b> — brawler, mocks the player as dead weight (fate: {@code saved_garrick})</li>
 *   <li><b>Wren Talley</b> — archer, quiet, youngest (stays to fight beside the player if judged)</li>
 * </ul>
 */
public class StoryHunterEntity extends PathfinderMob implements DialogueSpeaker, com.projectzero.npc.anim.AnimatedNpc {
    public enum Role {
        CORWIN("story_corwin", "Corwin Hale", "D-Rank Party Leader", 0),
        TAMSIN("story_tamsin", "Tamsin Reed", "Party Healer", 1),
        GARRICK("story_garrick", "Garrick Doyle", "Vanguard Brawler", 2),
        WREN("story_wren", "Wren Talley", "Scout Archer", 3);

        public final String storyId;
        public final String displayName;
        public final String title;
        public final int skinIndex;

        Role(String storyId, String displayName, String title, int skinIndex) {
            this.storyId = storyId;
            this.displayName = displayName;
            this.title = title;
            this.skinIndex = skinIndex;
        }

        public static Role byOrdinal(int ord) {
            Role[] vals = values();
            return ord >= 0 && ord < vals.length ? vals[ord] : CORWIN;
        }
    }

    public enum Mode {
        LOUNGE,
        GATE_PARTY,
        LEAVING_COURT,
        TRIAL_ALLY,
        SHED_MESSENGER,
        TOWN_SURVIVOR
    }

    private static final EntityDataAccessor<Integer> DATA_ROLE =
            SynchedEntityData.defineId(StoryHunterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIM_ID =
            SynchedEntityData.defineId(StoryHunterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIM_START =
            SynchedEntityData.defineId(StoryHunterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_MOMENT_ID =
            SynchedEntityData.defineId(StoryHunterEntity.class, EntityDataSerializers.STRING);

    private Mode mode = Mode.LOUNGE;
    private @Nullable UUID ownerUuid;
    private int dungeonSlot = -1;
    private int attackCooldown = 0;

    // Scripted Kneeling Court fate state (Tamsin in Turned Faces, Garrick in Still Water)
    private boolean fateStarted = false;
    private boolean fateResolved = false;
    private int fateTicks = 0;
    private double sentinelWallX = 0.0;

    public StoryHunterEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        if (this.getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 28.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 2.5)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.35);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ROLE, Role.CORWIN.ordinal());
        builder.define(DATA_ANIM_ID, 0);
        builder.define(DATA_ANIM_START, 0);
        builder.define(DATA_MOMENT_ID, "");
    }

    public Role role() {
        return Role.byOrdinal(this.entityData.get(DATA_ROLE));
    }

    public Mode mode() {
        return mode;
    }

    public @Nullable UUID ownerUuid() {
        return ownerUuid;
    }

    public int dungeonSlot() {
        return dungeonSlot;
    }

    /** True while Tamsin is panicking across the Hall of Turned Faces so statues lock onto her. */
    public boolean isPanickingTamsin() {
        return role() == Role.TAMSIN && mode == Mode.GATE_PARTY && fateStarted && !fateResolved && this.isAlive();
    }

    public void configure(Role role, Mode mode, @Nullable UUID ownerUuid, int dungeonSlot) {
        this.entityData.set(DATA_ROLE, role.ordinal());
        this.mode = mode;
        this.ownerUuid = ownerUuid;
        this.dungeonSlot = dungeonSlot;
        this.setCustomName(Component.literal(role.displayName));
        this.setCustomNameVisible(true);
        if (role == Role.WREN) {
            this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
        } else if (role == Role.CORWIN) {
            this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        } else if (role == Role.GARRICK) {
            this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        } else {
            this.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    public void setMode(Mode nextMode) {
        this.mode = nextMode;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(3, new com.projectzero.npc.moments.NpcMomentGoal<>(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ---- AnimatedNpc ----

    @Override
    public com.projectzero.npc.anim.NpcAnimId syncedAnim() {
        return com.projectzero.npc.anim.NpcAnimId.byOrdinal(this.entityData.get(DATA_ANIM_ID));
    }

    @Override
    public int syncedAnimStartTick() { return this.entityData.get(DATA_ANIM_START); }

    @Override
    public String syncedMomentId() { return this.entityData.get(DATA_MOMENT_ID); }

    @Override
    public void setSyncedAnim(com.projectzero.npc.anim.NpcAnimId anim) {
        int ord = anim != null ? anim.ordinal() : 0;
        if (this.entityData.get(DATA_ANIM_ID) != ord) {
            this.entityData.set(DATA_ANIM_ID, ord);
            this.entityData.set(DATA_ANIM_START, this.tickCount);
        }
    }

    @Override
    public void playTimedAnim(com.projectzero.npc.anim.NpcAnimId anim, int durationTicks) {
        this.entityData.set(DATA_ANIM_ID, anim != null ? anim.ordinal() : 0);
        this.entityData.set(DATA_ANIM_START, this.tickCount);
        com.projectzero.npc.anim.NpcAnimController.trackerOf(this.getUUID()).timedRemaining = Math.max(1, durationTicks);
    }

    @Override
    public void setSyncedMoment(String momentId, com.projectzero.npc.anim.NpcAnimId phase, float facingYaw) {
        this.entityData.set(DATA_MOMENT_ID, momentId != null ? momentId : "");
        this.entityData.set(DATA_ANIM_ID, phase != null ? phase.ordinal() : 0);
        this.entityData.set(DATA_ANIM_START, this.tickCount);
    }

    @Override
    public com.projectzero.npc.anim.NpcWalkStyle walkStyle() { return com.projectzero.npc.anim.NpcWalkStyle.BRISK; }

    @Override
    public String npcRoleTag() { return "hunter"; }

    @Override
    public boolean canStartLifeMoment() {
        return mode == Mode.LOUNGE || mode == Mode.TOWN_SURVIVOR;
    }

    @Override
    public boolean isForcedAnim() {
        return com.projectzero.npc.anim.NpcAnimController.trackerOf(this.getUUID()).forcedRemaining > 0;
    }

    @Override
    public void forceDebugAnim(com.projectzero.npc.anim.NpcAnimId anim, int ticks) {
        var tr = com.projectzero.npc.anim.NpcAnimController.trackerOf(this.getUUID());
        tr.forcedRemaining = Math.max(0, ticks);
        this.entityData.set(DATA_MOMENT_ID, "");
        this.entityData.set(DATA_ANIM_ID, anim != null ? anim.ordinal() : 0);
        this.entityData.set(DATA_ANIM_START, this.tickCount);
    }

    @Override
    public void queueForcedMoment(@Nullable String momentId) {
        com.projectzero.npc.anim.NpcAnimController.trackerOf(this.getUUID()).pendingForcedMoment = momentId;
    }

    @Override
    public @Nullable String pollForcedMoment() {
        var tr = com.projectzero.npc.anim.NpcAnimController.trackerOf(this.getUUID());
        String m = tr.pendingForcedMoment;
        tr.pendingForcedMoment = null;
        return m;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!this.level().isClientSide() && player instanceof ServerPlayer sp) {
            DialogueService.open(this, sp);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        // Unkillable in town lounge, as shed messenger, or by players.
        if (mode == Mode.LOUNGE || mode == Mode.SHED_MESSENGER || mode == Mode.TOWN_SURVIVOR) {
            return false;
        }
        if (source.getEntity() instanceof Player) {
            return false;
        }
        // During normal gate chambers (before Kneeling Court fates), keep party members alive at >= 6 HP.
        boolean inHidden = this.level().dimension().equals(GateService.DUNGEON)
                && this.level() instanceof ServerLevel sLevel
                && HiddenDungeonSavedData.get(sLevel).findContaining(this.blockPosition()) != null;
        if (!inHidden && this.getHealth() - amount < 6.0F) {
            this.setHealth(6.0F);
            return false;
        }
        // Only Tamsin (Turned Faces) and Garrick (Still Water) can die to their scripted fates; Corwin & Wren survive.
        if (role() == Role.CORWIN || role() == Role.WREN) {
            if (this.getHealth() - amount < 6.0F) {
                this.setHealth(6.0F);
                return false;
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel sLevel)) return;

        if (attackCooldown > 0) attackCooldown--;
        com.projectzero.npc.anim.NpcAnimController.serverTick(this);

        if (mode == Mode.LEAVING_COURT) {
            tickLeavingCourt(sLevel);
            return;
        }
        if (mode == Mode.GATE_PARTY || mode == Mode.TRIAL_ALLY) {
            tickGateParty(sLevel);
        }
    }

    private void tickLeavingCourt(ServerLevel level) {
        HiddenDungeonSavedData.HiddenSection section = HiddenDungeonSavedData.get(level).get(dungeonSlot);
        if (section == null) {
            this.discard();
            return;
        }
        BlockPos exitDoor = new BlockPos(section.trialMax.getX() + 1, section.trialMin.getY() + 1, section.trialMin.getZ() + 4);
        this.getNavigation().moveTo(exitDoor.getX() + 0.5, exitDoor.getY(), exitDoor.getZ() + 0.5, 1.15);
        if (this.blockPosition().distSqr(exitDoor) <= 9.0 || this.tickCount > 20 * 60 * 5) {
            this.discard();
        }
    }

    private void tickGateParty(ServerLevel level) {
        if (!level.dimension().equals(GateService.DUNGEON)) return;
        ServerPlayer owner = ownerUuid != null ? level.getServer().getPlayerList().getPlayer(ownerUuid) : null;
        if (owner == null || owner.serverLevel() != level) return;

        HiddenDungeonSavedData.HiddenSection section = HiddenDungeonSavedData.get(level).get(dungeonSlot);
        boolean insideHidden = section != null && section.isInsideHiddenSection(this.blockPosition());

        if (insideHidden && section != null) {
            // Check scripted room behavior & fates inside the Kneeling Court.
            for (HiddenDungeonSavedData.RoomInstance room : section.rooms) {
                if (room.bounds().inflate(1.0).contains(this.position())) {
                    if (TurnedFacesRoom.ID.equals(room.ruleId) && role() == Role.TAMSIN && mode == Mode.GATE_PARTY) {
                        tickTamsinFate(level, owner, room);
                        return;
                    }
                    if (StillWaterRoom.ID.equals(room.ruleId) && role() == Role.GARRICK && mode == Mode.GATE_PARTY) {
                        tickGarrickFate(level, owner, room);
                        return;
                    }
                    if (LowArchRoom.ID.equals(room.ruleId)) {
                        this.setPose(Pose.CROUCHING);
                    } else {
                        this.setPose(Pose.STANDING);
                    }
                }
            }
        } else {
            this.setPose(Pose.STANDING);
        }

        // Weakly assist against nearby gate monsters or trial Warden (never solo-killing bosses).
        if (mode == Mode.TRIAL_ALLY || !insideHidden) {
            Monster target = findNearbyHostile(level);
            if (target != null && attackCooldown <= 0) {
                if (role() == Role.WREN && this.distanceTo(target) <= 18.0) {
                    attackCooldown = 36;
                    playTimedAnim(com.projectzero.npc.anim.NpcAnimId.COMBAT_ATTACK_BOW, 22);
                    Arrow arrow = new Arrow(level, this, new ItemStack(Items.ARROW), null);
                    Vec3 aim = target.getEyePosition().subtract(this.getEyePosition());
                    arrow.setBaseDamage(1.5);
                    arrow.shoot(aim.x, aim.y + 0.2, aim.z, 1.55F, 4.0F);
                    level.addFreshEntity(arrow);
                    this.playSound(SoundEvents.ARROW_SHOOT, 0.8F, 1.1F);
                } else if (this.distanceTo(target) <= 2.6) {
                    attackCooldown = 28;
                    this.swing(InteractionHand.MAIN_HAND);
                    playTimedAnim(role() == Role.GARRICK
                            ? com.projectzero.npc.anim.NpcAnimId.COMBAT_ATTACK_FIST
                            : com.projectzero.npc.anim.NpcAnimId.COMBAT_ATTACK_SWORD, 16);
                    target.hurt(this.damageSources().mobAttack(this), 2.5F);
                } else if (this.distanceTo(target) <= 10.0) {
                    if (this.tickCount % 40 == 0 && this.getRandom().nextFloat() < 0.3F) {
                        playTimedAnim(com.projectzero.npc.anim.NpcAnimId.COMBAT_DODGE, 14);
                    }
                    this.getNavigation().moveTo(target, 0.95);
                    return;
                }
            }
        }

        // Follow the owner at a natural formation offset.
        double dist = this.distanceTo(owner);
        if (dist > 18.0 && (!insideHidden || section.isInsideHiddenSection(owner.blockPosition()))) {
            this.teleportTo(owner.getX() + (role().ordinal() - 1.5) * 0.9, owner.getY(), owner.getZ() - 1.5);
        } else if (dist > 4.2) {
            double speed = insideHidden ? 0.72 : 1.05; // Walk calmly inside Still Water!
            this.getNavigation().moveTo(owner, speed);
        }
    }

    /**
     * Tamsin's scripted fate in the Hall of Turned Faces (§24b):
     * Panics and runs across looking away while statues target her. Keeping the nearest statue in
     * view until she crosses saves her ({@code saved_tamsin}); otherwise the statue strikes her down.
     */
    private void tickTamsinFate(ServerLevel level, ServerPlayer owner, HiddenDungeonSavedData.RoomInstance room) {
        if (fateResolved) {
            if (this.distanceTo(owner) > 4.5) this.getNavigation().moveTo(owner, 0.85);
            return;
        }
        if (!fateStarted) {
            if (!room.bounds().contains(owner.position())) return;
            fateStarted = true;
            fateTicks = 0;
            // TODO(claude-text): polish Tamsin's panic callout in the Hall of Turned Faces.
            owner.sendSystemMessage(Component.literal("Tamsin Reed: ").withStyle(ChatFormatting.YELLOW)
                    .append(Component.translatable("story.projectzero.act2.tamsin.panic").withStyle(ChatFormatting.WHITE)));
        }
        fateTicks++;
        // Run forward blindly toward the room exit (+Z), looking forward away from the statues behind her.
        BlockPos goal = room.exitFloor.offset(0, 1, -1);
        this.getNavigation().moveTo(goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5, 0.92);
        this.setYRot(0.0F);
        this.yHeadRot = 0.0F;

        if (this.getZ() >= room.exitFloor.getZ() - 3.0 || fateTicks >= 110) {
            fateResolved = true;
            StoryService.setFlag(owner, "saved_tamsin");
            // TODO(claude-text): polish Tamsin's gratitude line after surviving Turned Faces.
            owner.sendSystemMessage(Component.literal("Tamsin Reed: ").withStyle(ChatFormatting.GREEN)
                    .append(Component.translatable("story.projectzero.act2.tamsin.saved").withStyle(ChatFormatting.WHITE)));
        }
    }

    /**
     * Garrick's scripted fate in the Still Water Gallery (§24b):
     * Mocks the player and sprints into the shallow water, waking a wall sentinel volley aimed at
     * him. Stepping between the sentinel wall and Garrick before it fires intercepts the volley
     * and saves him ({@code saved_garrick}); otherwise the volley kills him.
     */
    private void tickGarrickFate(ServerLevel level, ServerPlayer owner, HiddenDungeonSavedData.RoomInstance room) {
        if (fateResolved) {
            if (this.distanceTo(owner) > 4.5) this.getNavigation().moveTo(owner, 0.72);
            return;
        }
        if (!fateStarted) {
            if (!room.bounds().contains(owner.position())) return;
            fateStarted = true;
            fateTicks = 0;
            sentinelWallX = room.minPos.getX() + 1.4;
            // TODO(claude-text): polish Garrick's reckless taunt in Still Water Gallery.
            owner.sendSystemMessage(Component.literal("Garrick Doyle: ").withStyle(ChatFormatting.GOLD)
                    .append(Component.translatable("story.projectzero.act2.garrick.sprint").withStyle(ChatFormatting.WHITE)));
        }
        fateTicks++;
        int midZ = (room.minPos.getZ() + room.maxPos.getZ()) / 2;
        if (fateTicks <= 26) {
            this.getNavigation().moveTo(room.entryFloor.getX() - 1.5, room.entryFloor.getY() + 1, midZ, 1.35);
            if (fateTicks % 5 == 0) {
                level.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.2, this.getZ(), 8, 0.4, 0.1, 0.4, 0.05);
            }
            return;
        }

        // Telegraph window (ticks 27..72): glowing beam from left wall sentinel targeting Garrick!
        Vec3 wallOrigin = new Vec3(sentinelWallX, room.entryFloor.getY() + 3.0, this.getZ());
        Vec3 targetPos = this.position().add(0, 1.1, 0);
        if (fateTicks == 27) {
            level.playSound(null, wallOrigin.x, wallOrigin.y, wallOrigin.z,
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.4F, 1.6F);
        }
        if (fateTicks < 72) {
            if (fateTicks % 3 == 0) {
                Vec3 seg = targetPos.subtract(wallOrigin);
                for (int i = 0; i <= 8; i++) {
                    Vec3 pt = wallOrigin.add(seg.scale(i / 8.0));
                    level.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 1, 0.04, 0.04, 0.04, 0.0);
                }
                level.sendParticles(ParticleTypes.FLAME, wallOrigin.x, wallOrigin.y, wallOrigin.z, 3, 0.15, 0.15, 0.15, 0.01);
            }
            return;
        }

        // Tick 72: fire the first volley and check if the player intercepted it!
        fateResolved = true;
        boolean playerIntercepted = isPlayerBetween(owner.position().add(0, 1.0, 0), wallOrigin, targetPos);
        if (playerIntercepted) {
            owner.hurt(level.damageSources().magic(), 4.0F);
            level.playSound(null, owner.getX(), owner.getY() + 1.0, owner.getZ(),
                    SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.2F, 0.9F);
            level.sendParticles(ParticleTypes.CRIT, owner.getX(), owner.getY() + 1.0, owner.getZ(), 16, 0.4, 0.4, 0.4, 0.1);
            StoryService.setFlag(owner, "saved_garrick");
            // TODO(claude-text): polish Garrick's stunned gratitude line after the player blocks the volley.
            owner.sendSystemMessage(Component.literal("Garrick Doyle: ").withStyle(ChatFormatting.GREEN)
                    .append(Component.translatable("story.projectzero.act2.garrick.saved").withStyle(ChatFormatting.WHITE)));
        } else {
            StillWaterRoom.fireSentinelAt(level, room.minPos.getX() + 1, room.maxPos.getX() - 1, room.entryFloor.getY(), this.position());
            level.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                    SoundEvents.PLAYER_HURT, SoundSource.HOSTILE, 1.2F, 0.8F);
            this.hurt(level.damageSources().genericKill(), this.getMaxHealth() * 4.0F);
            // TODO(claude-text): polish the brief callout when Garrick falls in Still Water Gallery.
            owner.sendSystemMessage(Component.literal("Corwin Hale: ").withStyle(ChatFormatting.RED)
                    .append(Component.translatable("story.projectzero.act2.garrick.died").withStyle(ChatFormatting.WHITE)));
        }
    }

    private static boolean isPlayerBetween(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double lenSq = ab.lengthSqr();
        if (lenSq < 1.0E-4) return p.distanceTo(b) <= 2.6;
        double t = p.subtract(a).dot(ab) / lenSq;
        if (t < -0.1 || t > 1.15) return false;
        double clamped = Math.max(0.0, Math.min(1.0, t));
        Vec3 closest = a.add(ab.scale(clamped));
        return p.distanceTo(closest) <= 2.6;
    }

    private @Nullable Monster findNearbyHostile(ServerLevel level) {
        AABB box = this.getBoundingBox().inflate(14.0, 5.0, 14.0);
        List<Monster> mobs = level.getEntitiesOfClass(Monster.class, box, Monster::isAlive);
        Monster best = null;
        double bestDist = Double.MAX_VALUE;
        for (Monster m : mobs) {
            double d = this.distanceToSqr(m);
            if (d < bestDist) {
                bestDist = d;
                best = m;
            }
        }
        return best;
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Role", role().ordinal());
        tag.putString("Mode", mode.name());
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putInt("DungeonSlot", dungeonSlot);
        tag.putBoolean("FateStarted", fateStarted);
        tag.putBoolean("FateResolved", fateResolved);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Role r = Role.byOrdinal(tag.getInt("Role"));
        Mode m;
        try { m = Mode.valueOf(tag.getString("Mode")); } catch (IllegalArgumentException e) { m = Mode.LOUNGE; }
        UUID own = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        configure(r, m, own, tag.contains("DungeonSlot") ? tag.getInt("DungeonSlot") : -1);
        this.fateStarted = tag.getBoolean("FateStarted");
        this.fateResolved = tag.getBoolean("FateResolved");
    }

    // ---------------------------------------------------------------- DialogueSpeaker

    @Override
    public String storyId() {
        if (mode == Mode.SHED_MESSENGER) {
            return "story_aftermath_messenger";
        }
        return role().storyId;
    }

    @Override
    public DialogueView open(ServerPlayer player) {
        Role r = role();
        String key;
        if (mode == Mode.TOWN_SURVIVOR) {
            // TODO(claude-text): polish post-Act II Association lounge follow-up lines for saved hunters.
            key = "dialogue.projectzero.party." + r.name().toLowerCase() + ".survivor";
        } else if (mode == Mode.SHED_MESSENGER) {
            // TODO(claude-text): polish shed-door greeting before delivering the Thornkeep rumor.
            key = "dialogue.projectzero.party." + r.name().toLowerCase() + ".aftermath_greet";
        } else {
            // TODO(claude-text): polish lounge / pre-raid greetings for Corwin, Tamsin, Garrick, and Wren.
            key = "dialogue.projectzero.party." + r.name().toLowerCase() + ".lounge";
        }
        List<DialogueOption> opts = List.of(
                new DialogueOption("leave", Component.translatable("dialogue.projectzero.mentor.opt.leave"), OptionKind.LEAVE)
        );
        return new DialogueView(
                this.getId(),
                Component.literal(r.displayName),
                Component.literal(r.title),
                Component.translatable(key),
                opts);
    }

    @Override
    public @Nullable DialogueView choose(ServerPlayer player, String optionId) {
        return null;
    }
}
