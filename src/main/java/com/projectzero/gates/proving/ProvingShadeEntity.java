package com.projectzero.gates.proving;

import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.jobs.Job;
import com.projectzero.jobs.JobRegistry;
import com.projectzero.jobs.JobService;
import com.projectzero.leveling.LevelingService;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.towers.boss.FloorBossBehavior;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * **The Proving Shade** ({@code projectzero:proving_shade}) — solo trial mirror boss (§5, §24b).
 * Copies the challenger's base job, base signature skill, advanced signature skill (unlocked on Bar 2),
 * and main weapon class; scales health & damage to the challenger's player level, not gate rank.
 *
 * <p>TODO(claude-art): dedicated dark faceless humanoid silhouette + monochrome glow aura model.
 */
public class ProvingShadeEntity extends Monster implements EnemyAttackMob, FloorBossBehavior {
    public static final String MOB_KEY = "proving_shade";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(ProvingShadeEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(ProvingShadeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(ProvingShadeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BAR =
            SynchedEntityData.defineId(ProvingShadeEntity.class, EntityDataSerializers.INT);

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);

    private @Nullable UUID challengerId;
    private int dungeonSlot = -1;
    private BlockPos arenaCenter = BlockPos.ZERO;
    private String baseJobId = "";
    private String baseSkillId = "";
    private String advancedSkillId = "";
    private String weaponClassName = "SWORD";
    private boolean rangedJob = false;

    public ProvingShadeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 260;
        this.getPersistentData().putString("pz_boss_kind", "spirit");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 180.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.55)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    public void configureForChallenger(ServerPlayer challenger, int slot, BlockPos arenaCenter) {
        this.challengerId = challenger.getUUID();
        this.dungeonSlot = slot;
        this.arenaCenter = arenaCenter.immutable();

        int lv = LevelingService.get(challenger).level();
        AttributeInstance hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.setBaseValue(ProvingRules.shadeMaxHealth(lv));
            setHealth(getMaxHealth());
        }
        AttributeInstance atk = getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) atk.setBaseValue(ProvingRules.shadeAttackDamage(lv));
        AttributeInstance armor = getAttribute(Attributes.ARMOR);
        if (armor != null) armor.setBaseValue(ProvingRules.shadeArmor(lv));

        Job base = JobService.currentJob(challenger);
        if (base != null) {
            this.baseJobId = base.id().toString();
            List<Skill> baseSkills = SkillRegistry.jobSkillsFor(base.id(), 100);
            if (!baseSkills.isEmpty()) this.baseSkillId = baseSkills.get(0).id().getPath();
            Job adv = JobRegistry.advancedFormOf(base.id());
            if (adv != null) {
                List<Skill> advSkills = SkillRegistry.jobSkillsFor(adv.id(), 100);
                if (!advSkills.isEmpty()) this.advancedSkillId = advSkills.get(0).id().getPath();
            }
            String p = base.id().getPath();
            this.rangedJob = p.equals("slinger") || p.equals("arcanist") || p.equals("stormweaver") || p.equals("gravewarden");
        }

