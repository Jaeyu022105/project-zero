package com.projectzero.peoples;

import com.projectzero.npc.schedule.NpcFooting;
import com.projectzero.npc.schedule.NpcPlaces;
import com.projectzero.npc.schedule.ScheduleBlock;
import com.projectzero.registry.ModBlockEntities;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Who lives by a name stone and where they spend their day; brings them back when they are gone for good. */
public class FolkMarkerBlockEntity extends BlockEntity {
    /** Checks (two seconds each) somebody must be missing before the stone calls them back. */
    private static final int MISSING = 15;

    private FolkRole role = FolkRole.VILLAGER;
    private NpcPlaces places = new NpcPlaces();
    private @Nullable UUID folk;
    private String folkName = "";
    private int cooldown = 20, missing = MISSING;

    public FolkMarkerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NAME_STONE.get(), pos, state);
    }

    /** What the builder of a settlement writes on a stone (settle/Draw). */
    public void read(CompoundTag t) {
        role = FolkRole.byId(t.getString("Role"));
        places = NpcPlaces.load(t);
        places.setTownId(t.getString("Town"));
        places.setWorkYaw(t.getFloat("Yaw"));
        folk = null;
        folkName = "";
        setChanged();
    }

    public FolkRole role() { return role; }
    public String folkName() { return folkName; }
    public @Nullable UUID folk() { return folk; }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FolkMarkerBlockEntity be) {
        if (--be.cooldown > 0 || !(level instanceof ServerLevel server) || !be.places.hasAny()) return;
        be.cooldown = 40;
        if (be.folk != null && server.getEntity(be.folk) instanceof FolkEntity) {
            be.missing = 0;
            return;
        }
        // away in land that is not loaded is not missing
        for (ScheduleBlock b : ScheduleBlock.values()) {
            BlockPos p = be.places.destinationFor(b);
            if (p != null && !server.isPositionEntityTicking(p)) return;
        }
        if (be.folk != null && ++be.missing < MISSING) return;
        FolkEntity f = ModEntities.FOLK.get().create(server);
        if (f == null) return;
        long day = server.getDayTime();
        BlockPos at = be.places.destinationFor(be.role.schedule().blockAt(day));
        BlockPos stand = at == null ? null : NpcFooting.nearestStandable(server, at, 4);
        if (stand == null) stand = NpcFooting.nearestStandable(server, pos, 5);
        if (stand == null) return;
        f.settle(be.role, be.places, pos, be.folkName);
        f.moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, be.places.workYaw(), 0);
        f.setYHeadRot(be.places.workYaw());
        server.addFreshEntity(f);
        be.folk = f.getUUID();
        be.folkName = f.folkName();
        be.missing = 0;
        be.setChanged();
    }

    /** True for the one person this stone speaks for. */
    public boolean belongsTo(Entity e) { return folk == null || folk.equals(e.getUUID()); }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Role", role.id());
        tag.put("Places", places.save());
        tag.putString("FolkName", folkName);
        if (folk != null) tag.putUUID("Folk", folk);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        role = FolkRole.byId(tag.getString("Role"));
        places = NpcPlaces.load(tag.getCompound("Places"));
        folkName = tag.getString("FolkName");
        folk = tag.hasUUID("Folk") ? tag.getUUID("Folk") : null;
    }
}
