package com.projectzero.magic;

import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.enemy.SlingStoneEntity;
import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.ParryFeedbackPacket;
import com.projectzero.network.WardStatePacket;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lattice Ward, Perfect Ward, Ward Break and Mana Skin (MAGIC-COMBAT-PLAN §5a, §5b, §5d).
 * Panels persist between raises, so a broken shell stays open until it regrows: a ward fight is
 * a mana race. Server-authoritative; clients draw what {@link WardStatePacket} says.
 */
public final class WardService {
    private WardService() {}

    public static final class WardState {
        boolean warding;
        long startTick = -100L;
        long lastDownPacket = -100L;
        long lastHitTick = -100L;
        long lastRegrowTick = -100L;
        /** Game time a broken shell starts to mend again. */
        long reformTick = -100L;
        /** The blow that got past the shell this tick, and the share of it that did. */
        @Nullable DamageSource leakSource;
        long leakTick = -100L;
        float leakShare = 1F;
        boolean caught;
        double[] panels = new double[0];
        double panelMax;
    }

    private static final Map<UUID, WardState> STATES = new ConcurrentHashMap<>();

    public static boolean isWarding(ServerPlayer player) {
        WardState s = STATES.get(player.getUUID());
        return s != null && s.warding;
    }

    public static void clear(ServerPlayer player) {
        STATES.remove(player.getUUID());
    }

    public static void clearAll() {
        STATES.clear();
    }

