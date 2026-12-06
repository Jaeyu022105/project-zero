package com.projectzero.magic.armor;

import com.projectzero.affinity.AilmentService;
import com.projectzero.equipment.EquipmentService;
import com.projectzero.equipment.PlayerAccessories;
import com.projectzero.fx.Fx;
import com.projectzero.magic.MagicDamage;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.MagicRules;
import com.projectzero.magic.MagicScheduler;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import com.projectzero.skills.HitJuice;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mage robes (MAGIC-COMBAT-PLAN §10h, M10b): what a robe piece is (set, tier, stitches, woven spell)
 * and what the pieces a player wears add up to. Per-piece stats work alone so mixing is valid; the
 * full set bonus needs the four core pieces (hat, robe, skirt, boots) of one set. The mantle and
 * cape sit in the two extra accessory slots and add a smaller element bonus.
 */
public final class MageArmor {
    private MageArmor() {}

    public static final EquipmentSlot[] CORE = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Accessory indexes of the mantle and cape (see {@link PlayerAccessories#SLOT_LAYOUT}). */
    public static final int MANTLE_INDEX = 9, CLOAK_INDEX = 10;

    // ---- one piece ----

    public static boolean isMage(ItemStack stack) {
        return stack.getItem() instanceof MageArmorItem || stack.getItem() instanceof MageGarbItem;
    }

    public static MageSet set(ItemStack stack) {
        Integer i = stack.get(ModDataComponents.MAGE_SET.get());
        return i == null ? MageSet.APPRENTICE : MageSet.byId(i);
    }

    public static boolean ascendant(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(ModDataComponents.MAGE_ASCENDANT.get()));
    }

    public static boolean battlemage(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(ModDataComponents.MAGE_BATTLEMAGE.get()));
    }

