package com.projectzero.mobs.orc;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.den.shade.Shades;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.equipment.AccessoryData;
import com.projectzero.gates.GateRank;
import com.projectzero.jobs.JobRarity;
import com.projectzero.lairs.LairLord;
import com.projectzero.leveling.Stat;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * The Orc Warboss: B-rank biome lord (Humanoid; weak Hex, resists Blunt; DESIGN-DOCUMENT.md §22d & §22f).
 * Lives in an overworld war-camp lair (lair framework) and is never spawned by gates or dungeon breaks.
 *
 * <p>Signature attacks: {@code war_cry} (buffs nearby orcs & wargs), {@code cleaver_chain},
 * and {@code warg_charge} (heavy unparryable rush).
 */
public class OrcWarbossEntity extends AbstractOrcEntity implements LairLord {
    public static final String MOB_KEY = "orc_warboss";

    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.orc_warboss"),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.PROGRESS);

    public OrcWarbossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 145;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, OrcRules.WARBOSS_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, OrcRules.WARBOSS_ATTACK)
                .add(Attributes.ARMOR, OrcRules.WARBOSS_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, OrcRules.WARBOSS_KB_RESIST)
                .add(Attributes.MOVEMENT_SPEED, OrcRules.WARBOSS_SPEED)
                .add(Attributes.STEP_HEIGHT, OrcRules.WARBOSS_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 44.0);
    }

    @Override
    protected double preferredApproachRange() {
        return OrcRules.WARBOSS_PREFERRED_RANGE;
    }

    @Override
    public int getHeadRotSpeed() {
        return OrcRules.WARBOSS_TURN_SPEED;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2.0, 1.5, 2.0);
    }

    @Override
    public int attackTokenCost(EnemyAttack attack) {
        return 2;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            bossBar.setProgress(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
        }
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !"war_cry".equals(attack.id())) return;
        if (!(this.level() instanceof ServerLevel sLevel)) return;

        sLevel.playSound(null, this.blockPosition(), SoundEvents.RAVAGER_ROAR,
                SoundSource.HOSTILE, 1.4F, 0.75F);
        sLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER,
                this.getX(), this.getY() + 2.2, this.getZ(), 16, 1.2, 0.6, 1.2, 0.05);

        AABB box = this.getBoundingBox().inflate(OrcRules.WAR_CRY_RADIUS);
        for (LivingEntity ally : sLevel.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && (Shades.is(this) ? Shades.is(e) : !Shades.is(e) && (e instanceof AbstractOrcEntity || e instanceof WargEntity)))) {
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, OrcRules.WAR_CRY_BUFF_TICKS, 0));
            ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, OrcRules.WAR_CRY_BUFF_TICKS, 0));
        }
    }

    @Override
    public void resetLairFight(BlockPos heartPos) {
        this.setTarget(null);
        this.attackController.reset();
        this.removeAllEffects();
    }

    @Override
    public void grantFirstKillTrophy(ServerPlayer player) {
        ItemStack charm = new ItemStack(ModItems.WARBOSS_TUSK_CHARM.get());
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        stats.put(Stat.STRENGTH, 5 + player.getRandom().nextInt(3));
        stats.put(Stat.VITALITY, 4 + player.getRandom().nextInt(3));
        charm.set(ModDataComponents.ACCESSORY_DATA.get(),
                new AccessoryData(JobRarity.EPIC, GateRank.B, stats,
                        Optional.of(new AccessoryData.SpecialLine(AccessoryData.AffixType.CRIT_CHANCE, 0.05))));
        if (!player.addItem(charm)) {
            player.drop(charm, false);
        }
        ItemStack shard = new ItemStack(ModItems.AWAKENING_SHARD.get());
        if (!player.addItem(shard)) {
            player.drop(shard, false);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!Shades.is(this) && !this.getPersistentData().getBoolean(com.projectzero.towers.TowerRules.TAG_TOWER_BOSS)) {
            bossBar.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public String enemyMobKey() {
        return MOB_KEY;
    }
}
