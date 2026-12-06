package com.projectzero.magic;

import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellWheelDataPacket;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.skills.SkillService;
import com.projectzero.skills.SkillType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Server side of the spell wheel (MAGIC-COMBAT-PLAN §3e): lists what the held catalyst may load and
 * loads a pick through {@link CastService#loadSpell} (learned check, cast-in-progress check, 6-tick
 * switch lock). Nothing here pauses or slows anything.
 */
public final class SpellWheelService {
    private SpellWheelService() {}

    public static void sendList(ServerPlayer player) {
        CastService.Catalyst cat = CastService.catalyst(player);
        if (!cat.present()) return;
        PlayerSkills data = SkillService.get(player);
        TestWandItem test = cat.test() && cat.stack().getItem() instanceof TestWandItem tw && TestWandItem.canUse(player) ? tw : null;
        List<SpellWheelDataPacket.Entry> out = new ArrayList<>();
        List<Skill> spells = new ArrayList<>(SkillRegistry.all());
        spells.sort(Comparator.comparing(s -> s.id().toString()));
        for (Skill skill : spells) {
            SpellSpec spec = skill.spell();
            if (spec == null || skill.type() != SkillType.ACTIVE) continue;
            // Piercing Ray is the held strike of the default Mana Bolt entry, not its own wheel spell.
            if (skill.id().equals(MagicSpells.PIERCING_RAY)) continue;
            boolean known = data.hasLearned(skill.id()) || (test != null && test.coversSchool(spec.school()));
            if (!known) continue;
            int tier = data.tierOf(skill.id());
            out.add(new SpellWheelDataPacket.Entry(skill.id(), spec.role().ordinal(), spec.element().ordinal(),
                    spec.castType().ordinal(), spec.maxChargeTier(), SkillService.effectiveManaCost(skill, tier),
                    data.cooldownRemaining(skill.id()), SkillService.effectiveCooldownTicks(skill, tier)));
        }
        ModNetwork.sendToPlayer(player, new SpellWheelDataPacket(out, CatalystItem.loadedSpell(cat.stack())));
    }

    public static void load(ServerPlayer player, @Nullable ResourceLocation spell) {
        String err = CastService.loadSpell(player, spell);
        if (err != null) {
            player.displayClientMessage(Component.literal(err).withStyle(ChatFormatting.RED), true);
            return;
        }
        Component name = spell == null || spell.equals(MagicSpells.MANA_BOLT)
                ? Component.translatable("magic.projectzero.wheel.default")
                : Skill.displayName(spell);
        player.displayClientMessage(Component.translatable("magic.projectzero.wheel.loaded", name)
                .withStyle(ChatFormatting.AQUA), true);
    }
}
