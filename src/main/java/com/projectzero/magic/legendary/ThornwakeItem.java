package com.projectzero.magic.legendary;

import com.projectzero.ProjectZero;
import com.projectzero.magic.MagicDamage;
import com.projectzero.magic.MagicElement;
import com.projectzero.skills.HitJuice;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thornwake, a cursed blade (our own legendary design): its wounds stay open. For 10 s after a hit,
 * the target takes damage whenever it moves fast (sprints, leaps, is knocked about), so fleeing costs.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ThornwakeItem extends SwordItem {
    private record Wound(UUID by, long until) {}

    private static final Map<UUID, Wound> WOUNDS = new ConcurrentHashMap<>();

    public ThornwakeItem() {
        super(Tiers.NETHERITE, new Properties().fireResistant().rarity(Rarity.EPIC)
                .attributes(SwordItem.createAttributes(Tiers.NETHERITE, 4, -2.2F)));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer p) {
            WOUNDS.put(target.getUUID(), new Wound(p.getUUID(), p.serverLevel().getGameTime() + 200));
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if (WOUNDS.isEmpty() || e.level().isClientSide() || e.tickCount % 10 != 0) return;
        Wound w = WOUNDS.get(e.getUUID());
        if (w == null) return;
        ServerLevel level = (ServerLevel) e.level();
        if (level.getGameTime() > w.until || !e.isAlive()) {
            WOUNDS.remove(e.getUUID());
            return;
        }
        Vec3 v = e.getDeltaMovement();
        double fast = Math.sqrt(v.x * v.x + v.z * v.z) + Math.max(0, v.y) * 0.8;
        if (fast < 0.16 && !e.isSprinting()) return;
        if (!(level.getPlayerByUUID(w.by) instanceof ServerPlayer by)) return;
        MagicDamage.hit(by, e, 1.0 + fast * 5, 0, MagicElement.HEX, null, HitJuice.Weight.LIGHT);
        level.sendParticles(new DustParticleOptions(new Vector3f(0.55F, 0.05F, 0.1F), 1.2F), e.getX(), e.getY(0.6), e.getZ(),
                8, 0.25, 0.3, 0.25, 0.02);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.projectzero.thornwake.tip").withStyle(ChatFormatting.DARK_RED));
    }
}
