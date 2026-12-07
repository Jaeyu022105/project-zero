package com.projectzero.sect;

import com.projectzero.registry.ModBlockEntities;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Block entity for {@link SectPostBlock}: stores one {@link SectRole} and ensures its assigned
 * {@link SectMemberEntity} spawns when the chunk is loaded and its member is not around. Marker roles
 * (steps foot, stillness seat, quarters, hall, yard, meditation spot) spawn nobody and register with
 * {@link SectPlaces} instead.
 */
public class SectPostBlockEntity extends BlockEntity {
    private SectRole role = SectRole.OUTER_DISCIPLE;
    private int checkCooldown = 10;

    public SectPostBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SECT_POST.get(), pos, state);
    }

    public SectRole role() {
        return role;
    }

    public void setRole(SectRole role) {
        if (level != null) SectPlaces.remove(level, this.role, worldPosition);
        this.role = role != null ? role : SectRole.OUTER_DISCIPLE;
        if (level != null) SectPlaces.add(level, this.role, worldPosition);
        setChanged();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null) SectPlaces.add(level, role, worldPosition);
    }

    @Override
    public void setRemoved() {
        if (level != null) SectPlaces.remove(level, role, worldPosition);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        if (level != null) SectPlaces.remove(level, role, worldPosition);
        super.onChunkUnloaded();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SectPostBlockEntity be) {
        if (!(level instanceof ServerLevel sLevel)) return;
        if (!be.role.spawnsNpc()) return;
        if (--be.checkCooldown > 0) return;
        be.checkCooldown = 40;

        // Members walk to their quarters, the hall and the yard (§22i), so look for this post's own member
        // anywhere it can go, not only next to the post.
        double r = SectRules.PLACE_SEARCH_RADIUS + 8.0;
        AABB box = new AABB(pos).inflate(r);
        List<SectMemberEntity> nearby = sLevel.getEntitiesOfClass(
                SectMemberEntity.class, box,
                m -> m.isAlive() && m.role() == be.role && pos.equals(m.workPost()));
        if (!nearby.isEmpty()) return;

        SectMemberEntity member = ModEntities.SECT_MEMBER.get().create(sLevel);
        if (member == null) return;
        member.setRole(be.role);
        member.setWorkPost(pos);
        member.moveTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, sLevel.random.nextFloat() * 360.0F, 0.0F);
        member.finalizeSpawn(sLevel, sLevel.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        sLevel.addFreshEntity(member);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("SectRole", role.id());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        SectRole parsed = SectRole.byId(tag.getString("SectRole"));
        if (parsed != null) {
            this.role = parsed;
        }
    }
}