        // Mirror challenger's weapon class silhouette
        WeaponClass wc = com.projectzero.combat.WeaponClassRules.classifyByItemType(challenger.getMainHandItem());
        if (wc == null) wc = WeaponClass.LONGSWORD;
        this.weaponClassName = wc.name();
        equipForWeaponClass(wc);
        // A mirror holds what you hold: a staff fighter faces a staff, not a vanilla trident (owner rule:
        // staff users carry staffs). The copy never drops.
        if (!challenger.getMainHandItem().isEmpty()) {
            setItemInHand(InteractionHand.MAIN_HAND, challenger.getMainHandItem().copyWithCount(1));
            setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.0F);
        }
        setCustomName(Component.translatable("entity.projectzero.proving_shade"));
    }

    private void equipForWeaponClass(WeaponClass wc) {
        ItemStack weapon = switch (wc) {
            case FIST, GAUNTLET -> ItemStack.EMPTY;
            case AXE, GREAT_AXE -> new ItemStack(Items.IRON_AXE);
            case SPEAR, STAFF -> new ItemStack(Items.TRIDENT);
            case HAMMER -> new ItemStack(Items.MACE);
            default -> rangedJob ? new ItemStack(Items.BOW) : new ItemStack(Items.IRON_SWORD);
        };
        setItemInHand(InteractionHand.MAIN_HAND, weapon);
    }

    public @Nullable UUID challengerId() { return challengerId; }
    public int dungeonSlot() { return dungeonSlot; }
    public BlockPos arenaCenter() { return arenaCenter; }
    public int currentBar() { return entityData.get(DATA_BAR); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, 0);
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_BAR, 1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new EnemyApproachGoal(this, attackController, 1.12, 3.4, 34.0F));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) return;
        attackController.tick();
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if ("shade_ranged_shot".equals(attack.id())) return rangedJob;
        return true;
    }

    @Override
    public int windupAdjustment(EnemyAttack attack) {
        // Light weapons wind up slightly faster, heavy weapons slightly slower.
        return switch (weaponClassName) {
            case "DAGGER", "UNARMED", "RAPIER", "CLAW" -> -2;
            case "GREATSWORD", "GREATAXE", "HAMMER", "HALBERD" -> 3;
            default -> 0;
        };
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(level() instanceof ServerLevel sLevel)) return;
        LivingEntity target = getTarget();

        if ("shade_ranged_shot".equals(attack.id()) && phase == EnemyAttackPhase.STRIKE && target != null) {
            fireMirrorBolt(sLevel, target, 1.0F, false);
        } else if ("shade_base_skill".equals(attack.id())) {
            if (phase == EnemyAttackPhase.WINDUP) {
                announceSkill(sLevel, baseSkillId.isEmpty() ? "mirror_strike" : baseSkillId, ChatFormatting.WHITE);
            } else if (phase == EnemyAttackPhase.STRIKE && target != null) {
                executeCopiedSkill(sLevel, target, false);
            }
        } else if ("shade_advanced_skill".equals(attack.id())) {
            if (phase == EnemyAttackPhase.WINDUP) {
                announceSkill(sLevel, advancedSkillId.isEmpty() ? "proving_surge" : advancedSkillId, ChatFormatting.AQUA);
            } else if (phase == EnemyAttackPhase.STRIKE && target != null) {
                executeCopiedSkill(sLevel, target, true);
            }
        }
    }

    private void announceSkill(ServerLevel level, String skillPath, ChatFormatting color) {
        String label = skillPath.replace('_', ' ');
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.4, getZ(), 18, 0.7, 0.8, 0.7, 0.06);
        level.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 0.9F, 1.3F);
        for (ServerPlayer sp : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(24.0))) {
            sp.displayClientMessage(Component.literal("[Shade] " + label.toUpperCase()).withStyle(color), true);
        }
    }

    private void fireMirrorBolt(ServerLevel level, LivingEntity target, float dmgScale, boolean heavy) {
        Vec3 from = getEyePosition();
        Vec3 to = target.getEyePosition();
        Vec3 seg = to.subtract(from);
        for (int i = 1; i <= 12; i++) {
            Vec3 pt = from.add(seg.scale(i / 12.0));
            level.sendParticles(heavy ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD,
                    pt.x, pt.y, pt.z, 2, 0.08, 0.08, 0.08, 0.01);
        }
        float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * dmgScale;
        target.hurt(damageSources().indirectMagic(this, this), dmg);
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.0F, 1.2F);
    }

    private void executeCopiedSkill(ServerLevel level, LivingEntity target, boolean advanced) {
        float mult = advanced ? 1.45F : 1.15F;
        double radius = advanced ? 6.0 : 4.5;
        if (rangedJob) {
            fireMirrorBolt(level, target, mult, advanced);
            if (advanced) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            }
            return;
        }
        // Dash/blink closer for melee signature & advanced skills, then unleash radial/frontal strike
        Vec3 dir = target.position().subtract(position());
        double dist = dir.length();
        if (dist > 2.5 && dist < 14.0) {
            Vec3 step = dir.normalize().scale(Math.min(dist - 1.8, advanced ? 5.0 : 3.2));
            setDeltaMovement(step.x * 0.45, 0.2, step.z * 0.45);
            hurtMarked = true;
        }
        AABB hitBox = getBoundingBox().inflate(radius, 2.0, radius);
        float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * mult;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, hitBox, e -> e != this && e.isAlive())) {
            if (victim.hurt(damageSources().mobAttack(this), dmg) && advanced) {
                victim.setDeltaMovement(victim.getDeltaMovement().add(0.0, 0.42, 0.0));
                victim.hurtMarked = true;
            }
        }
        level.sendParticles(advanced ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.SWEEP_ATTACK,
                getX(), getY() + 1.0, getZ(), advanced ? 1 : 6, 1.2, 0.5, 1.2, 0.05);
        level.playSound(null, blockPosition(), advanced ? SoundEvents.GENERIC_EXPLODE.value() : SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.HOSTILE, 1.1F, 0.9F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (challengerId != null) tag.putUUID("Challenger", challengerId);
        tag.putInt("DungeonSlot", dungeonSlot);
        tag.putLong("ArenaCenter", arenaCenter.asLong());
        tag.putString("BaseJob", baseJobId);
        tag.putString("BaseSkill", baseSkillId);
        tag.putString("AdvSkill", advancedSkillId);
        tag.putString("WeaponClass", weaponClassName);
        tag.putBoolean("RangedJob", rangedJob);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.challengerId = tag.hasUUID("Challenger") ? tag.getUUID("Challenger") : null;
        this.dungeonSlot = tag.contains("DungeonSlot") ? tag.getInt("DungeonSlot") : -1;
        if (tag.contains("ArenaCenter")) this.arenaCenter = BlockPos.of(tag.getLong("ArenaCenter"));
        this.baseJobId = tag.getString("BaseJob");
        this.baseSkillId = tag.getString("BaseSkill");
        this.advancedSkillId = tag.getString("AdvSkill");
        if (tag.contains("WeaponClass")) this.weaponClassName = tag.getString("WeaponClass");
        this.rangedJob = tag.getBoolean("RangedJob");
    }

    // ---- FloorBossBehavior ----

    @Override public void setManagedByTowerController(boolean managed) {}

    @Override
    public void onFloorBossBarBroken(int newBar, int totalBars) {
        entityData.set(DATA_BAR, newBar);
        if (newBar >= 2) {
            attackController.forceNextAttack("shade_advanced_skill");
        }
    }

    @Override public void onFloorBossReset() {}

    // ---- EnemyAttackMob ----

    @Override public int bossPhase() { return currentBar(); }
    @Override public String enemyMobKey() { return MOB_KEY; }
    @Override public EnemyAttackController attackController() { return attackController; }
    @Override public String syncedAttackId() { return entityData.get(DATA_ATTACK_ID); }
    @Override public void setSyncedAttackId(String id) { entityData.set(DATA_ATTACK_ID, id); }
    @Override public EnemyAttackPhase syncedAttackPhase() { return EnemyAttackPhase.byOrdinal(entityData.get(DATA_ATTACK_PHASE)); }
    @Override public void setSyncedAttackPhase(EnemyAttackPhase p) { entityData.set(DATA_ATTACK_PHASE, p.ordinal()); }
    @Override public int syncedPhaseTick() { return entityData.get(DATA_PHASE_TICK); }
    @Override public void setSyncedPhaseTick(int tick) { entityData.set(DATA_PHASE_TICK, tick); }
}
