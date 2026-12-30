package com.projectzero.association;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

/** Survey contracts: a string of places to go and look at, each marked when the one before it is done. */
public final class SurveyRoute {
    private SurveyRoute() {}

    /** Close enough to have looked at the place. */
    public static final double REACH = 12.0;

    static void begin(ServerPlayer p, QuestTemplate q) {
        next(p, q);
    }

    private static void next(ServerPlayer p, QuestTemplate q) {
        BlockPos at = FarGround.pick(p.serverLevel(), p.blockPosition(), q.distance(), q.distance() * 3 / 2, p.getRandom());
        // an island with nothing but sea round it: the shore the hunter stands on will do
        if (at == null) at = p.blockPosition();
        CompoundTag t = new CompoundTag();
        t.putLong("to", at.asLong());
        t.putString("dim", p.level().dimension().location().toString());
        PlayerQuests.setExtra(p, t);
    }

    public static @Nullable BlockPos marker(ServerPlayer p) {
        CompoundTag t = PlayerQuests.extra(p);
        return t.contains("to") && t.getString("dim").equals(p.level().dimension().location().toString())
                ? BlockPos.of(t.getLong("to")) : null;
    }

    static void tick(ServerPlayer p, QuestTemplate q) {
        BlockPos at = marker(p);
        if (at == null) return;
        double dx = at.getX() + 0.5 - p.getX(), dz = at.getZ() + 0.5 - p.getZ();
        if (dx * dx + dz * dz > REACH * REACH) return;
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.9F, 1.0F);
        p.serverLevel().sendParticles(ParticleTypes.WAX_ON, p.getX(), p.getY() + 1.2, p.getZ(), 14, 0.5, 0.5, 0.5, 0.2);
        p.displayClientMessage(Component.translatable("message.projectzero.quest.surveyed",
                PlayerQuests.progress(p) + 1, q.count()), true);
        if (PlayerQuests.progress(p) + 1 < q.count()) next(p, q);
        QuestService.advance(p, q, 1);
    }
}
