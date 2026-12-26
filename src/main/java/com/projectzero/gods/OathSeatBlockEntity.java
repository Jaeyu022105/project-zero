package com.projectzero.gods;

import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Remembers which idol stands on this seat, and when a beaten one comes back. */
public class OathSeatBlockEntity extends BlockEntity {
    private @Nullable UUID idol;
    private long returnsAt;
    private int missing;

    public OathSeatBlockEntity(BlockPos pos, BlockState state) {
        super(GodContent.OATH_SEAT_ENTITY.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, OathSeatBlockEntity seat) {
        if (level instanceof ServerLevel sl && (sl.getGameTime() + pos.asLong()) % 20 == 0) seat.keep(sl, state);
    }

    private void keep(ServerLevel level, BlockState state) {
        if (level.getGameTime() < returnsAt) return;
        if (!level.isPositionEntityTicking(worldPosition) || found(level) != null) {
            missing = 0;
            return;
        }
        if (++missing < 4) return;                       // entities load a little after their chunk
        missing = 0;
        God god = state.getValue(OathSeatBlock.GOD);
        for (GodEntity other : level.getEntitiesOfClass(GodEntity.class, new AABB(worldPosition).inflate(GodRules.FIGHT_RANGE * 1.5))) {
            if (other.isAlive() && other.god() == god && worldPosition.equals(other.seat())) {
                own(other.getUUID());
                return;
            }
        }
        GodEntity made = god.entity().create(level);
        if (made == null) return;
        made.sitOn(worldPosition, state.getValue(OathSeatBlock.FACING).toYRot());
        if (level.addFreshEntity(made)) own(made.getUUID());
    }

    private @Nullable GodEntity found(ServerLevel level) {
        return idol != null && level.getEntity(idol) instanceof GodEntity g && g.isAlive() ? g : null;
    }

    private void own(UUID id) {
        idol = id;
        setChanged();
    }

    boolean owns(UUID id) { return idol == null || idol.equals(id); }

    /** The idol of this seat has been beaten. */
    void beaten(ServerLevel level) {
        idol = null;
        returnsAt = level.getGameTime() + GodRules.RETURN_TICKS;
        setChanged();
    }

    void comeBackNow() {
        returnsAt = 0;
        setChanged();
    }

    void speak(ServerLevel level, ServerPlayer player) {
        GodEntity g = found(level);
        if (g != null && g.asleep()) DialogueService.open(g, player);
        else if (g == null) {
            Component gone = Component.translatable("message.projectzero.gods.empty_seat", getBlockState().getValue(OathSeatBlock.GOD).title());
            SystemNotices.system(player, NoticeType.STORY, gone);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        if (idol != null) tag.putUUID("Idol", idol);
        tag.putLong("ReturnsAt", returnsAt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        idol = tag.hasUUID("Idol") ? tag.getUUID("Idol") : null;
        returnsAt = tag.getLong("ReturnsAt");
    }
}
