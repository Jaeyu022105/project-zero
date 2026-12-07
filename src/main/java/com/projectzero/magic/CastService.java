package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.fx.Fx;
import com.projectzero.network.CastInputPacket;
import com.projectzero.network.CastStatePacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.skills.SkillService;
import com.projectzero.skills.SkillType;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The server-side cast state machine (MAGIC-COMBAT-PLAN §3b-3c): Opening, (charging), Release,
 * End pose, Return. Owns interrupts (Backlash), queueing, casting slow, quick-cast vs full-cast
 * and the catalyst's Strike (tap Mana Bolt chain, hold the loaded spell). The server decides
 * everything; clients only send presses and releases and draw what {@link CastStatePacket} says.
 */
public final class CastService {
    private CastService() {}

    private static final Map<UUID, CastState> STATES = new ConcurrentHashMap<>();
    public static final ResourceLocation CAST_SLOW_ID = ProjectZero.id("casting_slow");

    /** What the player is casting with. */
    public record Catalyst(ItemStack stack, boolean present, boolean wand, double power, boolean test,
                           int testMode, int testLevel, boolean sandbox) {
        public boolean free() {
            return sandbox || test && testMode >= TestWandItem.MODE_FREE;
        }

        public boolean noCooldown() {
            return sandbox || test && testMode == TestWandItem.MODE_FREE_NO_COOLDOWN;
        }
    }

