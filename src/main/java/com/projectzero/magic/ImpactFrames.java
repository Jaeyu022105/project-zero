package com.projectzero.magic;

import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manga-burst impact frames (owner, 2026-12-06: the scale and feel of big anime spells): 3-4 frames of
 * black-and-white burst over the screen when an ultimate lands a heavy hit. The caster and players near
 * the hit see it; at most once per {@link MagicRules#IMPACT_FRAME_COOLDOWN_TICKS} per caster, so a meteor
 * shower is a beat, not a strobe. Full-charge releases trigger it on the caster's own client. Each
 * client can turn it off (magic.impactFrames).
 */
public final class ImpactFrames {
    private ImpactFrames() {}

    private static final Map<UUID, Long> LAST = new HashMap<>();

    /** Passes a hit's result through, triggering a frame when it landed. */
    public static boolean onHit(ServerPlayer caster, LivingEntity target, boolean landed) {
        if (landed) trigger(caster, target.position().add(0, target.getBbHeight() * 0.5, 0));
        return landed;
    }

    public static void trigger(ServerPlayer caster, Vec3 at) {
        long now = caster.serverLevel().getGameTime();
        Long last = LAST.get(caster.getUUID());
        if (last != null && now - last < MagicRules.IMPACT_FRAME_COOLDOWN_TICKS) return;
        LAST.put(caster.getUUID(), now);
        SpellFxPacket pkt = new SpellFxPacket(SpellFxPacket.KIND_IMPACT_FRAME, at.x, at.y, at.z, 0, 0, 0, 1F, 0xFFFFFF,
                MagicRules.IMPACT_FRAME_TICKS, 0);
        double r2 = MagicRules.IMPACT_FRAME_RANGE * MagicRules.IMPACT_FRAME_RANGE;
        for (ServerPlayer other : caster.serverLevel().players()) {
            if (other == caster || other.distanceToSqr(at) <= r2) ModNetwork.sendToPlayer(other, pkt);
        }
    }

    public static void forget(ServerPlayer p) {
        LAST.remove(p.getUUID());
    }
}
