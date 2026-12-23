package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.block.BroodEggBlock;
import com.projectzero.den.DenBlocks;
import com.projectzero.den.DenEntities;
import com.projectzero.den.DenRules;
import com.projectzero.gates.DenDecor;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateService;
import com.projectzero.gates.MobScaling;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Ossara, the Brood Queen (B to S rank, the Amber Nest). Slow and heavy: raking arms and mandibles up close, a
 * charge and a fan of acid at range, and a call that hatches the eggs around her, so smashing eggs first pays off.
 * At A and S rank her death wakes {@link VeyraxEntity her heir}, and the gate only clears when the heir falls too.
 */
public class OssaraEntity extends DenBossEntity {
    public static final String MOB_KEY = "ossara";

    public OssaraEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 260, BossEvent.BossBarColor.YELLOW);
        addPart("head", 2.3F, 2.3F, 1.25F, 3.0, 3.3);
        addPart("abdomen", 3.8F, 3.3F, 0.9F, -3.7, 0.6);
        addPart("abdomen_end", 3.0F, 2.8F, 0.9F, -6.8, 0.6);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.OSSARA_HEALTH, DenRules.OSSARA_ATTACK, DenRules.OSSARA_SPEED, DenRules.OSSARA_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 4.0, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "arm_rake", "arm_crush" -> "slam";
            case "gore_charge" -> "charge";
            case "acid_fan" -> "spit";
            case "brood_call" -> "call";
            case "belly_quake" -> "quake";
            default -> "snap";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return !attack.id().equals("brood_call") || helperCount() < DenRules.MAX_HELPERS - 1;
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (!(level() instanceof ServerLevel sl)) return;
        if (phase == EnemyAttackPhase.STRIKE) {
            switch (id) {
                case "acid_fan" -> volley(DenGlobEntity.Kind.ACID, position().add(facing().scale(3.6)).add(0, 3.0, 0),
                        bossPhase() >= 2 ? 5 : 3, 13F, 0.7, 1.1F);
                case "brood_call" -> hatchBrood(sl);
                case "belly_quake" -> {
                    puff(DUST, 40, 3.0);
                    if (bossPhase() >= 2) for (int i = 0; i < 5; i++) {
                        double a = i * Math.PI * 2 / 5 + random.nextDouble();
                        mark(position().add(Math.cos(a) * 8, 0, Math.sin(a) * 8), 2.2, 24, 0.7, ParticleTypes.SNEEZE, null, null);
                    }
                }
                default -> { }
            }
        }
    }

    /** The nearest eggs hatch; with none left, workers dig themselves up. */
    private void hatchBrood(ServerLevel level) {
        List<BlockPos> eggs = new ArrayList<>();
        int r = DenRules.BROOD_CALL_RANGE;
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-r, -4, -r), blockPosition().offset(r, 6, r))) {
            if (level.getBlockState(p).is(DenBlocks.BROOD_EGG.get())) eggs.add(p.immutable());
        }
        eggs.sort(Comparator.comparingDouble(p -> p.distSqr(blockPosition())));
        int hatched = 0;
        for (BlockPos p : eggs) {
            if (hatched >= DenRules.BROOD_CALL_COUNT) return;
            BroodEggBlock.burst(level, p);
            if (callHelper(level, DenEntities.AMBERJAW_WORKER.get(), Vec3.atBottomCenterOf(p)) == null) return;
            hatched++;
        }
        for (; hatched < DenRules.BROOD_CALL_COUNT - 1; hatched++) {
            double a = random.nextDouble() * Math.PI * 2;
            Vec3 at = position().add(Math.cos(a) * 6, 0, Math.sin(a) * 6);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, DenBlocks.CHEWED_EARTH.get().defaultBlockState()),
                    at.x, at.y + 0.3, at.z, 30, 0.6, 0.2, 0.6, 0.1);
            callHelper(level, DenEntities.AMBERJAW_WORKER.get(), at);
        }
    }

    @Override
    protected void onPhaseTwo(ServerLevel level) {
        hatchBrood(level);
    }

    @Override
    public void die(DamageSource source) {
        // The heir takes over as the gate's boss before her death is announced, so the gate stays shut.
        if (level() instanceof ServerLevel sl && !isRemoved() && !dead && !isShade()) wakeHeir(sl);
        super.die(source);
    }

    private void wakeHeir(ServerLevel level) {
        var data = getPersistentData();
        GateRank rank = MobScaling.getRank(this);
        if (rank == null || rank.ordinal() < GateRank.A.ordinal() || !data.getBoolean(MobScaling.GATE_BOSS_KEY)
                || !data.contains(GateDungeonArena.DUNGEON_SLOT_KEY)) return;
        VeyraxEntity heir = DenEntities.VEYRAX.get().create(level);
        if (heir == null) return;
        BlockPos egg = level.dimension().equals(GateService.DUNGEON)
                ? DenDecor.breakHeirEgg(level, data.getInt(GateDungeonArena.DUNGEON_SLOT_KEY)) : null;
        Vec3 at = egg != null ? Vec3.atBottomCenterOf(egg) : position();
        heir.moveTo(at.x, at.y, at.z, getYRot(), 0);
        heir.getPersistentData().merge(data.copy());
        GateDungeonArena.applyBossRankScaling(heir, rank);
        heir.setPersistenceRequired();
        heir.setTarget(getTarget());
        heir.awaken();
        if (!level.addFreshEntity(heir)) return;
        data.remove(MobScaling.GATE_BOSS_KEY);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, DenBlocks.NEST_AMBER.get().defaultBlockState()),
                at.x, at.y + 1.5, at.z, 90, 0.9, 1.2, 0.9, 0.2);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.TURTLE_EGG_HATCH, SoundSource.HOSTILE, 3F, 0.4F);
        Component line = Component.literal("[System] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.translatable("message.projectzero.veyrax.hatch").withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : fighters(level)) p.sendSystemMessage(line);
    }

    @Override protected SoundEvent roar() { return SoundEvents.RAVAGER_ROAR; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SPIDER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.TURTLE_EGG_CRACK; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return 0.5F; }
    @Override public String debugLabel() { return "Ossara"; }
}
