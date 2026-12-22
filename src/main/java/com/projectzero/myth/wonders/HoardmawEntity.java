package com.projectzero.myth.wonders;

import com.projectzero.economy.WalletService;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.myth.MythRules;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModMaterials;
import com.projectzero.wave.base.WaveAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Hoardmaw (treasure monster, 2% chance per gate — DESIGN-DOCUMENT.md §33e).
 * Never attacks. Runs to gate ore and dropped treasure/items, eats them (recording every stack),
 * and opens its own exit rift after 30 s to escape. Kill it first to burst everything it ate
 * plus a rank-scaled Marks bonus and {@code hoardmaw_coin_scale}.
 *
 * <p>Parts for Claude's model: {@code body, belly, head, horn, jaw, wing_l, wing_r, leg_fl, leg_fr, leg_bl, leg_br, tail}.
 * Synced state: {@code fleeing} (boolean), {@code full} (int 0..3), action byte from {@link WaveAnimal}.
 * TODO(claude-sound): replace vanilla fox/coin sounds with greedy jade-chime rattle.
 */
public class HoardmawEntity extends WaveAnimal {
    private static final EntityDataAccessor<Boolean> DATA_FLEEING =
            SynchedEntityData.defineId(HoardmawEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_FULL =
            SynchedEntityData.defineId(HoardmawEntity.class, EntityDataSerializers.INT);

    private final List<ItemStack> eatenItems = new ArrayList<>();
    private int escapeTicks = MythRules.HOARDMAW_ESCAPE_TICKS;
    private int eatCooldown = 0;

    public HoardmawEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
        this.xpReward = 35;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return animalAttributes(48.0, 0.34, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FLEEING, false);
        builder.define(DATA_FULL, 0);
    }

    public boolean isFleeing() {
        return entityData.get(DATA_FLEEING);
    }

    /** Model form: the belly bulges at fullness 2 (f2_belly) and spills coins at 3 (f3_coins). */
    @Override
    public int waveForm() {
        return Math.max(1, Math.min(3, fullness()));
    }

    public int fullness() {
        return entityData.get(DATA_FULL);
    }

    @Override
    protected Ingredient food() {
        return Ingredient.of(Items.GOLD_NUGGET, Items.GOLD_INGOT, ModItems.MANA_CRYSTAL_SHARD.get());
    }

    @Override
    protected boolean sleepsAtNight() {
        return false;
    }

    @Override
    protected boolean canBeRifted() {
        return false;
    }

    @Override
    public boolean canBreed() {
        return false;
    }

    private void updateFullness() {
        int tier = Math.min(3, eatenItems.size() / 2);
        entityData.set(DATA_FULL, tier);
    }

    @Override
    protected void waveServerTick() {
        if (!(level() instanceof ServerLevel sl)) return;
        escapeTicks--;
        if (eatCooldown > 0) eatCooldown--;

        // Escape after 30 s through its own rift.
        if (escapeTicks <= 0) {
            sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 0.6, getZ(), 28, 0.6, 0.6, 0.6, 0.15);
            sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.1F, 1.2F);
            discard();
            return;
        }

        // Eat dropped items nearby.
        AABB pickBox = getBoundingBox().inflate(2.5);
        for (ItemEntity ie : sl.getEntitiesOfClass(ItemEntity.class, pickBox)) {
            if (!ie.isAlive() || ie.getItem().isEmpty()) continue;
            eatenItems.add(ie.getItem().copy());
            ie.discard();
            updateFullness();
            sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.9F, 1.3F);
        }

        // Eat adjacent ore blocks occasionally.
        if (eatCooldown <= 0) {
            BlockPos ore = findNearbyOre(3);
            if (ore != null) {
                BlockState s = sl.getBlockState(ore);
                eatenItems.add(new ItemStack(s.getBlock().asItem()));
                sl.setBlock(ore, Blocks.STONE.defaultBlockState(), 3);
                updateFullness();
                eatCooldown = 25;
                sl.playSound(null, ore, SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.9F, 1.0F);
            }
        }

        // Flee nearest player, otherwise seek nearest dropped item or ore.
        Player nearest = sl.getNearestPlayer(this, 10.0);
        if (nearest != null && !nearest.isSpectator()) {
            entityData.set(DATA_FLEEING, true);
            Vec3 away = position().subtract(nearest.position());
            double h = Math.hypot(away.x, away.z);
            if (h > 0.05) {
                getNavigation().moveTo(getX() + (away.x / h) * 8.0, getY(), getZ() + (away.z / h) * 8.0, 1.45);
            }
        } else {
            entityData.set(DATA_FLEEING, false);
            List<ItemEntity> drops = sl.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(12.0));
            if (!drops.isEmpty()) {
                ItemEntity target = drops.get(0);
                getNavigation().moveTo(target, 1.25);
            } else {
                BlockPos ore = findNearbyOre(8);
                if (ore != null) {
                    getNavigation().moveTo(ore.getX() + 0.5, ore.getY(), ore.getZ() + 0.5, 1.15);
                }
            }
        }
    }

    private BlockPos findNearbyOre(int radius) {
        BlockPos origin = blockPosition();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    BlockState s = level().getBlockState(p);
                    if (s.is(BlockTags.GOLD_ORES) || s.is(BlockTags.IRON_ORES)
                            || s.is(BlockTags.DIAMOND_ORES) || s.is(BlockTags.EMERALD_ORES)
                            || s.is(BlockTags.COPPER_ORES) || s.is(BlockTags.LAPIS_ORES)) {
                        return p;
                    }
                }
            }
        }
        return null;
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel sl) {
            for (ItemStack stack : eatenItems) {
                ItemEntity ie = new ItemEntity(sl, getX(), getY() + 0.4, getZ(), stack.copy());
                ie.setDeltaMovement((random.nextDouble() - 0.5) * 0.3, 0.35, (random.nextDouble() - 0.5) * 0.3);
                sl.addFreshEntity(ie);
            }
            eatenItems.clear();
            ItemEntity coinScale = new ItemEntity(sl, getX(), getY() + 0.4, getZ(),
                    new ItemStack(ModMaterials.HOARDMAW_COIN_SCALE.get()));
            sl.addFreshEntity(coinScale);

            if (source.getEntity() instanceof ServerPlayer sp) {
                GateRank rank = MobScaling.getRank(this);
                long mult = rank == null ? 1L : (rank.ordinal() + 1L);
                long bonus = MythRules.HOARDMAW_BASE_MARKS_BONUS * mult;
                WalletService.pay(sp, bonus);
                sp.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                        "message.projectzero.hoardmaw.bonus", bonus).withStyle(net.minecraft.ChatFormatting.GOLD));
            }
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.6, getZ(), 18, 0.5, 0.5, 0.5, 0.1);
        }
        super.die(source);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("EscapeTicks", escapeTicks);
        ListTag list = new ListTag();
        for (ItemStack s : eatenItems) {
            if (!s.isEmpty()) list.add(s.save(registryAccess()));
        }
        tag.put("EatenItems", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("EscapeTicks")) escapeTicks = tag.getInt("EscapeTicks");
        eatenItems.clear();
        ListTag list = tag.getList("EatenItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack.parse(registryAccess(), list.getCompound(i)).ifPresent(eatenItems::add);
        }
        updateFullness();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.FOX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.FOX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FOX_DEATH;
    }
}
