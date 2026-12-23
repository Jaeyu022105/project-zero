package com.projectzero.den;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Whose name the reapers of the Ledger Court have read out, and how often. The third time the sentence is carried out;
 * a Name Bell, enough time or dying wipes the count. Not saved: leaving the server is another way to be forgotten.
 */
public final class CalledNames {
    private CalledNames() {}

    private record Calls(int count, long until) {}

    private static final Map<UUID, Calls> CALLED = new HashMap<>();

    /** {@code reader} reads out the name of {@code who}. */
    public static void call(LivingEntity reader, LivingEntity who) {
        if (!(reader.level() instanceof ServerLevel level) || !who.isAlive()) return;
        level.playSound(null, who.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.0F, 1.5F);
        level.sendParticles(ParticleTypes.SCULK_SOUL, who.getX(), who.getY() + who.getBbHeight() + 0.3, who.getZ(), 10, 0.3, 0.2, 0.3, 0.02);
        if (!(who instanceof ServerPlayer p)) {                             // pets have no page in the book
            who.hurt(level.damageSources().mobAttack(reader), who.getMaxHealth() * DenRules.NAME_PET_RATIO);
            return;
        }
        long now = level.getGameTime();
        CALLED.values().removeIf(c -> c.until < now);
        int count = count(p) + 1;
        if (count < DenRules.NAME_CALLS) {
            CALLED.put(p.getUUID(), new Calls(count, now + DenRules.NAME_MEMORY_TICKS));
            p.displayClientMessage(Component.translatable("message.projectzero.name.called", count, DenRules.NAME_CALLS).withStyle(ChatFormatting.RED), true);
            return;
        }
        CALLED.remove(p.getUUID());
        p.displayClientMessage(Component.translatable("message.projectzero.name.judged").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);
        level.playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2.0F, 0.4F);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 1, p.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
        p.hurt(level.damageSources().indirectMagic(reader, reader), p.getMaxHealth() * DenRules.NAME_JUDGED_RATIO);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
    }

    public static int count(ServerPlayer p) {
        Calls c = CALLED.get(p.getUUID());
        return c == null || c.until < p.level().getGameTime() ? 0 : c.count;
    }

    /** Strikes {@code p} from the page again. */
    public static void forget(ServerPlayer p) {
        if (count(p) > 0) p.displayClientMessage(Component.translatable("message.projectzero.name.forgotten").withStyle(ChatFormatting.AQUA), true);
        CALLED.remove(p.getUUID());
    }
}
