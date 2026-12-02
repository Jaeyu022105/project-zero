package com.projectzero.network;

import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.network.ModNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Two-step, server-validated melee request: register the wind-up, then strike its original target. */
public record MeleeAttackPacket(boolean strike, boolean cancel, int targetId, int sequence, int combo) {
    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();
    private record Pending(int targetId, int sequence, int started, int windup, ItemStack weapon,
                           @org.jetbrains.annotations.Nullable com.projectzero.combat.ShieldKind bashShield,
                           boolean wasSprinting) {}

    /** Cancels vanilla's immediate entity hit when the matching wind-up was registered first. */
    public static void cancelImmediateHit(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Pending pending = PENDING.get(player.getUUID());
        if (pending != null && pending.targetId == event.getTarget().getId()) event.setCanceled(true);
    }

    public static void encode(MeleeAttackPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.strike);
        buf.writeBoolean(msg.cancel);
        buf.writeVarInt(msg.targetId);
        buf.writeVarInt(msg.sequence);
        buf.writeVarInt(msg.combo);
    }

    public static MeleeAttackPacket decode(FriendlyByteBuf buf) {
        return new MeleeAttackPacket(buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(MeleeAttackPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) handleServer(player, msg);
        ctx.setPacketHandled(true);
    }

    public static void handleServer(ServerPlayer player, MeleeAttackPacket msg) {
        if (player.isAlive() && player.serverLevel() != null) {
            if (msg.cancel) cancel(player, msg);
            else if (!msg.strike) begin(player, msg);
            else finish(player, msg);
        }
    }

    /** Cancels any active melee wind-up on {@code player} (e.g. interrupted by a hit exceeding player poise). */
    public static boolean interruptWindup(ServerPlayer player) {
        if (PENDING.remove(player.getUUID()) != null) {
            ModNetwork.sendToTrackingAndSelf(player, new SkillVisualPacket(player.getId(),
                    ClientSkillVisuals.Kind.ANIM_CANCEL.ordinal(), 0, 1));
            return true;
        }
        return false;
    }

    public static boolean hasPendingWindup(ServerPlayer player) {
        return PENDING.containsKey(player.getUUID());
    }

    private static void cancel(ServerPlayer player, MeleeAttackPacket msg) {
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null || pending.sequence != msg.sequence) return;
        PENDING.remove(player.getUUID());
        ModNetwork.sendToTrackingAndSelf(player, new SkillVisualPacket(player.getId(),
                ClientSkillVisuals.Kind.ANIM_CANCEL.ordinal(), 0, 1));
    }

    private static void begin(ServerPlayer player, MeleeAttackPacket msg) {
        if (com.projectzero.combat.ParryService.isInRecovery(player)) return;
        if (com.projectzero.combat.WeaponClassEvents.isDrawing(player)) return;
        ItemStack held = player.getMainHandItem();
        Entity entity = player.serverLevel().getEntity(msg.targetId);
        if (!(entity instanceof LivingEntity target) || !validTarget(player, target)) return;

        // Shield bash: attacking while guarding with a shield bashes instead of swinging.
        com.projectzero.combat.ShieldKind bashShield =
                (com.projectzero.combat.ParryService.isGuarding(player) || player.isBlocking())
                        ? com.projectzero.combat.ShieldRules.activeShieldKind(player)
                        : null;
        if (bashShield != null) {
            long now = player.serverLevel().getGameTime();
            if (!com.projectzero.combat.ShieldRules.isBashReady(player, now)) return;
            int windup = com.projectzero.combat.ShieldRules.stats(bashShield).bashWindupTicks();
            PENDING.put(player.getUUID(), new Pending(target.getId(), msg.sequence, player.tickCount, windup, held.copy(), bashShield, false));
            ModNetwork.sendToTrackingAndSelf(player, new SkillVisualPacket(player.getId(),
                    ClientSkillVisuals.Kind.ANIM.ordinal(), PlayerAnim.SHIELD_BASH.ordinal(), PlayerAnim.SHIELD_BASH.ticks));
            return;
        }

        if (!WeaponFeelRules.isMelee(held) || msg.combo < 0 || msg.combo > 11) return;
        int windup = WeaponFeelRules.strikeTicks(player, held, WeaponFeelRules.attackSpeed(player));
        boolean sprinting = player.isSprinting();
        PENDING.put(player.getUUID(), new Pending(target.getId(), msg.sequence, player.tickCount, windup, held.copy(), null, sprinting));
        PlayerAnim anim;
        if (com.projectzero.combat.ParryService.canRiposte(player, target)) {
            anim = PlayerAnim.RIPOSTE;
        } else if (sprinting) {
            // TODO(claude-art): legs-still-running slash animation; mapped to SWING placeholder.
            anim = PlayerAnim.RUN_SLASH;
        } else {
            anim = WeaponFeelRules.animation(held, msg.combo, WeaponFeelRules.attackSpeed(player));
        }
        int duration = Math.max(windup + 3, Math.round(windup / 0.42F));
        ModNetwork.sendToTracking(player, new SkillVisualPacket(player.getId(),
                ClientSkillVisuals.Kind.ANIM.ordinal(), anim.ordinal(), duration));
    }

    private static void finish(ServerPlayer player, MeleeAttackPacket msg) {
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null || pending.sequence != msg.sequence || pending.targetId != msg.targetId) return;
        PENDING.remove(player.getUUID());
        if (com.projectzero.combat.ParryService.isInRecovery(player)) return;
        int elapsed = player.tickCount - pending.started;
        if (elapsed < pending.windup || elapsed > pending.windup + 8) return;
        Entity entity = player.serverLevel().getEntity(pending.targetId);
        if (!(entity instanceof LivingEntity target) || !validTarget(player, target)) return;

        if (pending.bashShield != null) {
            if (com.projectzero.combat.ShieldRules.activeShieldKind(player) != pending.bashShield) return;
            long now = player.serverLevel().getGameTime();
            com.projectzero.combat.ShieldRules.Stats bs = com.projectzero.combat.ShieldRules.stats(pending.bashShield);
            com.projectzero.combat.ShieldRules.startBashCooldown(player, pending.bashShield, now);
            com.projectzero.combat.ShieldRules.markBashHit(target, now);
            target.hurt(player.serverLevel().damageSources().playerAttack(player), bs.bashDamage());
            target.knockback(bs.bashKnockback(), player.getX() - target.getX(), player.getZ() - target.getZ());
            com.projectzero.combat.PoiseService.damagePoise(target, bs.bashPoiseDamage(), player);
            player.serverLevel().playSound(null, target.getX(), target.getY() + 1.0, target.getZ(),
                    SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.75F, 0.8F);
            ModNetwork.sendToTrackingEntity(target, new SkillVisualPacket(target.getId(),
                    ClientSkillVisuals.Kind.HIT_FLASH.ordinal(), 0xFFFFFF, 3));
            ModNetwork.sendToPlayer(player, new SkillVisualPacket(player.getId(),
                    ClientSkillVisuals.Kind.SHAKE.ordinal(), 0, 3));
            return;
        }

        ItemStack held = player.getMainHandItem();
        if (!ItemStack.isSameItemSameComponents(pending.weapon, held)) return;
        if (player.getAttackStrengthScale(0F) < 0.9F) return;

        boolean runSlash = player.isSprinting() || pending.wasSprinting;
        net.minecraft.world.phys.Vec3 preVel = player.getDeltaMovement();

        // Keep vanilla damage calculation: enchantments, critical hits, sweeps, exhaustion and attack hooks all run here.
        player.attack(target);

        // Slashes on the run (§12b): vanilla Player#attack clears sprinting and scales velocity x0.6;
        // restore sprint and add a class-scaled forward lunge so sprinting slashes keep momentum.
        if (runSlash && (player.getFoodData().getFoodLevel() > 6 || player.getAbilities().mayfly)) {
            var wc = com.projectzero.combat.WeaponClassRules.classify(held, WeaponFeelRules.attackSpeed(player));
            double lunge = wc != null ? com.projectzero.combat.WeaponClassRules.runLunge(wc) : 0.30;
            net.minecraft.world.phys.Vec3 look = player.getLookAngle();
            net.minecraft.world.phys.Vec3 horiz = new net.minecraft.world.phys.Vec3(look.x, 0.0, look.z);
            if (horiz.lengthSqr() > 1.0E-4) {
                horiz = horiz.normalize();
                player.setDeltaMovement(
                        preVel.x * 0.65 + horiz.x * lunge,
                        player.getDeltaMovement().y,
                        preVel.z * 0.65 + horiz.z * lunge);
                player.hurtMarked = true;
            }
            player.setSprinting(true);
            ModNetwork.sendToPlayer(player, new SkillVisualPacket(player.getId(),
                    ClientSkillVisuals.Kind.SPRINT_KEEP.ordinal(), 0, 3));
        }
        float weight = Math.min(1F, pending.windup / 8F);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.45F + weight * 0.2F,
                1.25F - weight * 0.55F);
        ModNetwork.sendToTrackingEntity(target, new SkillVisualPacket(target.getId(),
                ClientSkillVisuals.Kind.HIT_FLASH.ordinal(), 0xFFFFFF, 2 + Math.round(weight * 2)));
        if (pending.windup >= 4) ModNetwork.sendToPlayer(player, new SkillVisualPacket(player.getId(),
                ClientSkillVisuals.Kind.SHAKE.ordinal(), 0, 2 + Math.round(weight * 2)));
    }

    private static boolean validTarget(ServerPlayer player, LivingEntity target) {
        double reach = player.getAbilities().instabuild ? 5.0 : 3.75;
        com.projectzero.combat.WeaponClass wc = com.projectzero.combat.WeaponClassRules.classify(
                player.getMainHandItem(), WeaponFeelRules.attackSpeed(player));
        if (wc != null) reach += com.projectzero.combat.WeaponClassRules.reachBonus(wc);
        net.minecraft.world.phys.Vec3 eye = player.getEyePosition();
        net.minecraft.world.phys.AABB box = target.getBoundingBox();
        net.minecraft.world.phys.Vec3 closest = new net.minecraft.world.phys.Vec3(
                net.minecraft.util.Mth.clamp(eye.x, box.minX, box.maxX),
                net.minecraft.util.Mth.clamp(eye.y, box.minY, box.maxY),
                net.minecraft.util.Mth.clamp(eye.z, box.minZ, box.maxZ));
        return target.isAlive() && target.level() == player.level()
                && eye.distanceToSqr(closest) <= reach * reach
                && player.hasLineOfSight(target);
    }
}