    public static CastState state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new CastState());
    }

    public static @Nullable CastState peek(ServerPlayer player) {
        return STATES.get(player.getUUID());
    }

    public static boolean isCasting(ServerPlayer player) {
        CastState s = STATES.get(player.getUUID());
        return s != null && s.busy();
    }

    public static void clear(ServerPlayer player) {
        STATES.remove(player.getUUID());
        applySlow(player, 1.0);
    }

    public static void clearAll() {
        STATES.clear();
    }

    public static Catalyst catalyst(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof CatalystItem cat) {
            boolean test = cat instanceof TestWandItem;
            return new Catalyst(main, true, cat.wandScale(main), cat.power(main), test,
                    test ? TestWandItem.mode(main) : 0, test ? TestWandItem.testLevel(main) : 0,
                    MagicSandbox.on(player));
        }
        return new Catalyst(ItemStack.EMPTY, false, false, MagicRules.NO_CATALYST_POWER, false, 0, 0,
                MagicSandbox.on(player));
    }

    public static void grantIframes(ServerPlayer player, int ticks) {
        CastState s = state(player);
        s.iframesUntil = Math.max(s.iframesUntil, player.serverLevel().getGameTime() + ticks);
    }

    public static boolean hasIframes(ServerPlayer player) {
        CastState s = STATES.get(player.getUUID());
        return s != null && player.serverLevel().getGameTime() < s.iframesUntil;
    }

    public static boolean isLocked(ServerPlayer player) {
        CastState s = STATES.get(player.getUUID());
        return s != null && player.serverLevel().getGameTime() < s.lockUntil;
    }

    /** Locks casting and warding (Ward Break stagger, Backlash stumble). */
    public static void lock(ServerPlayer player, int ticks) {
        CastState s = state(player);
        s.lockUntil = Math.max(s.lockUntil, player.serverLevel().getGameTime() + ticks);
    }

    // ---- input ----

    /** A press or release from {@link CastInputPacket}. Slot presses arrive through {@link #pressSlot}. */
    public static void input(ServerPlayer player, int source, boolean down) {
        if (!player.isAlive() || player.isSpectator()) return;
        CastState s = state(player);
        if (down) {
            if (source == CastInputPacket.SOURCE_STRIKE) pressStrike(player, s);
            else if (source == CastInputPacket.SOURCE_TOME_1 || source == CastInputPacket.SOURCE_TOME_2) pressTome(player, s, source);
            return;
        }
        if (s.source == source && s.phase != CastState.Phase.IDLE) s.released = true;
        if (s.queuedSource == source) s.queuedReleased = true;
    }

    private static void pressStrike(ServerPlayer player, CastState s) {
        Catalyst cat = catalyst(player);
        if (!cat.present()) return;
        if (cat.test() && !TestWandItem.canUse(player)) {
            player.displayClientMessage(Component.translatable("tooltip.projectzero.test_wand.testing")
                    .withStyle(ChatFormatting.GOLD), true);
            return;
        }
        long now = player.serverLevel().getGameTime();
        if (now < s.lockUntil || WardService.isWarding(player)) return;
        ResourceLocation loaded = CatalystItem.loadedSpell(cat.stack());
        Skill skill = SkillRegistry.get(loaded != null ? loaded : MagicSpells.MANA_BOLT);
        if (skill == null || !skill.isSpell()) skill = SkillRegistry.get(MagicSpells.MANA_BOLT);
        if (skill == null) return;
        boolean pending = loaded == null || skill.id().equals(MagicSpells.MANA_BOLT);
        if (s.phase == CastState.Phase.END) {
            s.queuedSource = CastInputPacket.SOURCE_STRIKE;
            s.queuedSkill = skill;
            s.queuedReleased = false;
            s.queuedStrikePending = pending;
            return;
        }
        if (s.busy()) return;
        begin(player, s, CastInputPacket.SOURCE_STRIKE, skill, pending, false);
    }

    /** The tome key (§3a): casts the tome page's spell, beside a wand, from Mage Circle II. */
    private static void pressTome(ServerPlayer player, CastState s, int source) {
        // No tome: the tome key casts the spell woven into the robe top (§10h).
        ResourceLocation woven = com.projectzero.magic.armor.MageArmor.wornWoven(player);
        if (FocusItem.active(player) != FocusItem.Kind.TOME && woven != null && source == CastInputPacket.SOURCE_TOME_1
                && catalyst(player).present()) {
            Skill w = SkillRegistry.get(woven);
            if (w == null || !w.isSpell()) return;
            long now = player.serverLevel().getGameTime();
            if (now < s.lockUntil || WardService.isWarding(player) || s.busy()) return;
            begin(player, s, source, w, false, false);
            return;
        }
        if (FocusItem.active(player) != FocusItem.Kind.TOME) {
            boolean tome = player.getOffhandItem().getItem() instanceof FocusItem f && f.kind() == FocusItem.Kind.TOME;
            if (tome) player.displayClientMessage(Component.translatable("magic.projectzero.tome.needs_wand")
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (CircleRank.of(player) < MagicRules.TOME_MIN_CIRCLE && !catalyst(player).test()) {
            player.displayClientMessage(Component.translatable("magic.projectzero.tome.needs_circle")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        ResourceLocation id = FocusItem.page(player.getOffhandItem(), source == CastInputPacket.SOURCE_TOME_2 ? 2 : 1);
        Skill skill = id == null ? null : SkillRegistry.get(id);
        if (skill == null || !skill.isSpell()) {
            player.displayClientMessage(Component.translatable("magic.projectzero.tome.blank").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        long now = player.serverLevel().getGameTime();
        if (now < s.lockUntil || WardService.isWarding(player)) return;
        if (s.phase == CastState.Phase.END) {
            s.queuedSource = source;
            s.queuedSkill = skill;
            s.queuedReleased = false;
            s.queuedStrikePending = false;
            return;
        }
        if (s.busy()) return;
        begin(player, s, source, skill, false, false);
    }

    /**
     * A Z/X/C/V press of a spell (from {@code SkillService.castSlot}, after its cooldown check).
     * Returns true if the cast started or was queued.
     */
    public static boolean pressSlot(ServerPlayer player, int slotIndex, Skill skill) {
        CastState s = state(player);
        long now = player.serverLevel().getGameTime();
        if (now < s.lockUntil || WardService.isWarding(player)) return false;
        int source = slotIndex + 1;
        if (s.phase == CastState.Phase.END) {
            s.queuedSource = source;
            s.queuedSkill = skill;
            s.queuedReleased = false;
            s.queuedStrikePending = false;
            return true;
        }
        if (s.busy()) return false;
        return begin(player, s, source, skill, false, false);
    }

    private static boolean begin(ServerPlayer player, CastState s, int source, Skill skill, boolean strikePending,
                                 boolean alreadyReleased) {
        Catalyst cat = catalyst(player);
        // A running stance ends on its own key at once, free (§3c).
        if (skill.spell() != null && skill.spell().castType() == CastType.STANCE && StanceService.isActive(player, skill.id())) {
            StanceService.end(player, true);
            if (ManaControl.MANA_VEIL.equals(skill.id())) ManaControl.unveil(player); // dropped on purpose (§4b)
            return true;
        }
        String refusal = refusal(player, skill, cat, false);
        if (refusal != null) {
            player.displayClientMessage(Component.literal(refusal).withStyle(ChatFormatting.RED), true);
            return false;
        }
        long now = player.serverLevel().getGameTime();
        s.clearCast();
        s.source = source;
        s.skill = skill;
        s.spec = skill.spell();
        // A catalyst core (or a test wand's own element) sets the element of the Strike spells (§3a).
        MagicElement core = strikeElement(cat);
        if (core != null && (skill.id().equals(MagicSpells.MANA_BOLT) || skill.id().equals(MagicSpells.PIERCING_RAY))) {
            s.spec = s.spec.withElement(core);
        }
        s.strikePending = strikePending;
        s.released = alreadyReleased;
        s.pressTick = now;
        s.phaseStart = now;
        s.phase = CastState.Phase.OPENING;
        s.selectedSlot = player.getInventory().selected;
        s.windup = windup(player, skill, cat);
        player.setSprinting(false);
        broadcast(player, s, CastStatePacket.PHASE_OPENING, cat);
        // TODO(sound): our own circle-draw shimmer.
        player.serverLevel().playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.PLAYERS, 0.5F, 1.7F);
        return true;
    }

    /** Null if the spell may be cast now, else why not. {@code atRelease} checks the real (tier) cost. */
    private static @Nullable String refusal(ServerPlayer player, Skill skill, Catalyst cat, boolean atRelease) {
        SpellSpec spec = skill.spell();
        if (spec == null) return "Not a spell";
        PlayerSkills data = SkillService.get(player);
        boolean testCovers = cat.test() && cat.stack().getItem() instanceof TestWandItem tw
                && TestWandItem.canUse(player) && tw.coversSchool(spec.school());
        if (!testCovers && !data.hasLearned(skill.id())) {
            return "You have not learned " + skill.displayName().getString() + ".";
        }
        if (!testCovers && spec.tier() > MageProgress.tierCap(player, spec)) {
            return "Needs Mage Circle " + SkillService.roman(spec.tier()) + ".";
        }
        String weather = WeatherZoneService.refusal(player, skill, testCovers);
        if (weather != null) return weather;
        if (!cat.noCooldown()) {
            int cd = data.cooldownRemaining(skill.id());
            if (cd > 0) return "Cooldown: " + String.format("%.1fs", cd / 20.0);
        }
        if (!cat.free()) {
            int cost = manaCost(player, skill, data.tierOf(skill.id()), spec.castType() == CastType.CHARGED && !atRelease);
            if (data.currentMana() < cost) return "Not enough mana (" + cost + " MP)";
        }
        return null;
    }

    private static int manaCost(ServerPlayer player, Skill skill, int skillTier, boolean quick) {
        double cost = SkillService.effectiveManaCost(skill, skillTier);
        if (skill.spell() != null) cost *= MageProgress.jobCostMult(player, skill.spell().element());
        return (int) Math.ceil(quick ? cost * MagicRules.QUICK_CAST_MANA_MULT * com.projectzero.magic.armor.MageArmor.quickCostMult(player) : cost);
    }

    private static int windup(ServerPlayer player, Skill skill, Catalyst cat) {
        SpellSpec spec = skill.spell();
        double w = spec.windupTicks() * MagicRules.castSpeedMult(MagicRules.agiPoints(player))
                * MageProgress.masteryWindupMult(player, skill.id())
                * com.projectzero.magic.armor.MageArmor.windupMult(player);
        if (cat.present() && cat.wand()) w *= MagicRules.WAND_WINDUP_MULT;
        return Math.max(1, (int) Math.round(w));
    }

    // ---- tick ----

    public static void tick(ServerPlayer player) {
        CastState s = state(player);
        long now = player.serverLevel().getGameTime();
        if (!s.catalystChecked && CatalystItem.isCatalyst(player.getMainHandItem())) {
            s.catalystChecked = true;
            grantCircleOne(player);
        }
        switch (s.phase) {
            case OPENING -> tickOpening(player, s, now);
            case CHARGING -> tickCharging(player, s, now);
            case CHANNEL -> tickChannel(player, s, now);
            case END -> {
                if (now - s.phaseStart >= MagicRules.END_POSE_TICKS) {
                    s.phase = CastState.Phase.RETURN;
                    s.phaseStart = now;
                    if (s.queuedSource >= 0 && s.queuedSkill != null) startQueued(player, s);
                }
            }
            case RETURN -> {
                if (now - s.phaseStart >= MagicRules.RETURN_TICKS) {
                    s.clearCast();
                }
            }
            default -> {}
        }
        double move = s.busy() && s.spec != null ? s.spec.moveSpeed() : 1.0;
        // Cast pose lock (owner, 2026-12-06: big spells): a staff charge or a ritual roots you in the pose.
        if (s.phase == CastState.Phase.CHARGING && s.spec != null
                && (s.spec.castType() == CastType.RITUAL || (s.spec.castType() == CastType.CHARGED && !catalyst(player).wand()))) {
            move = Math.min(move, MagicRules.CAST_POSE_LOCK_SPEED);
        }
        applySlow(player, move);
    }

    private static void startQueued(ServerPlayer player, CastState s) {
        int source = s.queuedSource;
        Skill skill = s.queuedSkill;
        boolean released = s.queuedReleased, pending = s.queuedStrikePending;
        s.queuedSource = -1;
        s.queuedSkill = null;
        if (source == CastInputPacket.SOURCE_STRIKE && !catalyst(player).present()) return;
        begin(player, s, source, skill, pending, released);
    }

    private static boolean stillValid(ServerPlayer player, CastState s) {
        if (!player.isAlive()) return false;
        if (s.source == CastInputPacket.SOURCE_STRIKE) {
            return CatalystItem.isCatalyst(player.getMainHandItem()) && player.getInventory().selected == s.selectedSlot;
        }
        return true;
    }

    private static void tickOpening(ServerPlayer player, CastState s, long now) {
        if (!stillValid(player, s)) {
            cancel(player, s);
            return;
        }
        long age = now - s.phaseStart;
        long held = now - s.pressTick;
        if (s.strikePending) {
            if (s.released) {
                if (age >= s.windup) fire(player, s);
            } else if (held >= MagicRules.STRIKE_HOLD_TICKS) {
                convertStrikeToCharge(player, s);
            }
            return;
        }
        if (age < s.windup) return;
        if (s.spec.castType() == CastType.CHARGED) {
            s.phase = CastState.Phase.CHARGING;
            s.phaseStart = now;
            s.tier = tierFor(s.spec, held);
            broadcast(player, s, CastStatePacket.PHASE_CHARGING, catalyst(player));
            if (s.released) fire(player, s);
        } else if (s.spec.castType() == CastType.CHANNEL) {
            startChannel(player, s, now);
        } else {
            fire(player, s);
        }
    }

    // ---- channels (§3c: hold to keep it going, mana per tick) ----

    private static void startChannel(ServerPlayer player, CastState s, long now) {
        Catalyst cat = catalyst(player);
        if (MagicSpells.getChannel(s.skill.behavior()) == null) {
            cancel(player, s);
            return;
        }
        String refusal = refusal(player, s.skill, cat, false);
        if (refusal != null) {
            player.displayClientMessage(Component.literal(refusal).withStyle(ChatFormatting.RED), true);
            cancel(player, s);
            return;
        }
        s.channelCtx = context(player, s, cat, 0, 0);
        s.channelTicks = 0;
        s.phase = CastState.Phase.CHANNEL;
        s.phaseStart = now;
        broadcast(player, s, CastStatePacket.PHASE_CHANNEL, cat);
    }

    private static void tickChannel(ServerPlayer player, CastState s, long now) {
        if (!stillValid(player, s) || player.isSprinting() || s.channelCtx == null) {
            endChannel(player, s);
            return;
        }
        int max = net.minecraft.util.GsonHelper.getAsInt(s.skill.params(), "max_ticks", MagicRules.CHANNEL_MAX_TICKS);
        int min = net.minecraft.util.GsonHelper.getAsInt(s.skill.params(), "min_ticks", 8);
        if ((s.released && s.channelTicks >= min) || s.channelTicks >= max) {
            endChannel(player, s);
            return;
        }
        Catalyst cat = catalyst(player);
        if (s.channelTicks % MagicRules.CHANNEL_MANA_INTERVAL == 0 && !cat.free()) {
            PlayerSkills data = SkillService.get(player);
            double slice = SkillService.effectiveManaCost(s.skill, data.tierOf(s.skill.id()))
                    * MagicRules.CHANNEL_MANA_INTERVAL / 20.0;
            if (data.rawMana() < slice) {
                player.displayClientMessage(Component.translatable("magic.projectzero.out_of_mana").withStyle(ChatFormatting.RED), true);
                endChannel(player, s);
                return;
            }
            data.setMana(data.rawMana() - slice, SkillService.maxMana(player));
            SkillService.set(player, data);
        }
        MagicSpells.ChannelBehavior behavior = MagicSpells.getChannel(s.skill.behavior());
        boolean going;
        int prevTier = MagicDamage.beginCastTier(s.channelCtx != null ? s.channelCtx.skillTier() : 0);
        try {
            going = behavior != null && behavior.tick(s.channelCtx, s.channelTicks);
        } finally {
            MagicDamage.endCastTier(prevTier);
        }
        if (!going) {
            endChannel(player, s);
            return;
        }
        s.channelTicks++;
    }

    private static void endChannel(ServerPlayer player, CastState s) {
        Catalyst cat = catalyst(player);
        if (s.skill != null && !cat.noCooldown()) {
            PlayerSkills data = SkillService.get(player);
            int cd = (int) (SkillService.effectiveCooldownTicks(s.skill, data.tierOf(s.skill.id()))
                    * com.projectzero.magic.armor.MageArmor.cooldownMult(player)
                    * MagicRules.tierCooldownMult(data.tierOf(s.skill.id())));
            if (cd > 0) {
                data.setCooldown(s.skill.id(), cd);
                SkillService.set(player, data);
            }
        }
        s.phase = CastState.Phase.END;
        s.phaseStart = player.serverLevel().getGameTime();
        broadcast(player, s, CastStatePacket.PHASE_RELEASE, cat);
        s.channelCtx = null;
    }

    /** The numbers a spell fires with (§12a). */
    private static CastContext context(ServerPlayer player, CastState s, Catalyst cat, int tier, int chain) {
        SpellSpec spec = s.spec;
        int maxTier = spec.maxChargeTier();
        boolean wand = !cat.present() || cat.wand();
        int skillTier = SkillService.get(player).tierOf(s.skill.id());
        double scale = (cat.present() ? (cat.wand() ? MagicRules.WAND_SPELL_SCALE : 1.0) : 1.0) * MagicRules.tierAreaMult(skillTier);
        int level = cat.test() ? cat.testLevel() : MagicRules.level(player);
        int pInt = cat.test() ? (cat.testLevel() - 1) * MagicRules.TEST_INT_PER_LEVEL : MagicRules.intPoints(player);
        return new CastContext(player, s.skill, spec, tier, maxTier,
                MagicRules.chargeMult(tier, maxTier, wand), scale, cat.power(), wand, level, pInt,
                com.projectzero.skills.SkillRules.tierPowerMultiplier(skillTier), chain, skillTier);
    }

    /**
     * The element of the Strike spells (Mana Bolt, Piercing Ray) for this catalyst: its socketed core, or
     * a test wand's own element (owner, 2026-12-06: each wand's click and hold looked the same). Null = Arcane.
     */
    private static @org.jetbrains.annotations.Nullable MagicElement strikeElement(Catalyst cat) {
        if (!cat.present()) return null;
        if (cat.stack().getItem() instanceof TestWandItem tw && tw.element() != MagicElement.ARCANE) return tw.element();
        return CoreGemItem.coreOf(cat.stack());
    }

    /** Holding left-click past the tap threshold turns the default Strike into a Piercing Ray charge. */
    private static void convertStrikeToCharge(ServerPlayer player, CastState s) {
        Skill ray = SkillRegistry.get(MagicSpells.PIERCING_RAY);
        Catalyst cat = catalyst(player);
        s.strikePending = false;
        if (ray == null || !ray.isSpell()) return; // keep it a bolt
        String refusal = refusal(player, ray, cat, false);
        if (refusal != null) {
            player.displayClientMessage(Component.literal(refusal).withStyle(ChatFormatting.RED), true);
            cancel(player, s);
            return;
        }
        s.skill = ray;
        s.spec = ray.spell();
        MagicElement core = strikeElement(cat);
        if (core != null) s.spec = s.spec.withElement(core);
        s.phase = CastState.Phase.CHARGING;
        s.phaseStart = player.serverLevel().getGameTime();
        s.tier = tierFor(s.spec, s.phaseStart - s.pressTick);
        broadcast(player, s, CastStatePacket.PHASE_CHARGING, cat);
    }

    private static void tickCharging(ServerPlayer player, CastState s, long now) {
        if (!stillValid(player, s)) {
            cancel(player, s);
            return;
        }
        if (player.isSprinting()) {
            cancel(player, s);
            return;
        }
        long held = now - s.pressTick;
        int t = tierFor(s.spec, held);
        if (t != s.tier) {
            s.tier = t;
            broadcast(player, s, CastStatePacket.PHASE_CHARGING, catalyst(player));
            // The hum rises a semitone per tier, so a full charge can be heard (§9h). TODO(sound): our own hum.
            float pitch = (float) (0.9 * Math.pow(1.0595, t * 2));
            player.serverLevel().playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.6F + 0.15F * t, pitch);
            if (t > 0) DreadSounds.charge(player.serverLevel(), player.getEyePosition(), Math.min(1F, t / (float) Math.max(1, s.spec.chargeTiers().length)));
        }
        if (s.released) {
            fire(player, s);
            return;
        }
        int[] tiers = s.spec.chargeTiers();
        if (s.tier >= tiers.length && held >= tiers[tiers.length - 1] + s.spec.overchargeTicks()) {
            backlash(player, s, true);
        }
    }

    static int tierFor(SpellSpec spec, long held) {
        int t = 0;
        for (int tick : spec.chargeTiers()) if (held >= tick) t++;
        return t;
    }

    private static void fire(ServerPlayer player, CastState s) {
        Catalyst cat = catalyst(player);
        Skill skill = s.skill;
        SpellSpec spec = s.spec;
        MagicSpells.SpellBehavior behavior = MagicSpells.get(skill.behavior());
        long now = player.serverLevel().getGameTime();
        String refusal = refusal(player, skill, cat, true);
        if (refusal != null || behavior == null) {
            if (refusal != null) player.displayClientMessage(Component.literal(refusal).withStyle(ChatFormatting.RED), true);
            cancel(player, s);
            return;
        }
        int maxTier = spec.maxChargeTier();
        int tier = spec.castType() == CastType.CHARGED ? Math.min(s.tier, maxTier) : 0;
        int chain = 0;
        if (skill.id().equals(MagicSpells.MANA_BOLT)) {
            chain = now - s.lastBoltTick > MagicRules.BOLT_CHAIN_RESET_TICKS ? 0 : s.boltChain;
        }
        PlayerSkills data = SkillService.get(player);
        int skillTier = data.tierOf(skill.id());
        CastContext ctx = context(player, s, cat, tier, chain);
        ManaControl.markCombat(player);
        boolean ambush = ManaControl.beginAmbush(player, skill.id());
        boolean fired = false;
        int prevTier = MagicDamage.beginCastTier(skill.id().equals(MagicSpells.MANA_BOLT)
                ? Math.min(skillTier, MagicRules.BOLT_MAX_RIDER_TIER) : skillTier);
        try {
            fired = behavior.fire(ctx);
        } finally {
            MagicDamage.endCastTier(prevTier);
            if (ambush) ManaControl.endAmbush(player, fired);
        }
        if (!fired) {
            cancel(player, s);
            return;
        }
        com.projectzero.magic.armor.MageArmor.onFire(player, ctx.fullCast());
        if (skill.id().equals(MagicSpells.MANA_BOLT)) {
            s.boltChain = (chain + 1) % MagicRules.BOLT_CHAIN_LENGTH;
            s.lastBoltTick = now;
        }
        data = SkillService.get(player);
        if (!cat.free()) {
            int cost = manaCost(player, skill, skillTier, ctx.quick());
            data.setMana(data.rawMana() - cost, SkillService.maxMana(player));
            MageProgress.castFired(player, skill.id(), cost);
        }
        if (!cat.noCooldown()) {
            int cd = (int) (SkillService.effectiveCooldownTicks(skill, skillTier) * com.projectzero.magic.armor.MageArmor.cooldownMult(player)
                    * MagicRules.tierCooldownMult(skillTier));
            if (cd > 0) data.setCooldown(skill.id(), cd);
        }
        SkillService.set(player, data);
        s.tier = tier;
        s.phase = CastState.Phase.END;
        s.phaseStart = now;
        s.strikePending = false;
        broadcast(player, s, CastStatePacket.PHASE_RELEASE, cat, chain);
    }

    /** Ends a cast with no mana spent (weapon swap, sprint, refused). */
    public static void cancel(ServerPlayer player, CastState s) {
        if (s.phase == CastState.Phase.IDLE) return;
        broadcast(player, s, CastStatePacket.PHASE_CANCEL, catalyst(player));
        s.clearCast();
    }

    /** Backlash: the circle cracks, a little mana is lost and the caster stumbles (§3b). */
    public static void backlash(ServerPlayer player, CastState s, boolean overcharge) {
        if (s.skill == null) return;
        Catalyst cat = catalyst(player);
        if (!cat.free()) {
            PlayerSkills data = SkillService.get(player);
            double loss = SkillService.effectiveManaCost(s.skill, data.tierOf(s.skill.id())) * MagicRules.BACKLASH_MANA_FRACTION;
            data.setMana(Math.max(0, data.rawMana() - loss), SkillService.maxMana(player));
            SkillService.set(player, data);
        }
        broadcast(player, s, CastStatePacket.PHASE_BACKLASH, cat);
        ServerLevel level = player.serverLevel();
        int rgb = s.spec != null ? s.spec.element().edge : MagicElement.ARCANE.edge;
        level.sendParticles(Fx.shard(rgb, 0.8F), player.getX(), player.getEyeY() - 0.3, player.getZ(), 10, 0.3, 0.3, 0.3, 0.15);
        // TODO(sound): our own circle crack.
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.GLASS_BREAK,
                SoundSource.PLAYERS, 0.7F, overcharge ? 0.8F : 1.3F);
        player.displayClientMessage(Component.translatable(overcharge ? "magic.projectzero.overcharge" : "magic.projectzero.backlash")
                .withStyle(ChatFormatting.RED), true);
        s.clearCast();
        s.lockUntil = level.getGameTime() + MagicRules.BACKLASH_LOCK_TICKS;
    }

    /** A hit on a caster during Opening or a charge: at or over cast poise, the cast backlashes. */
    public static void onHurt(ServerPlayer player, float amount) {
        CastState s = STATES.get(player.getUUID());
        if (s == null) return;
        s.lastHurtTick = player.serverLevel().getGameTime();
        if (s.spec == null || !(s.phase == CastState.Phase.OPENING || s.phase == CastState.Phase.CHARGING
                || s.phase == CastState.Phase.CHANNEL)) return;
        if (!s.spec.interruptible() && !(s.phase == CastState.Phase.CHARGING)) return;
        // TODO(M8): armor poise and Steady Mind raise cast poise (§12c).
        if (amount >= MagicRules.CAST_POISE_BASE * com.projectzero.magic.armor.MageArmor.castPoiseMult(player)) backlash(player, s, false);
    }

    // ---- helpers ----

    private static void broadcast(ServerPlayer player, CastState s, int phase, Catalyst cat) {
        broadcast(player, s, phase, cat, 0);
    }

    private static void broadcast(ServerPlayer player, CastState s, int phase, Catalyst cat, int variant) {
        SpellSpec spec = s.spec;
        MagicElement el = spec != null ? spec.element() : MagicElement.ARCANE;
        boolean staff = cat.present() && !cat.wand();
        double radius = (spec != null ? spec.circleRadius() : 0.8) * (staff ? 1.0 : MagicRules.WAND_CIRCLE_SCALE);
        int flags = (staff ? CastStatePacket.FLAG_STAFF : 0)
                | (s.source == CastInputPacket.SOURCE_STRIKE ? CastStatePacket.FLAG_STRIKE : 0)
                | ((variant & 0xF) << 4)
                | (poseFor(s, phase, staff, variant).ordinal() << 8)
                | ((s.skill != null ? SkillService.get(player).tierOf(s.skill.id()) : 1) & 7) << CastStatePacket.UPGRADE_SHIFT;
        int castType = s.strikePending ? CastType.SNAP.ordinal() : (spec != null ? spec.castType().ordinal() : 0);
        int maxTier = spec != null && !s.strikePending ? spec.maxChargeTier() : 0;
        ModNetwork.sendToTrackingAndSelf(player, new CastStatePacket(player.getId(), phase, el.ordinal(), castType,
                s.tier, maxTier, s.windup, (float) radius, CircleRank.of(player), flags));
    }

    /** The body pose each phase plays (§9c); the client reads it from the packet flags. */
    private static com.projectzero.anim.PlayerAnim poseFor(CastState s, int phase, boolean staff, int variant) {
        ResourceLocation id = s.skill != null ? s.skill.id() : null;
        return switch (phase) {
            case CastStatePacket.PHASE_OPENING -> staff ? com.projectzero.anim.PlayerAnim.CAST_OPEN_STAFF
                    : com.projectzero.anim.PlayerAnim.CAST_OPEN_WAND;
            case CastStatePacket.PHASE_CHARGING, CastStatePacket.PHASE_CHANNEL -> staff ? com.projectzero.anim.PlayerAnim.CAST_CHARGE_STAFF
                    : com.projectzero.anim.PlayerAnim.CAST_CHARGE_WAND;
            case CastStatePacket.PHASE_BACKLASH -> com.projectzero.anim.PlayerAnim.CAST_BACKLASH;
            case CastStatePacket.PHASE_RELEASE -> {
                if (MagicSpells.MANA_BOLT.equals(id)) {
                    yield variant == 0 ? com.projectzero.anim.PlayerAnim.CAST_WAND_FLICK
                            : variant == 1 ? com.projectzero.anim.PlayerAnim.CAST_WAND_BACKHAND
                            : com.projectzero.anim.PlayerAnim.CAST_WAND_PUSH;
                }
                if (MagicSpells.REPULSE.equals(id)) yield com.projectzero.anim.PlayerAnim.CAST_REPULSE;
                if (MagicSpells.BLINK.equals(id)) yield com.projectzero.anim.PlayerAnim.CAST_BLINK;
                if (s.spec != null && s.spec.castType() == CastType.CHARGED) {
                    yield staff ? com.projectzero.anim.PlayerAnim.CAST_STAFF_THRUST : com.projectzero.anim.PlayerAnim.CAST_WAND_FLICK;
                }
                yield com.projectzero.anim.PlayerAnim.CAST_SNAP;
            }
            default -> com.projectzero.anim.PlayerAnim.CAST_SNAP;
        };
    }

    private static void applySlow(ServerPlayer player, double mult) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        AttributeModifier existing = speed.getModifier(CAST_SLOW_ID);
        double amount = mult - 1.0;
        if (Math.abs(amount) < 1.0E-4) {
            if (existing != null) speed.removeModifier(CAST_SLOW_ID);
            return;
        }
        if (existing == null || Math.abs(existing.amount() - amount) > 1.0E-4) {
            speed.removeModifier(CAST_SLOW_ID);
            speed.addTransientModifier(new AttributeModifier(CAST_SLOW_ID, amount,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /**
     * Loads {@code spellId} onto the held catalyst's left-click (spell wheel, §3e); null clears it back
     * to the Mana Bolt chain / Piercing Ray. Returns null on success, else why not. Never pauses anything.
     */
    public static @Nullable String loadSpell(ServerPlayer player, @Nullable ResourceLocation spellId) {
        Catalyst cat = catalyst(player);
        if (!cat.present()) return "Hold a wand or staff.";
        CastState s = state(player);
        if (s.busy()) return "Finish the current cast first.";
        if (spellId == null || spellId.equals(MagicSpells.MANA_BOLT) || spellId.equals(MagicSpells.PIERCING_RAY)) {
            cat.stack().remove(com.projectzero.registry.ModDataComponents.CATALYST_LOADED_SPELL.get());
        } else {
            Skill skill = SkillRegistry.get(spellId);
            if (skill == null || !skill.isSpell() || skill.type() != SkillType.ACTIVE) return "Unknown spell " + spellId + ".";
            boolean covers = cat.test() && cat.stack().getItem() instanceof TestWandItem tw && TestWandItem.canUse(player)
                    && tw.coversSchool(skill.spell().school());
            if (!covers && !SkillService.get(player).hasLearned(spellId)) return "You have not learned " + skill.displayName().getString() + ".";
            cat.stack().set(com.projectzero.registry.ModDataComponents.CATALYST_LOADED_SPELL.get(), spellId);
        }
        s.lockUntil = Math.max(s.lockUntil, player.serverLevel().getGameTime() + MagicRules.WHEEL_SWITCH_LOCK_TICKS);
        return null;
    }

    /** Circle I comes with the first catalyst (§10b): Mana Bolt, Piercing Ray, Repulse, Blink, Mana Skin. */
    private static void grantCircleOne(ServerPlayer player) {
        PlayerSkills data = SkillService.get(player);
        boolean any = false;
        for (ResourceLocation id : List.of(MagicSpells.MANA_BOLT, MagicSpells.PIERCING_RAY, MagicSpells.REPULSE,
                MagicSpells.BLINK, MagicSpells.MANA_SKIN)) {
            Skill def = SkillRegistry.get(id);
            if (def == null || data.hasLearned(id)) continue;
            // Strike spells live on left-click, so only the others take a free Z/X/C/V slot.
            boolean slot = def.type() == SkillType.ACTIVE && !id.equals(MagicSpells.MANA_BOLT) && !id.equals(MagicSpells.PIERCING_RAY);
            data.addSkill(id, slot);
            any = true;
        }
        if (!any) return;
        SkillService.set(player, data);
        SystemNotices.system(player, NoticeType.SKILL, Component.translatable("magic.projectzero.circle_one.title"),
                Component.translatable("magic.projectzero.circle_one.body").withStyle(ChatFormatting.AQUA),
                Component.translatable("magic.projectzero.circle_one.chat").withStyle(ChatFormatting.AQUA));
    }
}