    public static boolean hood(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(ModDataComponents.MAGE_HOOD.get()));
    }

    public static List<String> stitches(ItemStack stack) {
        String raw = stack.get(ModDataComponents.MAGE_STITCHES.get());
        if (raw == null || raw.isEmpty()) return List.of();
        return Arrays.asList(raw.split(","));
    }

    public static void setStitches(ItemStack stack, List<String> list) {
        if (list.isEmpty()) stack.remove(ModDataComponents.MAGE_STITCHES.get());
        else stack.set(ModDataComponents.MAGE_STITCHES.get(), String.join(",", list));
    }

    public static @Nullable ResourceLocation woven(ItemStack stack) {
        return stack.get(ModDataComponents.WOVEN_SPELL.get());
    }

    /** 0 Hedge-mage, 1 Apprentice, 2 school, 3 Ascendant: index into the per-piece tables. */
    public static int tier(ItemStack stack) {
        MageSet s = set(stack);
        if (s == MageSet.HEDGE) return 0;
        if (!s.isSchool()) return 1;
        return ascendant(stack) ? 3 : 2;
    }

    /** A fresh piece of {@code set}: carries the set's cloth colour as its dye. */
    public static ItemStack create(Item item, MageSet set) {
        ItemStack stack = new ItemStack(item);
        applySet(stack, set);
        return stack;
    }

    /**
     * Converts a piece to {@code set}, keeping its stitches, woven spell and flags. Its colour follows
     * the new set unless the player dyed it themselves.
     */
    public static void applySet(ItemStack stack, MageSet set) {
        MageSet old = set(stack);
        DyedItemColor dye = stack.get(DataComponents.DYED_COLOR);
        boolean ownDye = dye != null && stack.has(ModDataComponents.MAGE_SET.get()) && (dye.rgb() & 0xFFFFFF) != old.cloth;
        stack.set(ModDataComponents.MAGE_SET.get(), set.ordinal());
        if (!ownDye) stack.set(DataComponents.DYED_COLOR, new DyedItemColor(set.cloth, false));
    }

    public static ItemStack randomEarlyPiece(RandomSource r) {
        Item[] items = coreItems();
        MageSet set = r.nextFloat() < 0.6F ? MageSet.HEDGE : MageSet.APPRENTICE;
        return create(items[r.nextInt(items.length)], set);
    }

    public static ItemStack randomSchoolPiece(RandomSource r) {
        Item[] items = coreItems();
        MageSet[] all = MageSet.values();
        MageSet set = all[2 + r.nextInt(all.length - 2)];
        return create(items[r.nextInt(items.length)], set);
    }

    public static Item[] coreItems() {
        return new Item[]{ModItems.MAGE_HAT.get(), ModItems.MAGE_ROBE.get(), ModItems.MAGE_SKIRT.get(), ModItems.MAGE_BOOTS.get()};
    }

    public static Item[] allItems() {
        return new Item[]{ModItems.MAGE_HAT.get(), ModItems.MAGE_ROBE.get(), ModItems.MAGE_SKIRT.get(), ModItems.MAGE_BOOTS.get(),
                ModItems.MAGE_MANTLE.get(), ModItems.MAGE_CLOAK.get()};
    }

    private static double secondaryMult(ItemStack stack) {
        return ascendant(stack) ? MagicRules.ASCENDANT_SECONDARY_MULT : 1.0;
    }

    // ---- what a player wears ----

    public static List<ItemStack> core(Player p) {
        List<ItemStack> out = new ArrayList<>(4);
        for (EquipmentSlot slot : CORE) {
            ItemStack s = p.getItemBySlot(slot);
            if (s.getItem() instanceof MageArmorItem) out.add(s);
        }
        return out;
    }

    public static List<ItemStack> garb(Player p) {
        if (p.level().isClientSide()) return List.of();
        PlayerAccessories acc = EquipmentService.get(p);
        List<ItemStack> out = new ArrayList<>(2);
        for (int i : new int[]{MANTLE_INDEX, CLOAK_INDEX}) {
            ItemStack s = acc.get(i);
            if (s.getItem() instanceof MageGarbItem) out.add(s);
        }
        return out;
    }

    private static List<ItemStack> all(Player p) {
        List<ItemStack> out = new ArrayList<>(core(p));
        out.addAll(garb(p));
        return out;
    }

    /** How many core pieces of {@code set} are worn. */
    private static int count(Player p, MageSet set) {
        int n = 0;
        for (ItemStack s : core(p)) if (set(s) == set) n++;
        return n;
    }

    /** The set whose full bonus is active (four core pieces of one set), or null. */
    public static @Nullable MageSet fullSet(Player p) {
        List<ItemStack> core = core(p);
        if (core.size() < 4) return null;
        MageSet first = set(core.get(0));
        if (first == MageSet.HEDGE) return null;
        for (ItemStack s : core) if (set(s) != first) return null;
        return first;
    }

    /** A full set bonus is ×1.5 when all four pieces are Ascendant. */
    private static double setStrength(Player p) {
        for (ItemStack s : core(p)) if (!ascendant(s)) return 1.0;
        return 1.5;
    }

    /** Spell power multiplier for {@code el} from robes, mantle, cape and school stitches. */
    public static double powerMult(Player p, MagicElement el) {
        double add = 0;
        for (ItemStack s : all(p)) {
            boolean garb = s.getItem() instanceof MageGarbItem;
            MageSet set = set(s);
            if (set == MageSet.APPRENTICE) {
                add += garb ? MagicRules.GARB_POWER / 2 : MagicRules.ROBE_APPRENTICE_POWER;
            } else if (set.element == el) {
                add += garb ? MagicRules.GARB_POWER : ascendant(s) ? MagicRules.ROBE_ASCENDANT_POWER : MagicRules.ROBE_SCHOOL_POWER;
            }
            for (String st : stitches(s)) if (st.equals("school:" + el.id())) add += MagicRules.STITCH_SCHOOL_POWER;
        }
        return 1.0 + add;
    }

    public static int bonusMana(Player p) {
        double mana = 0;
        for (ItemStack s : all(p)) {
            double m = MagicRules.ROBE_MANA[tier(s)];
            if (s.getItem() instanceof MageGarbItem) m /= 2;
            if (set(s) == MageSet.APPRENTICE) m += MagicRules.ROBE_APPRENTICE_MANA_SECONDARY;
            for (String st : stitches(s)) if (st.equals("mana")) m += MagicRules.STITCH_MANA;
            mana += m;
        }
        return (int) mana;
    }

    public static double spellResist(Player p) {
        double r = 0;
        for (ItemStack s : all(p)) {
            r += s.getItem() instanceof MageGarbItem ? MagicRules.GARB_RESIST : MagicRules.ROBE_RESIST[tier(s)];
            for (String st : stitches(s)) if (st.equals("wardthread")) r += MagicRules.STITCH_RESIST;
        }
        return Math.min(MagicRules.SPELL_RESIST_CAP, r);
    }

    /** Wind-up multiplier (Arcane pieces cast faster). */
    public static double windupMult(Player p) {
        double f = 0;
        for (ItemStack s : core(p)) if (set(s) == MageSet.ARCANE) f += MagicRules.ROBE_CAST_SPEED * secondaryMult(s);
        return Math.max(0.5, 1.0 - f);
    }

    public static double panelHpMult(Player p) {
        double f = 0;
        for (ItemStack s : all(p)) {
            if (set(s) == MageSet.FROST && s.getItem() instanceof MageArmorItem) f += MagicRules.ROBE_PANEL_HP * secondaryMult(s);
            for (String st : stitches(s)) if (st.equals("wardthread")) f += MagicRules.STITCH_PANEL_HP;
        }
        return 1.0 + f;
    }

    public static double cooldownMult(Player p) {
        double f = 0;
        for (ItemStack s : all(p)) for (String st : stitches(s)) if (st.equals("swiftweave")) f += MagicRules.STITCH_COOLDOWN;
        return Math.max(0.5, 1.0 - f);
    }

    public static double regenMult(Player p) {
        return fullSet(p) == MageSet.APPRENTICE ? 1.0 + MagicRules.STEADY_STUDY_REGEN : 1.0;
    }

    public static double quickCostMult(Player p) {
        return fullSet(p) == MageSet.ARCANE ? 1.0 - MagicRules.PRISM_THREAD_QUICK_COST * setStrength(p) : 1.0;
    }

    public static double manaSkinMult(Player p) {
        return fullSet(p) == MageSet.GEOMANCY ? MagicRules.STONESKIN_SKIN_MULT * setStrength(p) / 1.0 : 1.0;
    }

    private static final Map<UUID, Vec3> STILL_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> STILL_SINCE = new ConcurrentHashMap<>();

    /** Cast poise multiplier: Geomancy pieces, and Rootbound after standing still a second. */
    public static double castPoiseMult(ServerPlayer p) {
        double f = 0;
        for (ItemStack s : core(p)) if (set(s) == MageSet.GEOMANCY) f += MagicRules.ROBE_CAST_POISE * secondaryMult(s);
        if (fullSet(p) == MageSet.BLIGHT) {
            Long since = STILL_SINCE.get(p.getUUID());
            if (since != null && p.serverLevel().getGameTime() - since >= MagicRules.ROOTBOUND_STILL_TICKS) {
                f += MagicRules.ROOTBOUND_POISE * setStrength(p);
            }
        }
        return 1.0 + f;
    }

    /** Tracks standing still (Rootbound). Called every player tick. */
    public static void tick(ServerPlayer p) {
        Vec3 now = p.position();
        Vec3 last = STILL_POS.get(p.getUUID());
        if (last == null || last.distanceToSqr(now) > 0.0025) {
            STILL_POS.put(p.getUUID(), now);
            STILL_SINCE.put(p.getUUID(), p.serverLevel().getGameTime());
        }
    }

    public static void clear(ServerPlayer p) {
        STILL_POS.remove(p.getUUID());
        STILL_SINCE.remove(p.getUUID());
        CHARGE.remove(p.getUUID());
        LANTERN.remove(p.getUUID());
        CINDER.remove(p.getUUID());
    }

    // ---- riders and set bonuses on hits ----

    private static final Map<UUID, Integer> CHARGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LANTERN = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> CINDER = new ConcurrentHashMap<>();
    private static boolean inBonus;

    /** A spell was released (Static Charge counts casts; Cinder Hem arms on a full-cast). */
    public static void onFire(ServerPlayer p, boolean fullCast) {
        MageSet full = fullSet(p);
        if (full == MageSet.STORM) CHARGE.merge(p.getUUID(), 1, Integer::sum);
        if (full == MageSet.SUN && fullCast) CINDER.put(p.getUUID(), p.serverLevel().getGameTime() + 40);
    }

    /** A spell hit landed: piece riders, then set bonuses. */
    public static void onSpellHit(ServerPlayer p, LivingEntity target, MagicElement el, double amount) {
        if (inBonus) return;
        List<ItemStack> core = core(p);
        if (core.isEmpty()) return;
        RandomSource r = p.getRandom();
        double rider = 0;
        for (ItemStack s : core) {
            MageSet set = set(s);
            if (set.element != el) continue;
            double k = secondaryMult(s);
            switch (set) {
                case SUN -> {
                    if (target.isOnFire()) target.setRemainingFireTicks((int) (target.getRemainingFireTicks() * (1 + MagicRules.ROBE_BURN_EXTEND * k)));
                }
                case STORM, HEX, BLIGHT -> rider += MagicRules.ROBE_RIDER_CHANCE * k;
                case SOUL -> p.heal((float) (amount * MagicRules.ROBE_SIPHON * k));
                default -> {}
            }
        }
        if (rider > 0 && r.nextDouble() < rider && el.damageTag() != null) AilmentService.applyElementalAilment(el.damageTag(), target, p);

        MageSet full = fullSet(p);
        if (full == null) return;
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        double strength = setStrength(p);
        inBonus = true;
        try {
            switch (full) {
                case STORM -> {
                    Integer n = CHARGE.get(p.getUUID());
                    if (n != null && n >= MagicRules.STATIC_CHARGE_EVERY) {
                        CHARGE.put(p.getUUID(), 0);
                        LivingEntity jump = nearest(level, p, target, 6.0);
                        if (jump != null) {
                            level.sendParticles(Fx.spark(MagicElement.STORM.edge, 1.2F), jump.getX(), jump.getY() + 1, jump.getZ(), 10, 0.3, 0.5, 0.3, 0.1);
                            MagicDamage.hit(p, jump, amount * MagicRules.STATIC_CHARGE_FRACTION * strength, 2.0, MagicElement.STORM, null, HitJuice.Weight.LIGHT);
                        }
                    }
                }
                case SOUL -> {
                    Long last = LANTERN.get(p.getUUID());
                    if (last == null || now - last >= MagicRules.LANTERN_COOLDOWN_TICKS) {
                        LANTERN.put(p.getUUID(), now);
                        Vec3 from = p.position().add(0, 1.6, 0);
                        Vec3 to = target.position().add(0, target.getBbHeight() * 0.6, 0);
                        for (int i = 0; i <= 8; i++) {
                            Vec3 at = from.lerp(to, i / 8.0);
                            level.sendParticles(Fx.glow(MagicElement.SOUL.edge, 0.8F), at.x, at.y, at.z, 1, 0, 0, 0, 0);
                        }
                        MagicDamage.hit(p, target, Math.max(2.0, amount * MagicRules.LANTERN_FRACTION * strength), 1.0,
                                MagicElement.SOUL, null, HitJuice.Weight.LIGHT);
                    }
                }
                case SUN -> {
                    Long until = CINDER.remove(p.getUUID());
                    if (until != null && now <= until) cinderHem(p, target.position(), strength);
                }
                default -> {}
            }
        } finally {
            inBonus = false;
        }
    }

    private static @Nullable LivingEntity nearest(ServerLevel level, ServerPlayer p, LivingEntity from, double r) {
        LivingEntity best = null;
        double bestD = r * r;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from.blockPosition()).inflate(r),
                e -> e != from && e instanceof Enemy && e.isAlive() && MagicDamage.canHit(p, e))) {
            double d = e.distanceToSqr(from);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    /** Cinder Hem: the ground burns under the full-cast's first hit for 3 s. */
    private static void cinderHem(ServerPlayer p, Vec3 at, double strength) {
        ServerLevel level = p.serverLevel();
        for (int t = 0; t < MagicRules.CINDER_HEM_TICKS; t += 10) {
            int tick = t;
            MagicScheduler.later(t, () -> {
                if (p.serverLevel() != level) return;
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, at.x, at.y + 0.1, at.z, 8, 1.0, 0.05, 1.0, 0.01);
                if (tick % 20 == 0) {
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(1.5, 1, 1.5),
                            e -> e instanceof Enemy && MagicDamage.canHit(p, e))) {
                        inBonus = true;
                        try {
                            MagicDamage.hit(p, e, MagicRules.CINDER_HEM_DPS * strength, 0.5, MagicElement.SUN, null, HitJuice.Weight.LIGHT);
                        } finally {
                            inBonus = false;
                        }
                    }
                }
            });
        }
    }

    /** Rimeguard: a Perfect Ward chills the attacker. */
    public static void onPerfectWard(ServerPlayer p, @Nullable LivingEntity attacker) {
        if (attacker != null && fullSet(p) == MageSet.FROST) {
            AilmentService.applyElementalAilment(com.projectzero.affinity.DamageTag.FROST, attacker, p);
        }
    }

    /** Veiled Thread: a veiled Hex mage is harder to notice (visibility multiplier). */
    public static double veilVisibility(Player p) {
        return fullSet(p) == MageSet.HEX ? 0.6 : 1.0;
    }

    /** The woven spell of the worn robe top, or null. */
    public static @Nullable ResourceLocation wornWoven(Player p) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof MageArmorItem ? woven(chest) : null;
    }

    // ---- tooltip ----

    public static void tooltip(ItemStack stack, List<Component> out) {
        MageSet set = set(stack);
        boolean garb = stack.getItem() instanceof MageGarbItem;
        String setKey = "mage_set.projectzero." + set.id();
        Component setName = Component.translatable(setKey);
        out.add((ascendant(stack) ? Component.translatable("tooltip.projectzero.robe.ascendant", setName) : setName.copy())
                .withStyle(set.isSchool() ? ChatFormatting.AQUA : ChatFormatting.GRAY));
        int t = tier(stack);
        int mana = (int) (MagicRules.ROBE_MANA[t] / (garb ? 2.0 : 1.0)) + (set == MageSet.APPRENTICE ? MagicRules.ROBE_APPRENTICE_MANA_SECONDARY : 0);
        out.add(Component.translatable("tooltip.projectzero.robe.mana", mana).withStyle(ChatFormatting.BLUE));
        double resist = garb ? MagicRules.GARB_RESIST : MagicRules.ROBE_RESIST[t];
        if (resist > 0) out.add(Component.translatable("tooltip.projectzero.robe.resist", pct(resist)).withStyle(ChatFormatting.BLUE));
        if (set == MageSet.APPRENTICE) {
            out.add(Component.translatable("tooltip.projectzero.robe.power_all", pct(garb ? MagicRules.GARB_POWER / 2 : MagicRules.ROBE_APPRENTICE_POWER))
                    .withStyle(ChatFormatting.BLUE));
        } else if (set.isSchool()) {
            double pw = garb ? MagicRules.GARB_POWER : ascendant(stack) ? MagicRules.ROBE_ASCENDANT_POWER : MagicRules.ROBE_SCHOOL_POWER;
            out.add(Component.translatable("tooltip.projectzero.robe.power", pct(pw), Component.translatable("magic.projectzero.element." + set.element.id()))
                    .withStyle(ChatFormatting.BLUE));
            if (!garb) out.add(Component.translatable("tooltip.projectzero.robe.secondary." + set.id()).withStyle(ChatFormatting.DARK_AQUA));
        }
        if (!garb && set != MageSet.HEDGE) {
            out.add(Component.translatable("tooltip.projectzero.robe.set_bonus", Component.translatable("tooltip.projectzero.robe.bonus." + set.id()))
                    .withStyle(ChatFormatting.GOLD));
        }
        if (set == MageSet.HEDGE) out.add(Component.translatable("tooltip.projectzero.robe.hedge").withStyle(ChatFormatting.DARK_GRAY));
        if (battlemage(stack)) out.add(Component.translatable("tooltip.projectzero.robe.battlemage").withStyle(ChatFormatting.GRAY));
        List<String> st = stitches(stack);
        if (set != MageSet.HEDGE) {
            out.add(Component.translatable("tooltip.projectzero.robe.sockets", st.size(), MagicRules.STITCH_SOCKETS).withStyle(ChatFormatting.DARK_GRAY));
            for (String s : st) out.add(Component.literal(" + ").append(stitchName(s)).withStyle(ChatFormatting.GRAY));
        }
        ResourceLocation w = woven(stack);
        if (w != null) out.add(Component.translatable("tooltip.projectzero.robe.woven", com.projectzero.skills.Skill.displayName(w))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    public static Component stitchName(String s) {
        if (s.startsWith("school:")) {
            return Component.translatable("item.projectzero.school_stitch.named",
                    Component.translatable("magic.projectzero.element." + s.substring(7)));
        }
        return Component.translatable("item.projectzero." + s + "_stitch");
    }

    private static String pct(double v) {
        return String.format(java.util.Locale.ROOT, "%.0f", v * 100);
    }
}
