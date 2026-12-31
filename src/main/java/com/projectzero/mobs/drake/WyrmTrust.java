package com.projectzero.mobs.drake;

import com.projectzero.mobs.drake.habits.WyrmHabit;
import com.projectzero.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Calm HTTYD-inspired trust taming for wild {@code YOUNG} / {@code JUVENILE} wyrms and cheap
 * egg-nest placement + guarding for wild adults (DESIGN-DOCUMENT.md §26d Task 3).
 *
 * <p>Adults are never tamed in survival (only by command). Wild young/juveniles build trust 0..100
 * via calm unarmed approach (+1/s within 6 blocks) and favourite food (+15, 20 s cooldown), lose
 * -25 when hit / sprinted at / threatened with a weapon, and lower their head at 100 for a final
 * empty-hand touch to finish taming.
 */
public final class WyrmTrust {
    private final AbstractWyrmEntity wyrm;
    private int feedCooldownTicks = 0;
    private int approachTickAccum = 0;
    private int spookCooldownTicks = 0;
    private @Nullable UUID candidatePlayerId = null;

    public WyrmTrust(AbstractWyrmEntity wyrm) {
        this.wyrm = wyrm;
    }

    public boolean canBuildTrust() {
        // Owner 2026-12-14: tame them exactly like the Ember Wyvern (subdue, then feed while calm; see
        // AbstractWyrmEntity.mobInteract). The approach-trust loop is off; nest guarding below still runs.
        if (true) return false;
        if (wyrm.isTamed()) return false;
        AbstractWyrmEntity.Growth g = wyrm.growth();
        return g == AbstractWyrmEntity.Growth.YOUNG || g == AbstractWyrmEntity.Growth.JUVENILE;
    }

    public void tickServer() {
        if (feedCooldownTicks > 0) feedCooldownTicks--;
        if (spookCooldownTicks > 0) spookCooldownTicks--;

        // 1. Nest guarding for wild adults.
        BlockPos nest = wyrm.nestPos();
        if (!wyrm.isTamed() && nest != null && wyrm.tickCount % 10 == 0) {
            List<Player> intruders = wyrm.level().getEntitiesOfClass(Player.class,
                    new net.minecraft.world.phys.AABB(nest).inflate(WyrmRules.NEST_GUARD_RADIUS),
                    p -> p.isAlive() && !p.isCreative() && !p.isSpectator());
            if (!intruders.isEmpty()) {
                wyrm.setTarget(intruders.get(0));
            }
        }

        if (!canBuildTrust()) return;

        int trust = wyrm.trust();
        if (trust >= WyrmRules.TRUST_MAX) {
            // Lower head and wait calmly for the player's empty-hand touch.
            wyrm.getNavigation().stop();
            Player cand = candidatePlayerId != null ? wyrm.level().getPlayerByUUID(candidatePlayerId) : null;
            if (cand != null && cand.isAlive() && wyrm.distanceToSqr(cand) <= 64.0) {
                wyrm.getLookControl().setLookAt(cand, 20.0F, 20.0F);
                // TODO(claude-art): pose for TRUST_BOW (head lowered waiting for hand touch)
                if (wyrm.habit() != WyrmHabit.TRUST_BOW) {
                    wyrm.startHabit(WyrmHabit.TRUST_BOW, 200, cand.getId(), BlockPos.ZERO);
                }
            }
            return;
        }

        // Check nearest player within 6 blocks once per second (20 ticks).
        if (++approachTickAccum < 20) return;
        approachTickAccum = 0;

        List<Player> nearby = wyrm.level().getEntitiesOfClass(Player.class,
                wyrm.getBoundingBox().inflate(WyrmRules.TRUST_APPROACH_RANGE),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator());
        if (nearby.isEmpty()) return;

        Player p = nearby.get(0);
        if (!wyrm.hasLineOfSight(p)) return;

        if (p.isSprinting() || isHoldingWeapon(p.getMainHandItem())) {
            penalizeAndSpook(p);
            return;
        }

        if (p.getMainHandItem().isEmpty()) {
            candidatePlayerId = p.getUUID();
            addTrust(p, 1);
            wyrm.getLookControl().setLookAt(p, 16.0F, 16.0F);
        }
    }

