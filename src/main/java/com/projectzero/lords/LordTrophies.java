package com.projectzero.lords;

import com.projectzero.ProjectZero;
import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.myth.MythEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.Set;

/** What the trophies of the biome lords do for whoever wears them (DESIGN-DOCUMENT §22j). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LordTrophies {
    private LordTrophies() {}

    private static final float DAY_BONUS = 1.08F, HIDE = 0.85F, FROST = 0.70F, SPINES = 0.15F, VENOM_CHANCE = 0.15F;
    /** So that spines do not answer spines. */
    private static boolean answering;

    private static boolean wears(ServerPlayer p, RegistryObject<Item> item) { return MythEvents.wearsAccessory(p, item.get()); }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer p) || p.isSpectator()) return;
        if (p.tickCount % 40 == 0 && wears(p, LordContent.TENTH_LANTERN)) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 320, 0, true, false, false));
        if (p.tickCount % 10 == 0 && p.getTicksFrozen() > 0 && wears(p, LordContent.JARLS_TORC)) p.setTicksFrozen(0);
        if (p.tickCount % 10 == 0 && p.hasEffect(MobEffects.POISON) && wears(p, LordContent.BROODMOTHERS_FANG)) p.removeEffect(MobEffects.POISON);
        if (p.tickCount % 5 == 0 && !p.onGround() && p.isShiftKeyDown() && !p.getAbilities().flying && p.getDeltaMovement().y < -0.2 && wears(p, LordContent.ROC_PLUME)) {
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, LordRules.GLIDE_SHIFT_TICKS, 0, true, false, false));
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        DamageSource source = event.getSource();
        if (victim instanceof ServerPlayer p) {
            boolean cloak = wears(p, LordContent.GOLDHIDE_CLOAK), torc = wears(p, LordContent.JARLS_TORC);
            if (cloak || torc) {
                Set<DamageTag> tags = AffinityService.incomingTags(source, victim);
                if (cloak && (tags.contains(DamageTag.SLASH) || tags.contains(DamageTag.PIERCE))) event.setAmount(event.getAmount() * HIDE);
                if (torc && tags.contains(DamageTag.FROST)) event.setAmount(event.getAmount() * FROST);
            }
            if (!answering && source.isDirect() && source.getEntity() instanceof LivingEntity a && a != p && wears(p, LordContent.SPINE_RING)) {
                answering = true;
                try {
                    a.hurt(p.damageSources().thorns(p), event.getAmount() * SPINES);
                } finally {
                    answering = false;
                }
            }
        }
        if (source.getEntity() instanceof ServerPlayer p && p != victim && !answering) {
            if (p.level().isDay() && wears(p, LordContent.DAWNWOOD_CHARM)) event.setAmount(event.getAmount() * DAY_BONUS);
            if (p.getRandom().nextFloat() < VENOM_CHANCE && wears(p, LordContent.BROODMOTHERS_FANG)) AilmentService.applyElementalAilment(DamageTag.BLIGHT, victim, p);
        }
    }
}
