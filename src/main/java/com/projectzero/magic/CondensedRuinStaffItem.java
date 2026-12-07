package com.projectzero.magic;

import com.projectzero.config.ServerConfig;
import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Staff of Condensed Ruin (our own design, owner 2026-12-07): a staff that packs mana until it ruins
 * the land. Summoned by the Mystic-arts spell Condensed Ruin (it fades when you switch away) or taken
 * from the creative tab. Sneak + right-click cycles three modes, shown on the action bar:
 * <ul>
 *   <li><b>Grand Detonation</b> (default): hold to charge. Circles line up along your sight to the target
 *       and a great circle opens on the ground there; full in 1 s, then a thin beam shows it is ready.
 *       Release: an ultimate's crater (radius ~110 at level 200), the camera pulls far back, and the
 *       thrown ground rains back down round it.</li>
 *   <li><b>Scatter Barrage</b>: while held, a burst every 3 ticks from small circles round the staff,
 *       flung in a cone at your gaze; each blows a small crater.</li>
 *   <li><b>Ruin Beam</b>: while held, a beam from a circle before the staff with a glowing sphere at its
 *       tip. Thin at first, after 35 ticks it swells ×1.026 a tick up to radius 35. It bores through all it
 *       touches to full range, and its damage on one target multiplies ×1.5 every second.</li>
 * </ul>
 * Damage maps the source idea (a share of maximum mana) onto our smaller mana pool. Every terrain
 * protection and the gamerule {@code projectzero:magicTerrain.condensedRuin} apply.
 */
public class CondensedRuinStaffItem extends Item {
    public static final int GRAND = 0, SCATTER = 1, BEAM = 2;
    private static final String[] MODE_KEYS = {"grand", "scatter", "beam"};
    private static final int CORE = 0xFFE0C8;
    private static int RGB = 0xFF5A3C;

    /** Each mode has its own colour (server options colorGrand / colorScatter / colorBeam). */
    private static int color(int mode) {
        return switch (mode) {
            case SCATTER -> ServerConfig.color(ServerConfig.RUIN_COLOR_SCATTER, 0xFFA531);
            case BEAM -> ServerConfig.color(ServerConfig.RUIN_COLOR_BEAM, 0xC46BFF);
            default -> ServerConfig.color(ServerConfig.RUIN_COLOR_GRAND, 0xFF5A3C);
        };
    }
    private static final MagicElement EL = MagicElement.ARCANE;

    /** Ruin Beam: the target it is on and since when (damage ramps ×1.5 a second on one target). */
    private record Lock(int target, long since) {}

    private static final Map<UUID, Lock> LOCKS = new HashMap<>();

    public CondensedRuinStaffItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    // ---- mode and summon tags ----

    private static CompoundTag tag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static int mode(ItemStack stack) {
        return Math.floorMod(tag(stack).getInt("RuinMode"), 3);
    }

