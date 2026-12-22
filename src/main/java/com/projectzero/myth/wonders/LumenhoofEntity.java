package com.projectzero.myth.wonders;

import com.projectzero.myth.MythEffects;
import com.projectzero.myth.MythRules;
import com.projectzero.myth.MythStanding;
import com.projectzero.myth.MythWorldData;
import com.projectzero.wave.base.WaveAnimal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Lumenhoof (wonder encounter, never fought — DESIGN-DOCUMENT.md §33e).
 * Appears rarely at dawn in Spirit Bamboo Sea / Elderwood near a player for whom
 * {@link MythStanding#isGood} is true. Walks beside them for 60 s leaving temporary flowers
 * that vanish after 2 minutes, then grants {@code projectzero:lumen_blessing} for 1 in-game day.
 * Attacking it causes it to vanish, cursing the attacker for 3 days and dropping every faction 1 band.
 *
 * <p>Parts for Claude's model: {@code body, neck, head, antler, mane, leg_fl, leg_fr, leg_bl, leg_br, tail}.
 * Synced state: {@code walking_with} (int entity id, -1 none), action byte from {@link WaveAnimal}.
 * TODO(claude-sound): add soft bell/chime footsteps.
 */
public class LumenhoofEntity extends WaveAnimal {
    private static final EntityDataAccessor<Integer> DATA_WALKING_WITH =
            SynchedEntityData.defineId(LumenhoofEntity.class, EntityDataSerializers.INT);

    private static final Block[] FLOWERS = {
            Blocks.DANDELION, Blocks.POPPY, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.LILY_OF_THE_VALLEY
    };

    private @Nullable UUID companionId = null;
    private int walkTicks = 0;
    private BlockPos lastFlowerPos = BlockPos.ZERO;

    public LumenhoofEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return animalAttributes(60.0, 0.28, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WALKING_WITH, -1);
    }

    public int walkingWithEntityId() {
        return entityData.get(DATA_WALKING_WITH);
    }

    public void startWalkingWith(ServerPlayer player) {
        companionId = player.getUUID();
        entityData.set(DATA_WALKING_WITH, player.getId());
        walkTicks = 0;
    }

    @Override
    protected Ingredient food() {
        return Ingredient.of(Items.GLOW_BERRIES);
    }

    @Override
    protected boolean skittish() {
        return false;
    }

    @Override
    protected boolean sleepsAtNight() {
        return false;
    }

    @Override
    protected boolean canBeRifted() {
        return false;
    }

    @Override
    public boolean canBreed() {
        return false;
    }

    public void vanish() {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 24, 0.6, 0.8, 0.6, 0.05);
            sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, 1.2F);
        }
        discard();
    }

    @Override
    protected void waveServerTick() {
        if (!(level() instanceof ServerLevel sl)) return;
        long timeOfDay = sl.getDayTime() % 24_000L;
        boolean dawn = timeOfDay >= 23_000L || timeOfDay <= 2_500L;
        if (!dawn && walkTicks < MythRules.LUMENHOOF_WALK_TICKS) {
            vanish();
            return;
        }

        // Leave small temporary flowers on grass where it walks (expire after 2 minutes).
        BlockPos feet = blockPosition();
        if (!feet.equals(lastFlowerPos) && sl.isEmptyBlock(feet) && sl.getBlockState(feet.below()).is(Blocks.GRASS_BLOCK)) {
            Block flower = FLOWERS[random.nextInt(FLOWERS.length)];
            sl.setBlock(feet, flower.defaultBlockState(), 3);
            MythWorldData.get(sl).addTempFlower(feet, sl.getGameTime() + MythRules.LUMENHOOF_FLOWER_DECAY_TICKS);
            lastFlowerPos = feet.immutable();
        }

        if (companionId == null) {
            ServerPlayer nearby = (ServerPlayer) sl.getNearestPlayer(this, 24.0);
            if (nearby != null && MythStanding.isGood(nearby)) {
                startWalkingWith(nearby);
            }
            return;
        }

        ServerPlayer companion = sl.getServer().getPlayerList().getPlayer(companionId);
        if (companion == null || !companion.isAlive() || companion.level() != sl || !MythStanding.isGood(companion)) {
            entityData.set(DATA_WALKING_WITH, -1);
            companionId = null;
            return;
        }

        entityData.set(DATA_WALKING_WITH, companion.getId());
        if (distanceToSqr(companion) > 12.0) {
            getNavigation().moveTo(companion, 1.05);
        } else {
            getLookControl().setLookAt(companion, 20.0F, 20.0F);
        }

        walkTicks++;
        if (walkTicks >= MythRules.LUMENHOOF_WALK_TICKS) {
            companion.addEffect(new MobEffectInstance(
                    MythEffects.LUMEN_BLESSING.getHolder().orElseThrow(),
                    MythRules.LUMEN_BLESSING_DURATION_TICKS, 0, false, true));
            companion.sendSystemMessage(Component.translatable("message.projectzero.lumenhoof.blessed")
                    .withStyle(ChatFormatting.GREEN));
            vanish();
        }
    }
}