    /** Handles offering favourite food or final empty-hand head-touch at 100 trust. */
    public boolean handleWildInteract(Player player, ItemStack held) {
        if (!canBuildTrust()) return false;

        int trust = wyrm.trust();
        // Final empty-hand touch at 100 trust completes taming!
        if (trust >= WyrmRules.TRUST_MAX && held.isEmpty()) {
            wyrm.tameTo(player);
            wyrm.setTrust(WyrmRules.TRUST_MAX);
            wyrm.clearHabit();
            if (wyrm.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HEART,
                        wyrm.getX(), wyrm.getY() + wyrm.getBbHeight() * 0.7, wyrm.getZ(),
                        14, 0.5, 0.4, 0.5, 0.04);
                sl.playSound(null, wyrm.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                        SoundSource.NEUTRAL, 0.9F, 1.15F);
            }
            player.displayClientMessage(Component.literal(
                    wyrm.wyrmKind().displayName() + " trusts you completely and is now tamed!")
                    .withStyle(ChatFormatting.AQUA), true);
            return true;
        }

        // Offering favourite food (+15 trust, once per 20 s).
        if (WyrmRules.isFavouriteFood(wyrm.wyrmKind(), held)) {
            if (feedCooldownTicks > 0) {
                int secs = Math.max(1, (feedCooldownTicks + 19) / 20);
                player.displayClientMessage(Component.literal(
                        wyrm.wyrmKind().displayName() + " is still chewing (" + secs + "s)...")
                        .withStyle(ChatFormatting.GRAY), true);
                return true;
            }
            if (!player.getAbilities().instabuild) held.shrink(1);
            feedCooldownTicks = WyrmRules.TRUST_FEED_COOLDOWN_TICKS;
            candidatePlayerId = player.getUUID();
            addTrust(player, WyrmRules.TRUST_FEED_GAIN);
            if (wyrm.level() instanceof ServerLevel sl) {
                sl.playSound(null, wyrm.blockPosition(), SoundEvents.GENERIC_EAT,
                        SoundSource.NEUTRAL, 0.85F, 0.95F);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        wyrm.getX(), wyrm.getY() + wyrm.getBbHeight() * 0.65, wyrm.getZ(),
                        8, 0.4, 0.3, 0.4, 0.02);
            }
            return true;
        }
        return false;
    }

    /** Called when hurt by a player: drops trust by 25 and triggers a flee/snap. */
    public void onHurtByPlayer(Player attacker) {
        if (!canBuildTrust()) return;
        penalizeAndSpook(attacker);
    }

    private void addTrust(Player player, int delta) {
        int next = Math.min(WyrmRules.TRUST_MAX, wyrm.trust() + delta);
        wyrm.setTrust(next);
        if (next >= WyrmRules.TRUST_MAX) {
            player.displayClientMessage(Component.literal(
                    wyrm.wyrmKind().displayName() + " lowers its head (Trust 100/100) — touch it with an empty hand!")
                    .withStyle(ChatFormatting.AQUA), true);
            if (wyrm.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        wyrm.getX(), wyrm.getY() + wyrm.getBbHeight() * 0.7, wyrm.getZ(),
                        10, 0.4, 0.3, 0.4, 0.03);
            }
        } else if (delta >= WyrmRules.TRUST_FEED_GAIN || next % 10 == 0) {
            player.displayClientMessage(Component.literal(
                    wyrm.wyrmKind().displayName() + " Trust: " + next + "/" + WyrmRules.TRUST_MAX)
                    .withStyle(ChatFormatting.GREEN), true);
        }
    }

    private void penalizeAndSpook(Player threat) {
        if (spookCooldownTicks > 0) return;
        spookCooldownTicks = 40;
        int next = Math.max(0, wyrm.trust() - WyrmRules.TRUST_PENALTY);
        wyrm.setTrust(next);
        if (wyrm.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ANGRY_VILLAGER,
                    wyrm.getX(), wyrm.getY() + wyrm.getBbHeight() * 0.7, wyrm.getZ(),
                    5, 0.35, 0.25, 0.35, 0.02);
            sl.playSound(null, wyrm.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL,
                    SoundSource.NEUTRAL, 0.65F, 1.35F);
        }
        // Step back / flee away from the threat.
        Vec3 away = wyrm.position().subtract(threat.position());
        double h = Math.max(0.1, Math.hypot(away.x, away.z));
        wyrm.setDeltaMovement(away.x / h * 0.45, 0.22, away.z / h * 0.45);
        wyrm.getNavigation().moveTo(
                wyrm.getX() + away.x / h * 8.0,
                wyrm.getY(),
                wyrm.getZ() + away.z / h * 8.0,
                1.25);
        threat.displayClientMessage(Component.literal(
                wyrm.wyrmKind().displayName() + " recoils! (Trust: " + next + "/" + WyrmRules.TRUST_MAX + ")")
                .withStyle(ChatFormatting.YELLOW), true);
    }

    public static boolean isHoldingWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof SwordItem
                || stack.getItem() instanceof TieredItem
                || stack.getItem() instanceof TridentItem
                || stack.getItem() instanceof BowItem
                || stack.getItem() instanceof CrossbowItem) {
            return true;
        }
        var mods = stack.getOrDefault(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
                net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
        for (var entry : mods.modifiers()) {
            if (entry.attribute().equals(Attributes.ATTACK_DAMAGE)
                    && entry.slot() == EquipmentSlotGroup.MAINHAND
                    && entry.modifier().amount() > 0.5) {
                return true;
            }
        }
        return false;
    }

    /**
     * Cheap natural nest placement when a wild adult spawns: 1 in 3 chance to place 1–2 eggs
     * within 8 blocks, plus an occasional wild {@code YOUNG} nearby so survival players can win one over.
     */
    public static void tryPlaceNaturalNest(ServerLevel level, AbstractWyrmEntity adult) {
        if (adult.isTamed() || adult.growth() != AbstractWyrmEntity.Growth.ADULT) return;
        if (level.random.nextFloat() >= WyrmRules.NEST_SPAWN_CHANCE) return;

        Block eggBlock = eggBlockFor(adult.wyrmKind());
        if (eggBlock == null) return;

        BlockPos origin = adult.blockPosition();
        BlockPos nestSpot = null;
        for (int tries = 0; tries < 12; tries++) {
            int dx = level.random.nextInt(WyrmRules.NEST_SEARCH_RADIUS * 2 + 1) - WyrmRules.NEST_SEARCH_RADIUS;
            int dz = level.random.nextInt(WyrmRules.NEST_SEARCH_RADIUS * 2 + 1) - WyrmRules.NEST_SEARCH_RADIUS;
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos cand = origin.offset(dx, dy, dz);
                if (!level.isLoaded(cand)) continue;
                BlockState below = level.getBlockState(cand.below());
                BlockState at = level.getBlockState(cand);
                if (below.isSolidRender(level, cand.below()) && (at.isAir() || at.canBeReplaced())) {
                    nestSpot = cand.immutable();
                    break;
                }
            }
            if (nestSpot != null) break;
        }
        if (nestSpot == null) return;

        // Place 1-2 eggs on the nest spot.
        level.setBlock(nestSpot, eggBlock.defaultBlockState(), 3);
        int eggCount = 1 + level.random.nextInt(2);
        if (eggCount > 1) {
            for (var dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos adj = nestSpot.relative(dir);
                if (level.isLoaded(adj)
                        && level.getBlockState(adj.below()).isSolidRender(level, adj.below())
                        && level.getBlockState(adj).isAir()) {
                    level.setBlock(adj, eggBlock.defaultBlockState(), 3);
                    break;
                }
            }
        }
        adult.setNestPos(nestSpot);

        // 50% of nests also have 1 wild YOUNG wyrm nearby so survival players can practice trust taming.
        if (level.random.nextBoolean()) {
            AbstractWyrmEntity young = adult.wyrmKind().entityType().create(level);
            if (young != null) {
                young.moveTo(nestSpot.getX() + 2.0, nestSpot.getY() + 0.1, nestSpot.getZ() + 0.5,
                        level.random.nextFloat() * 360.0F, 0.0F);
                young.finalizeSpawn(level, level.getCurrentDifficultyAt(nestSpot), MobSpawnType.NATURAL, null);
                young.setGrowth(AbstractWyrmEntity.Growth.YOUNG);
                level.addFreshEntity(young);
            }
        }
    }

    public static @Nullable Block eggBlockFor(WyrmKind kind) {
        return switch (kind) {
            case GLOOMHOLLOW_WYVERN -> ModBlocks.GLOOMHOLLOW_WYVERN_EGG.get();
            case REEDMIRE_WYVERN -> ModBlocks.REEDMIRE_WYVERN_EGG.get();
            case RIMECREST_WYVERN -> ModBlocks.RIMECREST_WYVERN_EGG.get();
            case CRAGBACK_DRAKE -> ModBlocks.CRAGBACK_DRAKE_EGG.get();
            case CINDERHORN_DRAKE -> ModBlocks.CINDERHORN_DRAKE_EGG.get();
            case STORMTHREAD_SERPENT -> ModBlocks.STORMTHREAD_SERPENT_EGG.get();
            case HAILWING -> ModBlocks.HAILWING_DRAKE_EGG.get();
            case SUNCOWL_DRAKE -> ModBlocks.SUNCOWL_DRAKE_EGG.get();
            case BELLMANE_DRAKE -> ModBlocks.BELLMANE_DRAKE_EGG.get();
            case SKERRYFIN_DRAKE -> ModBlocks.SKERRYFIN_DRAKE_EGG.get();
            case KILNHEART_DRAKE -> ModBlocks.KILNHEART_DRAKE_EGG.get();
        };
    }
}
