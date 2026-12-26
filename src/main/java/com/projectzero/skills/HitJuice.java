package com.projectzero.skills;

import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.hit.HitFeelLayers;
import com.projectzero.combat.hit.HitShape;
import com.projectzero.combat.moves.MoveDef;
import com.projectzero.combat.moves.MoveRunner;
import com.projectzero.combat.sound.HitSounds;
import com.projectzero.combat.sound.Strike;
import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SkillVisualPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Server side of the game-feel rules (.agents/skills/game-feel): what sells a skill hit.
 * Call {@link #impact} for each target hit, then {@link #casterFeel} once per cast if anything was hit.
 * The client draws the victim's white flash and shake (hitstop), camera shake and punch-in.
 */
public final class HitJuice {
    private HitJuice() {}

    /** Hit weight tiers. {@code stop} = victim flash/shake ticks (hitstop tier). */
    public enum Weight {
        LIGHT(2, 6), HEAVY(4, 10), FINISHER(6, 14);

        public final int stop;
        public final int sparks;

        Weight(int stop, int sparks) {
            this.stop = stop;
            this.sparks = sparks;
        }
    }

    /**
     * The victim's rim on heavy hits, one tick after the white flash (§29b layer 2): red-hot for
     * blades that cut, dust-grey for blunt weapons, none for skills and light hits.
     */
    public enum Rim { NONE, HOT, DUST }

    /** Directional sparks away from the caster, victim flash + shake + flinch, impact sound on the hit tick. For spells and the like. */
    public static void impact(ServerPlayer caster, LivingEntity target, int rgb, Weight w) {
        impact(caster, target, rgb, w, Rim.NONE);
        float pitch = switch (w) { case LIGHT -> 1.3F; case HEAVY -> 0.95F; case FINISHER -> 0.7F; };
        caster.serverLevel().playSound(null, target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ(),
                w == Weight.FINISHER ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG,
                SoundSource.PLAYERS, 0.6F + w.ordinal() * 0.2F, pitch);
    }

    /** {@link #impact} for a skill that strikes with the held weapon: it sounds like that weapon on that body. */
    public static void weaponImpact(ServerPlayer caster, LivingEntity target, int rgb, Weight w) {
        impact(caster, target, rgb, w, Rim.NONE);
        HitSounds.body(caster.serverLevel(), caster, target,
                Strike.of(MoveRunner.strikeClass(caster), MoveRunner.strikeWeapon(caster), null), w, SoundSource.PLAYERS, 1.0F);
    }

    private static void impact(ServerPlayer caster, LivingEntity target, int rgb, Weight w, Rim rim) {
        ServerLevel level = caster.serverLevel();
        int layers = HitFeelLayers.of(caster);
        Vec3 at = target.position().add(0, target.getBbHeight() * 0.55, 0);
        Vec3 dir = at.subtract(caster.getEyePosition());
        dir = dir.lengthSqr() < 1.0E-4 ? caster.getLookAngle() : dir.normalize();
        if ((layers & HitFeelLayers.SPARKS) != 0) {
            RandomSource rnd = level.random;
            for (int i = 0; i < w.sparks; i++) {
                Vec3 v = dir.add((rnd.nextDouble() - 0.5) * 0.9, rnd.nextDouble() * 0.5, (rnd.nextDouble() - 0.5) * 0.9).normalize();
                // count 0: the offset is the particle's velocity, scaled by speed.
                level.sendParticles(Fx.spark(rgb, 1.1F + w.ordinal() * 0.2F), at.x, at.y, at.z, 0, v.x, v.y, v.z,
                        0.35 + rnd.nextDouble() * 0.25);
            }
            level.sendParticles(Fx.glow(0xFFFFFF, 1.4F + w.ordinal() * 0.4F), at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        // The flinch goes first so the flash and the blood spray can read its layer bits on the same tick.
        ModNetwork.sendToTrackingEntity(target, new SkillVisualPacket(target.getId(),
                ClientSkillVisuals.Kind.FLINCH.ordinal(), flinchBits(dir, w, rim, target, layers), w.stop + FLINCH_RECOVERY));
        if ((layers & (HitFeelLayers.REACTION | HitFeelLayers.FLASH)) != 0) {
            ModNetwork.sendToTrackingEntity(target, new SkillVisualPacket(target.getId(),
                    ClientSkillVisuals.Kind.HIT_FLASH.ordinal(), rgb, w.stop));
        }
    }

    /** Ticks the flinch takes to settle back after the hitstop hold. */
    public static final int FLINCH_RECOVERY = 7;

    /**
     * FLINCH visual bits (read by {@code HitFeelRenderer} and {@code EnemyReactions}):
     * 0-7 hit direction yaw in 256ths of a turn, 8-9 weight, 10-11 rim, 12 boss,
     * 13 no flash, 14 no blood, 15 no reaction.
     */
    private static int flinchBits(Vec3 dir, Weight w, Rim rim, LivingEntity target, int layers) {
        float yaw = (float) Mth.atan2(dir.z, dir.x);
        int yaw256 = Math.floorMod(Math.round(yaw / Mth.TWO_PI * 256F), 256);
        int bits = yaw256 | (w.ordinal() << 8) | (rim.ordinal() << 10);
        if (com.projectzero.combat.BossAffinity.isBoss(target)) bits |= 1 << 12;
        if ((layers & HitFeelLayers.FLASH) == 0) bits |= 1 << 13;
        if ((layers & HitFeelLayers.BLOOD) == 0) bits |= 1 << 14;
        if ((layers & HitFeelLayers.REACTION) == 0) bits |= 1 << 15;
        return bits;
    }

    /**
     * A lingering mark on the body (EnemyReactions.MARK_*). Bosses get a minimal, shorter version so
     * their attack reads stay clean.
     */
    public static void mark(LivingEntity target, int style, int ticks) {
        boolean boss = com.projectzero.combat.BossAffinity.isBoss(target);
        int flags = style | (boss ? 0x80 : 0);
        ModNetwork.sendToTrackingEntity(target, new SkillVisualPacket(target.getId(),
                ClientSkillVisuals.Kind.MARK.ordinal(), flags << 24, boss ? ticks / 3 : ticks));
    }

    /** Once per cast, after a hit: camera shake for heavy hits, plus a punch-in for finishers. */
    public static void casterFeel(ServerPlayer caster, Weight w) {
        if (w == Weight.LIGHT || !HitFeelLayers.on(caster, HitFeelLayers.FLASH)) return;
        ModNetwork.sendToPlayer(caster, new SkillVisualPacket(caster.getId(),
                ClientSkillVisuals.Kind.SHAKE.ordinal(), 0, w == Weight.HEAVY ? 4 : 6));
        if (w == Weight.FINISHER) {
            ModNetwork.sendToPlayer(caster, new SkillVisualPacket(caster.getId(),
                    ClientSkillVisuals.Kind.PUNCH.ordinal(), 0, 6));
        }
    }

    /** A heavy ground impact shakes the view of nearby players, including observers of the slam. */
    public static void groundImpact(ServerPlayer caster, Vec3 center, double radius) {
        double radiusSqr = radius * radius;
        for (ServerPlayer viewer : caster.serverLevel().players()) {
            if (viewer.distanceToSqr(center) > radiusSqr) continue;
            ModNetwork.sendToPlayer(viewer, new SkillVisualPacket(viewer.getId(),
                    ClientSkillVisuals.Kind.SHAKE.ordinal(), 0, 5));
        }
    }

    /** A crescent slash arc swept around the caster, facing where they look. */
    public static void slash(ServerPlayer caster, int rgb, int ticks) {
        ModNetwork.sendToTrackingAndSelf(caster, new SkillVisualPacket(caster.getId(),
                ClientSkillVisuals.Kind.SLASH.ordinal(), rgb, ticks));
    }

    /** Layered melee hit feel without weapon details (rim, smear and embers left out). */
    public static void meleeImpact(ServerPlayer attacker, LivingEntity target, Weight w, boolean guarded) {
        meleeImpact(attacker, target, w, guarded, ItemStack.EMPTY, null, null);
    }

    /**
     * Layered melee hit feel (DESIGN-DOCUMENT.md §26a Task 5, §29b the heavy hit recipe):
     * unguarded hits get the victim's flinch and hitstop (layer 1), white flash then a hot or dusty rim
     * on heavy hits (layer 2), blood (layer 3, client side), and directional sparks, a smear along the
     * edge's path and falling embers or chips (layer 4). Guarded hits play only the block sound and sparks.
     */
    public static void meleeImpact(ServerPlayer attacker, LivingEntity target, Weight w, boolean guarded,
                                   ItemStack weapon, WeaponClass wc, MoveDef move) {
        ServerLevel level = attacker.serverLevel();
        Strike strike = com.projectzero.combat.ShieldRules.isBashHitThisTick(target) ? Strike.BLUNT : Strike.of(wc, weapon, move);
        Vec3 at = target.position().add(0, target.getBbHeight() * 0.55, 0);
        if (guarded) {
            RandomSource rnd = level.random;
            Vec3 dir = at.subtract(attacker.getEyePosition());
            dir = dir.lengthSqr() < 1.0E-4 ? attacker.getLookAngle() : dir.normalize();
            if (HitFeelLayers.on(attacker, HitFeelLayers.SPARKS)) {
                for (int i = 0; i < 6; i++) {
                    Vec3 v = dir.add((rnd.nextDouble() - 0.5) * 0.9, rnd.nextDouble() * 0.5, (rnd.nextDouble() - 0.5) * 0.9).normalize();
                    level.sendParticles(Fx.spark(0xFFDFA0, 1.0F), at.x, at.y, at.z, 0, v.x, v.y, v.z,
                            0.3 + rnd.nextDouble() * 0.2);
                }
            }
            HitSounds.guarded(level, attacker, target, strike, w, SoundSource.PLAYERS, 1.0F);
            return;
        }
        int sparkColor = switch (w) {
            case LIGHT -> 0xE8F4FF;
            case HEAVY -> 0xFFD27D;
            case FINISHER -> 0xFFE6A3;
        };
        Rim rim = w == Weight.LIGHT || wc == null ? Rim.NONE : (cuts(wc) ? Rim.HOT : Rim.DUST);
        impact(attacker, target, sparkColor, w, rim);
        HitSounds.body(level, attacker, target, strike, w, SoundSource.PLAYERS, 1.0F);
        if (HitFeelLayers.on(attacker, HitFeelLayers.SPARKS)) {
            Vec3 dir = at.subtract(attacker.getEyePosition());
            dir = dir.lengthSqr() < 1.0E-4 ? attacker.getLookAngle() : dir.normalize();
            smear(level, at, dir, w, edgeColor(weapon), move);
            if (rim != Rim.NONE) debris(level, at, dir, w, rim);
        }
        // Pause attacker's pose timer for Weight.stop ticks (hitstop).
        if (HitFeelLayers.on(attacker, HitFeelLayers.REACTION)) {
            ModNetwork.sendToTrackingAndSelf(attacker, new SkillVisualPacket(attacker.getId(),
                    ClientSkillVisuals.Kind.HITSTOP.ordinal(), 0, w.stop));
        }
    }

    /** Weapons whose heavy hits leave a red-hot rim and embers; the rest are blunt (dust rim, chips). */
    public static boolean cuts(WeaponClass wc) {
        return switch (wc) {
            case FIST, HAMMER, MACE, GAUNTLET, STAFF, WAND, TOOL, IMPROVISED -> false;
            default -> true;
        };
    }

    /**
     * The bright streak along the edge's path, drawn for a couple of ticks: along the thrust for line
     * moves, upright for overheads and plunges, a slightly tilted sweep for everything else.
     */
    private static void smear(ServerLevel level, Vec3 at, Vec3 dir, Weight w, int rgb, MoveDef move) {
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : flat.normalize();
        Vec3 axis;
        double back;
        String pose = move == null || move.pose() == null ? "" : move.pose().name();
        if (move != null && (move.plunge() || pose.contains("OVERHEAD") || pose.contains("SLAM")
                || pose.contains("CLEAVE") || pose.contains("CHOP"))) {
            axis = new Vec3(0, -1, 0).add(flat.scale(0.25)).normalize();
            back = 0.6;
        } else if (move != null && move.shape() != null && move.shape().kind() == HitShape.Kind.LINE) {
            axis = dir;
            back = 0.75;
        } else {
            axis = new Vec3(-flat.z, -0.35, flat.x).normalize();
            back = 0.6;
        }
        int points = 7 + w.ordinal() * 2;
        double length = 1.0 + w.ordinal() * 0.3;
        float size = 1.0F + w.ordinal() * 0.35F;
        Vec3 start = at.subtract(axis.scale(length * back)).subtract(dir.scale(0.25));
        for (int i = 0; i < points; i++) {
            double f = i / (double) (points - 1);
            Vec3 p = start.add(axis.scale(length * f));
            // Thin at both ends, widest just past the middle, like a smeared edge.
            float taper = (float) Math.sin(Math.PI * Math.min(1.0, f * 1.15));
            level.sendParticles(Fx.streak(rgb, size * (0.35F + 0.65F * taper)), p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    /** Embers (cuts) or grit chips (blunt) thrown up and away, then falling with gravity. */
    private static void debris(ServerLevel level, Vec3 at, Vec3 dir, Weight w, Rim rim) {
        RandomSource rnd = level.random;
        int n = w == Weight.FINISHER ? 7 : 4;
        int rgb = rim == Rim.HOT ? 0xFF8A2A : 0x9C8F80;
        for (int i = 0; i < n; i++) {
            Vec3 v = dir.scale(0.6).add((rnd.nextDouble() - 0.5) * 0.8, 0.6 + rnd.nextDouble() * 0.5,
                    (rnd.nextDouble() - 0.5) * 0.8).normalize();
            level.sendParticles(Fx.shard(rgb, 0.8F + rnd.nextFloat() * 0.5F), at.x, at.y, at.z, 0, v.x, v.y, v.z,
                    0.18 + rnd.nextDouble() * 0.12);
        }
    }

    /** The smear's colour from the weapon's material: steel white unless the item id says otherwise. */
    public static int edgeColor(ItemStack weapon) {
        if (weapon == null || weapon.isEmpty()) return 0xF2F6FA;
        String id = BuiltInRegistries.ITEM.getKey(weapon.getItem()).getPath();
        if (id.contains("wyvern")) return 0xFF8A3C;
        if (id.contains("bone")) return 0xEFE6CC;
        if (id.contains("gold")) return 0xFFD86A;
        if (id.contains("diamond")) return 0xA6F4FF;
        if (id.contains("netherite")) return 0xA89AA6;
        if (id.contains("crystal") || id.contains("mana")) return 0x9FE8FF;
        if (id.contains("wood")) return 0xD2AE7C;
        if (id.contains("stone")) return 0xC4C4C4;
        return 0xF2F6FA;
    }
}
