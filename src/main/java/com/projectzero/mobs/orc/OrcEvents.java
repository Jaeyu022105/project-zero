package com.projectzero.mobs.orc;

import com.projectzero.ProjectZero;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge event handler for Orc Bonecaller bone shields (DESIGN-DOCUMENT.md §22f).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class OrcEvents {
    private OrcEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || event.getAmount() <= 0.0F) return;

        int shieldHits = AbstractOrcEntity.getBoneShieldHits(entity);
        if (shieldHits <= 0) return;

        // Absorb this hit completely and decrement shield charges.
        int remaining = shieldHits - 1;
        AbstractOrcEntity.applyBoneShield(entity, remaining);
        event.setAmount(0.0F);
        event.setCanceled(true);

        if (entity.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, entity.blockPosition(),
                    remaining == 0 ? SoundEvents.SKELETON_DEATH : SoundEvents.BONE_BLOCK_BREAK,
                    SoundSource.HOSTILE, 0.95F, remaining == 0 ? 1.15F : 1.35F);
            sLevel.sendParticles(ParticleTypes.CRIT,
                    entity.getX(), entity.getY() + entity.getBbHeight() * 0.55, entity.getZ(),
                    10, 0.35, 0.35, 0.35, 0.08);
        }
    }
}