    private static WardState state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new WardState());
    }

    private static int panelCount(ServerPlayer player, CastService.Catalyst cat) {
        if (!cat.wand()) return MagicRules.STAFF_PANELS;
        return MagicRules.WAND_PANELS + (FocusItem.active(player) == FocusItem.Kind.ORB ? MagicRules.ORB_BONUS_PANELS : 0);
    }

    /** Re-sizes the shell to the held catalyst, keeping damage where the count is unchanged. */
    private static void fit(ServerPlayer player, WardState s, CastService.Catalyst cat) {
        int count = panelCount(player, cat);
        double max = MagicRules.panelHp(SkillService.maxMana(player))
                * (FocusItem.active(player) == FocusItem.Kind.ORB ? MagicRules.ORB_PANEL_HP_MULT : 1.0)
                * com.projectzero.magic.armor.MageArmor.panelHpMult(player);
        if (s.panels.length != count) {
            s.panels = new double[count];
            Arrays.fill(s.panels, max);
        } else if (Math.abs(max - s.panelMax) > 1.0E-3 && s.panelMax > 0) {
            for (int i = 0; i < count; i++) s.panels[i] = s.panels[i] / s.panelMax * max;
        }
        s.panelMax = max;
    }

    // ---- input ----

    public static void handle(ServerPlayer player, boolean down) {
        if (!player.isAlive() || player.isSpectator()) return;
        WardState s = state(player);
        long now = player.serverLevel().getGameTime();
        if (!down) {
            drop(player, s, now);
            return;
        }
        if (now - s.lastDownPacket < MagicRules.WARD_PACKET_MIN_INTERVAL_TICKS || s.warding) return;
        s.lastDownPacket = now;
        CastService.Catalyst cat = CastService.catalyst(player);
        if (!cat.present() || CastService.isLocked(player) || CastService.isCasting(player)) return;
        if (cat.test() && !TestWandItem.canUse(player)) return;
        fit(player, s, cat);
        if (allBroken(s)) {
            int seconds = (int) Math.max(1, Math.ceil((s.reformTick - now + MagicRules.PANEL_REGROW_INTERVAL_TICKS) / 20.0));
            player.displayClientMessage(Component.translatable("magic.projectzero.ward_reforming", seconds)
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        s.warding = true;
        s.startTick = now;
        s.caught = false;
        broadcast(player, s, WardStatePacket.EVENT_RAISE, 0);
        // TODO(sound): our own hex-panel unfold.
        player.serverLevel().playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.PLAYERS, 0.6F, 1.5F);
    }

    private static void drop(ServerPlayer player, WardState s, long now) {
        if (!s.warding) return;
        s.warding = false;
        // A Perfect Ward attempt that caught nothing costs a little mana: spamming has a price (§5b).
        int window = MagicRules.perfectWardTicks(MagicRules.sensePoints(player), CastService.catalyst(player).wand());
        if (!s.caught && now - s.startTick <= window + 2 && !CastService.catalyst(player).free()) {
            spendMana(player, MagicRules.WARD_WHIFF_MANA);
        }
        broadcast(player, s, WardStatePacket.EVENT_DROP, 0);
    }

    // ---- tick ----

    public static void tick(ServerPlayer player) {
        WardState s = STATES.get(player.getUUID());
        if (s == null) return;
        long now = player.serverLevel().getGameTime();
        CastService.Catalyst cat = CastService.catalyst(player);
        if (s.warding && (!cat.present() || CastService.isLocked(player))) {
            drop(player, s, now);
        }
        // Mend the worst panel a step at a time after a quiet moment; slower while the ward is up.
        int interval = MagicRules.PANEL_REGROW_INTERVAL_TICKS * (s.warding ? MagicRules.PANEL_REGROW_RAISED_MULT : 1);
        if (s.panels.length > 0 && now >= s.reformTick && now - s.lastHitTick >= MagicRules.PANEL_REGROW_DELAY_TICKS
                && now - s.lastRegrowTick >= interval) {
            int worst = -1;
            for (int i = 0; i < s.panels.length; i++) {
                if (s.panels[i] < s.panelMax - 1.0E-3 && (worst < 0 || s.panels[i] < s.panels[worst])) worst = i;
            }
            if (worst >= 0) {
                s.panels[worst] = Math.min(s.panelMax, s.panels[worst] + s.panelMax * MagicRules.PANEL_REGROW_FRACTION);
                s.lastRegrowTick = now;
                broadcast(player, s, WardStatePacket.EVENT_REGROW, worst);
            }
        }
    }

    // ---- hits ----

    /** Runs before parry and the affinity hooks: i-frames, then the ward. */
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (CastService.hasIframes(player)) {
            event.setCanceled(true);
            return;
        }
        if (StanceService.absorb(player, event)) {
            event.setCanceled(true);
            return;
        }
        if (WardingSpells.mirror(player, event)) {
            event.setCanceled(true);
            return;
        }
        WardState s = STATES.get(player.getUUID());
        if (s == null || !s.warding) return;
        Vec3 from = sourcePos(source);
        if (from == null) return;
        Vec3 look = player.getLookAngle();
        Vec3 lookXZ = new Vec3(look.x, 0, look.z);
        Vec3 toSrc = new Vec3(from.x - player.getX(), 0, from.z - player.getZ());
        if (lookXZ.lengthSqr() < 1.0E-5 || toSrc.lengthSqr() < 1.0E-5) return;
        lookXZ = lookXZ.normalize();
        toSrc = toSrc.normalize();
        if (lookXZ.dot(toSrc) < MagicRules.WARD_CONE_DOT) return;
        // Grabs and starvation-type damage ignore wards; everything else in the cone meets the shell.
        if (source.is(DamageTypeTags.BYPASSES_SHIELD) && !source.is(DamageTypeTags.IS_PROJECTILE)) return;

        long now = player.serverLevel().getGameTime();
        CastService.Catalyst cat = CastService.catalyst(player);
        int window = MagicRules.perfectWardTicks(MagicRules.sensePoints(player), cat.wand());
        if (now - s.startTick <= window) {
            event.setCanceled(true);
            perfectWard(player, s, source, event.getAmount());
            return;
        }

        // Which panel takes it: the shell spans the front arc, left to right.
        double angle = Math.toDegrees(Math.atan2(lookXZ.x * toSrc.z - lookXZ.z * toSrc.x, lookXZ.dot(toSrc)));
        double half = MagicRules.WARD_ARC_DEGREES / 2.0;
        int count = s.panels.length;
        int panel = (int) Math.floor((angle + half) / MagicRules.WARD_ARC_DEGREES * count);
        panel = Math.max(0, Math.min(count - 1, panel));
        if (s.panels[panel] <= 0) {
            // That part of the shell is open: the hit goes through. Neighbours cover a broken centre on small shells.
            int alt = nearestIntact(s, panel);
            if (alt < 0 || Math.abs(alt - panel) > 1 || count > MagicRules.WAND_PANELS) return;
            panel = alt;
        }
        double mult = typeMult(source);
        double absorbed = event.getAmount() * mult;
        // A blow stronger than the panel breaks it, cracks the panels beside it, and the rest reaches the caster.
        double excess = Math.max(0, absorbed - s.panels[panel]);
        double leaked = excess;
        if (excess > 0) {
            for (int side = -1; side <= 1; side += 2) {
                int i = panel + side;
                if (i < 0 || i >= count || s.panels[i] <= 0) continue;
                double taken = Math.min(s.panels[i], excess * MagicRules.PANEL_CRACK_SHARE);
                s.panels[i] -= taken;
                leaked -= taken;
            }
        }
        boolean pierced = leaked / mult >= MagicRules.WARD_LEAK_MIN;
        if (pierced) {
            s.leakSource = source;
            s.leakTick = now;
            s.leakShare = (float) Math.min(1.0, leaked / absorbed);
            absorbed -= leaked;
        } else {
            event.setCanceled(true);
        }
        double cost = MagicRules.WARD_MANA_PER_DAMAGE * absorbed;
        s.caught = true;
        s.lastHitTick = now;
        boolean outOfMana = false;
        if (!cat.free()) {
            PlayerSkills data = SkillService.get(player);
            if (data.rawMana() < cost) outOfMana = true;
            data.setMana(Math.max(0, data.rawMana() - cost), SkillService.maxMana(player));
            SkillService.set(player, data);
            // Real damage soaked from a hostile counts toward attunement (§10d).
            if (source.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) MageProgress.wardAbsorbed(player, cost);
        }
        s.panels[panel] -= Math.min(absorbed, s.panels[panel]);
        ServerLevel level = player.serverLevel();
        Vec3 at = player.getEyePosition().add(lookXZ.scale(0.9)).add(0, -0.3, 0);
        int rgb = MagicElement.ARCANE.edge;
        // Mana pulled from the caster into the panel (§9e).
        level.sendParticles(Fx.inflow(rgb, 0.6F), at.x, at.y, at.z, 3, 0.25, 0.25, 0.25, 0.0);
        if (s.panels[panel] <= 0) {
            s.panels[panel] = 0;
            broadcast(player, s, pierced ? WardStatePacket.EVENT_PIERCE : WardStatePacket.EVENT_SHATTER, panel);
            level.sendParticles(Fx.shard(rgb, 1.0F), at.x, at.y, at.z, 6, 0.3, 0.3, 0.3, 0.12);
            // TODO(sound): our own panel shatter.
            level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.8F, 1.3F);
            if (pierced) {
                level.playSound(null, at.x, at.y, at.z, SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 0.9F, 0.7F);
                level.sendParticles(Fx.shard(rgb, 1.2F), at.x, at.y, at.z, 10, 0.2, 0.2, 0.2, 0.25);
            }
            thorns(player, source.getEntity(), absorbed, at);
        } else {
            broadcast(player, s, WardStatePacket.EVENT_HIT, panel);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.9F, 1.2F);
        }
        Entity attacker = source.getEntity();
        ModNetwork.sendToPlayer(player, new ParryFeedbackPacket(player.getId(), attacker != null ? attacker.getId() : -1,
                ParryFeedbackPacket.KIND_BLOCK, 2));
        if (outOfMana || allBroken(s)) wardBreak(player, s);
    }

    /** Cuts the blow that broke through this tick down to the share the shell did not stop. */
    public static float leaked(ServerPlayer player, DamageSource source, float amount) {
        WardState s = STATES.get(player.getUUID());
        if (s == null || s.leakSource != source || s.leakTick != player.serverLevel().getGameTime()) return amount;
        s.leakSource = null;
        return amount * s.leakShare;
    }

    private static void perfectWard(ServerPlayer player, WardState s, DamageSource source, float amount) {
        s.caught = true;
        ServerLevel level = player.serverLevel();
        Entity direct = source.getDirectEntity();
        Entity attacker = source.getEntity();
        Vec3 back = attacker != null ? attacker.getEyePosition().subtract(player.getEyePosition())
                : player.getLookAngle();
        double mult = MagicRules.PERFECT_WARD_REFLECT;
        if (!returnProjectile(player, direct, attacker, back, amount, mult)
                && attacker instanceof LivingEntity melee && direct == attacker) {
            // Melee: a mana pulse knocks the attacker back with parry poise damage (§5b).
            melee.knockback(MagicRules.PERFECT_WARD_KNOCKBACK, player.getX() - melee.getX(), player.getZ() - melee.getZ());
            PoiseService.parried(melee, player);
        }
        // Spell beams split around you (no damage) by the cancel itself.
        Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(0.9)).add(0, -0.3, 0);
        level.sendParticles(Fx.glow(0xFFFFFF, 2.2F), at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(Fx.rune(MagicElement.ARCANE.edge, 1.0F), at.x, at.y, at.z, 8, 0.4, 0.4, 0.4, 0.08);
        // TODO(sound): our own crystalline ring.
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.9F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.5F, 1.9F);
        broadcast(player, s, WardStatePacket.EVENT_PERFECT, 0);
        ModNetwork.sendToPlayer(player, new ParryFeedbackPacket(player.getId(), attacker != null ? attacker.getId() : -1,
                ParryFeedbackPacket.KIND_PARRY, 4));
        player.displayClientMessage(Component.translatable("magic.projectzero.perfect_ward").withStyle(ChatFormatting.AQUA), true);
        com.projectzero.magic.armor.MageArmor.onPerfectWard(player, attacker instanceof LivingEntity le ? le : null);
        MagicLessons.perfectWard(player);
        com.projectzero.magic.tower.CircleTrialService.perfectWard(player);
    }

    /**
     * Sends a projectile back toward {@code back} (Perfect Ward, Mirror Ward). Returns false if
     * {@code direct} is not a projectile.
     */
    static boolean returnProjectile(ServerPlayer player, @Nullable Entity direct, @Nullable Entity attacker, Vec3 back,
                                    float amount, double mult) {
        ServerLevel level = player.serverLevel();
        if (direct instanceof SpellProjectileEntity bolt) {
            bolt.reflect(player, back, mult);
        } else if (direct instanceof SlingStoneEntity stone) {
            SlingStoneEntity sent = new SlingStoneEntity(level, player, (float) (stone.damage() * mult), false,
                    stone.knockbackStrength());
            sent.setPos(stone.getX(), stone.getY(), stone.getZ());
            sent.shoot(back.x, back.y + back.horizontalDistance() * 0.08, back.z, 1.4F, 0.0F);
            level.addFreshEntity(sent);
            stone.discard();
        } else if (direct instanceof AbstractArrow arrow) {
            Arrow sent = new Arrow(EntityType.ARROW, level);
            sent.setOwner(player);
            sent.setPos(arrow.getX(), arrow.getY(), arrow.getZ());
            sent.setBaseDamage(arrow.getBaseDamage() * mult);
            sent.shoot(back.x, back.y, back.z, 2.0F, 0.0F);
            sent.pickup = AbstractArrow.Pickup.DISALLOWED;
            level.addFreshEntity(sent);
            arrow.discard();
        } else if (direct instanceof Projectile other && attacker instanceof LivingEntity shooter) {
            other.discard();
            shooter.hurt(player.damageSources().indirectMagic(player, player), (float) (amount * mult));
        } else {
            return false;
        }
        return true;
    }

    /** Every panel broke or mana hit zero: the caster is staggered (§5a). */
    /** Thorned Lattice (Circle IV+, §5): a panel that breaks throws its shards at whoever broke it. */
    private static void thorns(ServerPlayer player, @Nullable Entity attacker, double absorbed, Vec3 at) {
        if (CircleRank.of(player) < MagicRules.THORNED_LATTICE_CIRCLE || !(attacker instanceof LivingEntity target)
                || !MagicDamage.canHit(player, target) || target.distanceToSqr(player) > 24 * 24) return;
        double dmg = Math.min(MagicRules.THORN_DAMAGE_CAP, absorbed * MagicRules.THORN_DAMAGE_FRACTION);
        ModNetwork.sendToTrackingAndSelf(player, new com.projectzero.network.SpellFxPacket(com.projectzero.network.SpellFxPacket.KIND_ARC,
                at.x, at.y, at.z, target.getX(), target.getY(0.6), target.getZ(), 0.06F, MagicElement.ARCANE.edge, 5, 0));
        MagicDamage.hit(player, target, dmg, 2.0, MagicElement.ARCANE, null, com.projectzero.skills.HitJuice.Weight.LIGHT);
    }

    private static void wardBreak(ServerPlayer player, WardState s) {
        s.warding = false;
        Arrays.fill(s.panels, 0);
        s.reformTick = player.serverLevel().getGameTime() + MagicRules.WARD_REFORM_TICKS;
        CastService.lock(player, MagicRules.WARD_BREAK_STAGGER_TICKS);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, MagicRules.WARD_BREAK_STAGGER_TICKS, 3, false, false));
        ServerLevel level = player.serverLevel();
        Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(0.8));
        level.sendParticles(Fx.shard(MagicElement.ARCANE.edge, 1.2F), at.x, at.y, at.z, 20, 0.5, 0.5, 0.5, 0.2);
        // TODO(sound): our own glass burst.
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
        broadcast(player, s, WardStatePacket.EVENT_BREAK, 0);
        // Screen-edge cracks for the warder (§9e).
        com.projectzero.network.ModNetwork.sendToPlayer(player, new com.projectzero.network.SpellFxPacket(
                com.projectzero.network.SpellFxPacket.KIND_CRACK, 0, 0, 0, 0, 0, 0, 1.0F, MagicElement.ARCANE.edge, 30, 0));
        player.displayClientMessage(Component.translatable("magic.projectzero.ward_break").withStyle(ChatFormatting.RED), true);
    }

    /** Panels take physical hits harder: Slash and Pierce ×1.5, Blunt ×2, magic ×1 (§5a). */
    static double typeMult(DamageSource source) {
        if (source.is(DamageTypeTags.WITCH_RESISTANT_TO)) return 1.0; // magic, indirect magic, sonic boom
        if (source.is(DamageTypeTags.IS_PROJECTILE)) return MagicRules.WARD_PHYSICAL_MULT;
        if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION)) return 1.0;
        Entity attacker = source.getEntity();
        if (attacker instanceof LivingEntity living && source.getDirectEntity() == attacker) {
            DamageTag tag = DamageTag.physicalFor(WeaponClassRules.classifyByItemType(living.getMainHandItem()));
            return tag == DamageTag.BLUNT ? MagicRules.WARD_BLUNT_MULT : MagicRules.WARD_PHYSICAL_MULT;
        }
        return 1.0;
    }

    private static @Nullable Vec3 sourcePos(DamageSource source) {
        Vec3 pos = source.getSourcePosition();
        if (pos == null && source.getEntity() != null) pos = source.getEntity().position();
        return pos;
    }

    private static int nearestIntact(WardState s, int from) {
        int best = -1;
        for (int i = 0; i < s.panels.length; i++) {
            if (s.panels[i] > 0 && (best < 0 || Math.abs(i - from) < Math.abs(best - from))) best = i;
        }
        return best;
    }

    private static boolean allBroken(WardState s) {
        if (s.panels.length == 0) return false;
        for (double p : s.panels) if (p > 0) return false;
        return true;
    }

    private static void spendMana(ServerPlayer player, double amount) {
        PlayerSkills data = SkillService.get(player);
        data.setMana(Math.max(0, data.rawMana() - amount), SkillService.maxMana(player));
        SkillService.set(player, data);
    }

    private static void broadcast(ServerPlayer player, WardState s, int event, int panel) {
        byte[] hp = new byte[s.panels.length];
        for (int i = 0; i < hp.length; i++) {
            hp[i] = (byte) Math.round(Math.max(0, Math.min(1, s.panels[i] / Math.max(1.0E-3, s.panelMax))) * 255);
        }
        ModNetwork.sendToTrackingAndSelf(player, new WardStatePacket(player.getId(), s.warding, hp, event, panel,
                MagicElement.ARCANE.ordinal()));
    }

    // ---- Mana Skin (§5d) ----

    /** After armor: a learned Mana Skin soaks damage from a pool worth 10% of max mana. */
    public static void onLivingDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CastState cs = CastService.state(player);
        long now = player.serverLevel().getGameTime();
        cs.lastHurtTick = now;
        if (!SkillService.get(player).hasLearned(MagicSpells.MANA_SKIN)) return;
        double max = SkillService.maxMana(player) * MagicRules.MANA_SKIN_FRACTION * com.projectzero.magic.armor.MageArmor.manaSkinMult(player);
        if (cs.manaSkin < 0) cs.manaSkin = max;
        if (cs.manaSkin <= 0) return;
        double absorbed = Math.min(cs.manaSkin, event.getAmount());
        cs.manaSkin -= absorbed;
        event.setAmount((float) (event.getAmount() - absorbed));
        // A faint sheen on the hit (§5d).
        player.serverLevel().sendParticles(Fx.glow(MagicElement.ARCANE.edge, 1.3F), player.getX(),
                player.getY() + player.getBbHeight() * 0.6, player.getZ(), 2, 0.3, 0.4, 0.3, 0.0);
    }

    /** Refills the Mana Skin pool after a while out of combat. */
    public static void tickManaSkin(ServerPlayer player) {
        CastState cs = CastService.peek(player);
        if (cs == null || player.tickCount % 20 != 0) return;
        double max = SkillService.maxMana(player) * MagicRules.MANA_SKIN_FRACTION * com.projectzero.magic.armor.MageArmor.manaSkinMult(player);
        if (player.serverLevel().getGameTime() - cs.lastHurtTick >= MagicRules.MANA_SKIN_RECHARGE_TICKS) cs.manaSkin = max;
    }
}
