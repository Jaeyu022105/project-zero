package com.projectzero.den;

import com.projectzero.ProjectZero;
import com.projectzero.den.block.ThawBrazierBlock;
import com.projectzero.gates.GateService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * The cold of the Hoarfrost Hold (DESIGN-DOCUMENT §9g). It uses the game's own freezing: away from a lit thaw brazier it
 * creeps up until the hunter freezes, near one it melts off. Leather keeps it out, as it does powder snow.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HoarCold {
    private HoarCold() {}

    /** Who is standing in the cold right now; looked up twice a second. */
    private static final Map<UUID, Boolean> COLD = new HashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || !p.level().dimension().equals(GateService.DUNGEON)) return;
        if (p.tickCount % 10 == 0) COLD.put(p.getUUID(), inTheCold(p));
        if (!COLD.getOrDefault(p.getUUID(), false) || !p.canFreeze()) return;
        // The game thaws everyone by two each tick; this makes up for it and adds a little.
        int before = p.getTicksFrozen(), now = Math.min(p.getTicksRequiredToFreeze() + 4, before + 2 + (p.tickCount % DenRules.COLD_STEP_TICKS == 0 ? 1 : 0));
        p.setTicksFrozen(Math.max(before, now));
        if (before < DenRules.COLD_WARNING + 2 && now >= DenRules.COLD_WARNING + 2) p.displayClientMessage(Component.translatable("message.projectzero.cold.building").withStyle(ChatFormatting.AQUA), true);
        if (p.tickCount % 30 == 0) p.serverLevel().sendParticles(p, ParticleTypes.SNOWFLAKE, false, p.getX(), p.getY() + 2.5, p.getZ(), 10, 3, 1.5, 3, 0.02);
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) { COLD.remove(event.getEntity().getUUID()); }

    private static boolean inTheCold(ServerPlayer p) {
        if (!p.isAlive() || p.isCreative() || p.isSpectator()) return false;
        var record = DenGates.record(p.serverLevel(), p.blockPosition());
        if (record == null || record.world != Den.HOARFROST_HOLD.world || record.cleared) return false;
        boolean[] warm = {false};
        braziers(p.serverLevel(), p.position(), DenRules.THAW_RADIUS, 3, (at, s) -> warm[0] |= s.getValue(ThawBrazierBlock.LIT));
        return !warm[0];
    }

    /** Every thaw brazier in reach of {@code at}. */
    public static void braziers(ServerLevel level, Vec3 at, int radius, int height, BiConsumer<BlockPos, BlockState> found) {
        BlockPos mid = BlockPos.containing(at);
        for (BlockPos q : BlockPos.betweenClosed(mid.offset(-radius, -height, -radius), mid.offset(radius, height, radius))) {
            BlockState s = level.getBlockState(q);
            if (s.is(DenBlocks.THAW_BRAZIER.get())) found.accept(q.immutable(), s);
        }
    }

    /** Frost that comes with a blow. */
    public static void chill(LivingEntity e, int ticks) {
        if (e.canFreeze()) e.setTicksFrozen(Math.min(DenRules.FROST_MAX, e.getTicksFrozen() + ticks));
    }
}