    private static void setMode(ItemStack stack, int mode) {
        CompoundTag t = tag(stack);
        t.putInt("RuinMode", mode);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    private static boolean summoned(ItemStack stack) {
        return tag(stack).getBoolean("Summoned");
    }

    // ---- use ----

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        // A pose per mode: raised overhead to condense, braced for the barrage, levelled for the beam.
        return switch (mode(stack)) {
            case SCATTER -> UseAnim.CROSSBOW;
            case BEAM -> UseAnim.BOW;
            default -> UseAnim.SPEAR;
        };
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            int next = (mode(stack) + 1) % 3;
            setMode(stack, next);
            if (player instanceof ServerPlayer p) {
                p.displayClientMessage(Component.translatable("item.projectzero.condensed_ruin_staff.mode." + MODE_KEYS[next])
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
                p.serverLevel().playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.7F, 0.6F + 0.2F * next);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (mode(stack) == GRAND && player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (player instanceof ServerPlayer p) LOCKS.remove(p.getUUID());
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!(entity instanceof ServerPlayer p)) return;
        int held = getUseDuration(stack, entity) - remaining;
        RGB = color(mode(stack));
        switch (mode(stack)) {
            case SCATTER -> scatter(p, held);
            case BEAM -> beam(p, held);
            default -> charge(p, held);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (!(entity instanceof ServerPlayer p)) return;
        LOCKS.remove(p.getUUID());
        int held = getUseDuration(stack, entity) - remaining;
        RGB = color(GRAND);
        if (mode(stack) == GRAND && held >= MagicRules.RUIN_CHARGE_TICKS) detonate(p);
    }

    // ---- shared ----

    private static double maxMana(ServerPlayer p) {
        return SkillService.maxMana(p);
    }

    /** Spends {@code amount} mana; false (and stops the staff) if there is not enough. Creative pays nothing. */
    private static boolean pay(ServerPlayer p, double amount) {
        if (p.isCreative()) return true;
        double mana = SkillService.get(p).rawMana();
        if (mana < amount) {
            p.displayClientMessage(Component.translatable("magic.projectzero.condensed_ruin.no_mana").withStyle(ChatFormatting.GRAY), true);
            p.stopUsingItem();
            return false;
        }
        SkillService.setMana(p, mana - amount);
        return true;
    }

    private static int level(ServerPlayer p) {
        return MagicRules.level(p);
    }

    private static Vec3 staffTip(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? Vec3.ZERO : right.normalize();
        return p.getEyePosition().add(look.scale(1.1)).add(right.scale(0.35)).add(0, -0.15, 0);
    }

    private static void fx(ServerPlayer p, int kind, Vec3 a, Vec3 b, double width, int rgb, int ticks, int extra) {
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(kind, a.x, a.y, a.z, b.x, b.y, b.z, (float) width, rgb, ticks, extra));
    }

    /** An upright circle facing {@code dir} (no launch core). */
    private static void airCircle(ServerPlayer p, Vec3 at, Vec3 dir, double radius, int ticks) {
        fx(p, SpellFxPacket.KIND_CONJURE, at, dir, radius, RGB, ticks, EL.ordinal() | (1 << 4));
    }

    // ---- Grand Detonation ----

    private static void charge(ServerPlayer p, int held) {
        if (held % 3 != 0) return;
        ServerLevel level = p.serverLevel();
        Vec3 target = ElementBlast.farAim(p, MagicRules.aimRange());
        Vec3 tip = staffTip(p);
        Vec3 dir = target.subtract(tip);
        double dist = dir.length();
        dir = dist < 1.0E-3 ? p.getLookAngle() : dir.scale(1 / dist);
        float k = Math.min(1F, held / (float) MagicRules.RUIN_CHARGE_TICKS);
        double craterR = ElementBlast.radius(level(p), false, ElementBlast.Tier.ULT);
        // A row of turning circles along the line of sight, more of them as the charge builds.
        int n = 2 + (int) (k * 6);
        for (int i = 0; i < n; i++) {
            double s = Math.min(dist - 2, 2.5 + i * Math.max(3.0, (dist - 4) / 8.0));
            if (s <= 0) break;
            airCircle(p, tip.add(dir.scale(s)), dir, (1.2 + 1.6 * k) * (1 + i * 0.12), 5);
        }
        // The great circle on the ground at the target grows with the charge (0.95 of the crater at full).
        fx(p, SpellFxPacket.KIND_SIGIL, target.add(0, 0.1, 0), Vec3.ZERO, Math.max(3, craterR * 0.95 * k), RGB, 5, 0);
        if (held >= MagicRules.RUIN_CHARGE_TICKS) {
            // Ready: a thin beam threads every circle.
            fx(p, SpellFxPacket.KIND_BEAM, tip, target, 0.08, CORE, 4, 1);
            if (held == MagicRules.RUIN_CHARGE_TICKS || held == MagicRules.RUIN_CHARGE_TICKS + 1 || held == MagicRules.RUIN_CHARGE_TICKS + 2) {
                level.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2F, 0.5F);
                level.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0F, 0.6F);
            }
        } else if (held % 6 == 0) {
            level.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.8F, 0.4F + k * 0.8F);
            DreadSounds.charge(level, p.getEyePosition(), (float) k);
        }
        level.sendParticles(Fx.inflow(RGB, 1.0F), tip.x, tip.y, tip.z, 3, 0.4, 0.4, 0.4, 0);
        storm(p, level, target, craterR, held);
    }

    /**
     * The sky answers the charge: rain and thunder roll in (where there is weather) and visual lightning
     * strikes round the target, faster as the charge fills. Server option chargeStorm turns it off.
     */
    private static void storm(ServerPlayer p, ServerLevel level, Vec3 target, double craterR, int held) {
        if (!ServerConfig.get(ServerConfig.RUIN_CHARGE_STORM, true)) return;
        if (held == 0 && level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling() && !level.isThundering()) {
            level.setWeatherParameters(0, MagicRules.RUIN_STORM_TICKS, true, true);
        }
        int every = held >= MagicRules.RUIN_CHARGE_TICKS ? 6 : 12;
        if (held % every != 0) return;
        RandomSource rnd = level.getRandom();
        double a = rnd.nextDouble() * Math.PI * 2, d = craterR * (0.2 + rnd.nextDouble() * 0.8);
        Vec3 at = Ultimates.surfaceNear(level, target.add(Math.cos(a) * d, 0, Math.sin(a) * d));
        if (level.hasChunkAt(BlockPos.containing(at))) ElementBlast.bolt(level, at);
    }

    private static void detonate(ServerPlayer p) {
        if (p.getCooldowns().isOnCooldown(ModItemsHolder.staff())) return;
        if (!pay(p, maxMana(p) * MagicRules.RUIN_DETONATION_COST)) return;
        ServerLevel level = p.serverLevel();
        Vec3 target = Ultimates.surfaceNear(level, ElementBlast.farAim(p, MagicRules.aimRange()));
        double r = ElementBlast.radius(level(p), false, ElementBlast.Tier.ULT);
        double dmg = maxMana(p) * ServerConfig.get(ServerConfig.RUIN_GRAND_DAMAGE, MagicRules.RUIN_DETONATION_MANA_MULT);
        int cd = ServerConfig.get(ServerConfig.RUIN_COOLDOWN, 0) * 20;
        if (cd > 0) p.getCooldowns().addCooldown(ModItemsHolder.staff(), cd);
        // The far camera, the sky darkening, and the release.
        Ultimates.sky(p, target, r, EL, 70, true);
        Vec3 tip = staffTip(p);
        fx(p, SpellFxPacket.KIND_BEAM, tip, target, 1.6, RGB, 10, 3);
        level.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 0.5F);
        MagicScheduler.later(8, () -> {
            if (p.serverLevel() != level) return;
            for (LivingEntity e : Ultimates.victims(p, target, r * 0.6, r * 0.4)) {
                double near = 1.0 - Math.min(1.0, Math.sqrt(e.distanceToSqr(target)) / (r * 0.6));
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg * (0.4 + 0.6 * near), 40, EL, null, HitJuice.Weight.FINISHER));
            }
            fx(p, SpellFxPacket.KIND_FLASH, target.add(0, 1, 0), Vec3.ZERO, r, CORE, 12, 0);
            fx(p, SpellFxPacket.KIND_RING, target.add(0, 0.5, 0), new Vec3(0, 1, 0), r * 1.3, RGB, 30, 200);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, target.x, target.y + 2, target.z, 12, r * 0.25, 3, r * 0.25, 0);
            level.playSound(null, target.x, target.y, target.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 16.0F, 0.35F);
            level.playSound(null, target.x, target.y, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 16.0F, 0.4F);
            ImpactFrames.trigger(p, target);
            ElementBlast.crater(p, "condensedRuin", target, r, EL);
        });
        // The ground thrown up rains back down round the crater.
        MagicScheduler.later(30, () -> {
            if (p.serverLevel() == level) debrisRain(p, level, target, r);
        });
    }

    /** Real falling blocks of the local ground dropped from high over the crater's edge (never in towns or warded land). */
    private static void debrisRain(ServerPlayer p, ServerLevel level, Vec3 c, double r) {
        if (!BlockBlast.enabled(level, "condensedRuin") || level.getGameRules().getBoolean(BlockBlast.RULE_TERRAIN_HEAL)) return;
        RandomSource rnd = level.getRandom();
        int count = (int) Math.min(MagicRules.RUIN_RAIN_MAX, r * MagicRules.RUIN_RAIN_PER_RADIUS);
        for (int i = 0; i < count; i++) {
            int delay = rnd.nextInt(60);
            MagicScheduler.later(delay, () -> {
                double a = rnd.nextDouble() * Math.PI * 2, d = r * (0.6 + rnd.nextDouble() * 0.9);
                double x = c.x + Math.cos(a) * d, z = c.z + Math.sin(a) * d;
                BlockPos ground = BlockPos.containing(x, c.y, z);
                if (!level.hasChunkAt(ground) || level.isVillage(ground) || !level.mayInteract(p, ground)
                        || com.projectzero.gates.SealedZoneService.isProtected(level, ground, 0)) return;
                BlockPos from = BlockPos.containing(x, c.y + 30 + rnd.nextInt(40), z);
                if (!level.getBlockState(from).isAir()) return;
                BlockState st = switch (rnd.nextInt(5)) {
                    case 0 -> Blocks.COBBLESTONE.defaultBlockState();
                    case 1 -> Blocks.DIRT.defaultBlockState();
                    case 2 -> Blocks.COARSE_DIRT.defaultBlockState();
                    case 3 -> Blocks.TUFF.defaultBlockState();
                    default -> Blocks.STONE.defaultBlockState();
                };
                net.minecraft.world.entity.item.FallingBlockEntity fb = net.minecraft.world.entity.item.FallingBlockEntity.fall(level, from, st);
                fb.disableDrop();
                fb.setDeltaMovement((rnd.nextDouble() - 0.5) * 0.3, -0.4, (rnd.nextDouble() - 0.5) * 0.3);
            });
        }
    }

    // ---- Scatter Barrage ----

    private static void scatter(ServerPlayer p, int held) {
        if (held % MagicRules.RUIN_SCATTER_EVERY != 0) return;
        if (!pay(p, maxMana(p) * MagicRules.RUIN_SCATTER_COST)) return;
        ServerLevel level = p.serverLevel();
        RandomSource rnd = p.getRandom();
        Vec3 tip = staffTip(p);
        Vec3 look = p.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 up = right.cross(look).normalize();
        // One of a ring of small circles round the staff, turning as the barrage goes on.
        double a = held * 0.9;
        Vec3 origin = tip.add(right.scale(Math.cos(a) * 1.2)).add(up.scale(Math.sin(a) * 1.2));
        airCircle(p, origin, look, 0.7, 6);
        Vec3 aim = ElementBlast.farAim(p, MagicRules.aimRange());
        Vec3 dir = aim.subtract(origin).normalize();
        double spread = Math.toRadians(MagicRules.RUIN_SCATTER_CONE);
        dir = dir.add(right.scale((rnd.nextDouble() - 0.5) * 2 * spread)).add(up.scale((rnd.nextDouble() - 0.5) * 2 * spread)).normalize();
        double dmg = maxMana(p) * ServerConfig.get(ServerConfig.RUIN_SCATTER_DAMAGE, MagicRules.RUIN_SCATTER_MANA_MULT);
        double crater = ElementBlast.radius(level(p), false, ElementBlast.Tier.BOLT);
        SpellProjectileEntity shot = SpellProjectileEntity.create(level, p, EL, 0.35F, (float) dmg, 6F, 0, 90)
                .kind(SpellProjectileEntity.KIND_ORB).terrain("condensedRuin", crater)
                .onImpact(e -> {
                    Vec3 at = e.position();
                    for (LivingEntity v : Ultimates.victims(p, at, crater + 1.5, crater)) {
                        MagicDamage.hit(p, v, dmg * 0.6, 4, EL, null, HitJuice.Weight.HEAVY);
                    }
                    level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, 0.5, 0.5, 0.5, 0);
                    level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.5F, 0.6F + rnd.nextFloat() * 0.3F);
                });
        shot.setPos(origin);
        shot.setDeltaMovement(dir.scale(MagicRules.RUIN_SCATTER_SPEED));
        level.addFreshEntity(shot);
        if (held % 6 == 0) level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.9F, 0.5F);
    }

    // ---- Ruin Beam ----

    private static void beam(ServerPlayer p, int held) {
        if (!pay(p, maxMana(p) * MagicRules.RUIN_BEAM_COST_PER_TICK)) return;
        ServerLevel level = p.serverLevel();
        double lf = MagicRules.terrainLevelFactor(level(p));
        double r = held < MagicRules.RUIN_BEAM_GROW_AFTER ? MagicRules.RUIN_BEAM_START_RADIUS
                : Math.min(MagicRules.RUIN_BEAM_MAX_RADIUS * lf, MagicRules.RUIN_BEAM_START_RADIUS
                * Math.pow(MagicRules.RUIN_BEAM_GROWTH, held - MagicRules.RUIN_BEAM_GROW_AFTER));
        Vec3 tip = staffTip(p);
        Vec3 look = p.getLookAngle();
        Vec3 from = tip.add(look.scale(0.6));
        double range = MagicRules.aimRange();
        Vec3 hit = ElementBlast.farHit(p, range);
        Vec3 end = hit != null ? hit : from.add(look.scale(range));
        // Damage: a share of max mana a tick, ×1.5 for every second it has stayed on the same target.
        double base = maxMana(p) * ServerConfig.get(ServerConfig.RUIN_BEAM_DAMAGE, MagicRules.RUIN_BEAM_MANA_MULT);
        List<LivingEntity> hits = MagicSpells.beamTargets(p, from, end, Math.max(0.6, r), 32);
        long now = level.getGameTime();
        Lock lock = LOCKS.get(p.getUUID());
        if (!hits.isEmpty()) {
            LivingEntity first = hits.get(0);
            if (lock == null || lock.target() != first.getId()) {
                lock = new Lock(first.getId(), now);
                LOCKS.put(p.getUUID(), lock);
            }
        }
        double ramp = lock == null ? 1.0 : Math.pow(ServerConfig.get(ServerConfig.RUIN_BEAM_RAMP, MagicRules.RUIN_BEAM_RAMP), Math.min(12, (now - lock.since()) / 20.0));
        for (LivingEntity e : hits) {
            boolean locked = lock != null && e.getId() == lock.target();
            e.invulnerableTime = 0;
            MagicDamage.hit(p, e, base * (locked ? ramp : 1.0), 1.0, EL, null, HitJuice.Weight.LIGHT);
        }
        // The circle in front of the staff, the beam and the sphere at its tip.
        if (held % 3 == 0) airCircle(p, from, look, 1.0 + r * 0.6, 5);
        fx(p, SpellFxPacket.KIND_BEAM, from, end, Math.max(0.12, r), RGB, 3, held >= MagicRules.RUIN_BEAM_GROW_AFTER ? 3 : 1);
        level.sendParticles(Fx.glow(CORE, (float) Math.min(8.0, 1.0 + r * 0.6)), end.x, end.y, end.z, 2, r * 0.2, r * 0.2, r * 0.2, 0);
        // It bores on from where it touches, as wide as it is, all the way to its full range.
        if (hit != null && held % MagicRules.RUIN_BEAM_DIG_EVERY == 0 && BlockBlast.enabled(level, "condensedRuinBeam")) {
            double left = range - hit.distanceTo(from);
            ElementBlast.trench(p, "condensedRuinBeam", hit.subtract(look.scale(0.5)), look,
                    Math.min(MagicRules.RUIN_BEAM_DIG, left), Math.max(1.2, Math.min(r, MagicRules.BLAST_TUNNEL_MAX_RADIUS)), EL);
            if (r > MagicRules.BLAST_TUNNEL_MAX_RADIUS && held % (MagicRules.RUIN_BEAM_DIG_EVERY * 4) == 0) {
                ElementBlast.crater(p, "condensedRuinBeam", hit, r, EL);
            }
        }
        if (held % 10 == 0) {
            level.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 2.0F, 0.5F);
            level.playSound(null, end.x, end.y, end.z, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 3.0F, 0.5F);
        }
    }

    // ---- summoned staff ----

    /** The Mystic-arts spell Condensed Ruin: the staff forms in your hand. */
    static boolean summon(CastContext c) {
        ServerPlayer p = c.player();
        ItemStack held = p.getMainHandItem();
        if (held.getItem() instanceof CondensedRuinStaffItem) return false;
        if (!held.isEmpty()) {
            ItemStack moved = held.copy();
            if (!p.getInventory().add(moved)) {
                p.displayClientMessage(Component.translatable("magic.projectzero.condensed_ruin.no_room").withStyle(ChatFormatting.GRAY), true);
                return false;
            }
        }
        ItemStack staff = new ItemStack(ModItemsHolder.staff());
        CompoundTag t = new CompoundTag();
        t.putBoolean("Summoned", true);
        staff.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        p.setItemInHand(InteractionHand.MAIN_HAND, staff);
        ServerLevel level = p.serverLevel();
        fx(p, SpellFxPacket.KIND_SIGIL, p.position().add(0, 0.05, 0), Vec3.ZERO, 3.0, RGB, 30, 0);
        level.sendParticles(Fx.inflow(RGB, 1.2F), p.getX(), p.getY() + 1.2, p.getZ(), 30, 0.8, 0.6, 0.8, 0);
        level.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.PLAYERS, 1.2F, 0.5F);
        return true;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        // A summoned staff fades the moment it leaves your hand.
        if (!level.isClientSide() && summoned(stack) && entity instanceof Player pl && pl.getMainHandItem() != stack) {
            stack.setCount(0);
        }
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (summoned(stack)) entity.discard();
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.projectzero.condensed_ruin_staff.mode." + MODE_KEYS[mode(stack)])
                .withStyle(ChatFormatting.RED));
        out.add(Component.translatable("item.projectzero.condensed_ruin_staff.tip").withStyle(ChatFormatting.GRAY));
    }

    /** The registered item (kept out of the class body so the registry loads in order). */
    private static final class ModItemsHolder {
        static Item staff() {
            return com.projectzero.registry.ModItems.CONDENSED_RUIN_STAFF.get();
        }
    }
}
