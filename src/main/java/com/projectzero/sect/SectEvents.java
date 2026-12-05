package com.projectzero.sect;

import com.projectzero.ProjectZero;
import com.projectzero.npc.NpcAffinity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Server-side Forge event hooks for Hanging Mist Sect persistence, sync, pill modifiers,
 * and NPC affinity penalties.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SectEvents {
    private SectEvents() {}

    static {
        SectMemberEntity.onPlayerHostileAttempt = (player, member) -> {
            NpcAffinity.onHostileAttempt(player, NpcAffinity.FACTION_HANGING_MIST);
            SectService.sync(player);
        };
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        SectService.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SectService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SectService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SectService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 10 != 0) return;

        // Steady Root pill transient knockback resistance modifier.
        long steadyUntil = player.getPersistentData().getLong("projectzero:steady_root_until");
        boolean active = steadyUntil > 0L && player.serverLevel().getGameTime() < steadyUntil;
        AttributeInstance kb = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            if (active) {
                if (kb.getModifier(SectRules.STEADY_ROOT_MOD_ID) == null) {
                    kb.addTransientModifier(new AttributeModifier(
                            SectRules.STEADY_ROOT_MOD_ID, SectRules.STEADY_ROOT_KB_RESIST,
                            AttributeModifier.Operation.ADD_VALUE));
                }
            } else if (kb.getModifier(SectRules.STEADY_ROOT_MOD_ID) != null) {
                kb.removeModifier(SectRules.STEADY_ROOT_MOD_ID);
            }
        }
    }
}
