package com.projectzero.wave;

import com.projectzero.ProjectZero;
import com.projectzero.wave.summon.AbstractSummon;
import com.projectzero.wave.summon.EchoKnightEntity;
import com.projectzero.wave.summon.GlassKestrelEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Game hooks for the wave: Glass Kestrel marks and the Echo Knight's memory of strong kills. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WaveEvents {
    private WaveEvents() {}

    /** Foes weaker than this leave no echo. */
    public static final float ECHO_MIN_HEALTH = 30.0F;

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide) return;
        CompoundTag data = victim.getPersistentData();
        if (!data.contains(GlassKestrelEntity.MARK_TAG)) return;
        if (data.getLong(GlassKestrelEntity.MARK_TAG) < victim.level().getGameTime()) {
            data.remove(GlassKestrelEntity.MARK_TAG);
            return;
        }
        Entity src = e.getSource().getEntity();
        boolean ours = src instanceof ServerPlayer || src instanceof AbstractSummon;
        if (ours) e.setAmount(e.getAmount() * (1.0F + data.getFloat(GlassKestrelEntity.MARK_BONUS)));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity victim = e.getEntity();
        Entity src = e.getSource().getEntity();
        ServerPlayer player = src instanceof ServerPlayer p ? p
                : src instanceof AbstractSummon s && s.getOwner() instanceof ServerPlayer o ? o : null;
        if (player == null || victim.getMaxHealth() < ECHO_MIN_HEALTH) return;
        player.getPersistentData().putFloat(EchoKnightEntity.ECHO_KEY, victim.getMaxHealth());
    }
}
