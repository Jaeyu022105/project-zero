package com.projectzero.myth.wonders;

import com.projectzero.affinity.AffinityRegistry;
import com.projectzero.affinity.HuntersNotes;
import com.projectzero.myth.MythRules;
import com.projectzero.myth.MythStanding;
import com.projectzero.sect.SectRank;
import com.projectzero.sect.SectService;
import com.projectzero.wave.base.WaveAnimal;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lorehorn (wonder encounter, never fought, invulnerable — DESIGN-DOCUMENT.md §33e).
 * Appears on Continent 1 Hanging Mist (Sky Pillars) tops in fog for players at Sect rank
 * Inner Disciple or higher. Speaks in the System's voice; once per player per in-game week,
 * fills in 3 unknown Hunter's Notes entries and gives 1 rumour about a lair lord or guardian.
 *
 * <p>Parts for Claude's model: {@code body, neck, head, horns, eyes_6, mist_beard, leg_fl, leg_fr, leg_bl, leg_br, tail}.
 * Synced state: action byte from {@link WaveAnimal}.
 * TODO(claude-sound): temple-bell resonant voice on interaction.
 */
public class LorehornEntity extends WaveAnimal {
    private static final String[] RUMOURS = {
            "message.projectzero.lorehorn.rumour.marblewidow",
            "message.projectzero.lorehorn.rumour.mismane",
            "message.projectzero.lorehorn.rumour.mire_hydra",
            "message.projectzero.lorehorn.rumour.houzhan"
    };

    public LorehornEntity(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return animalAttributes(100.0, 0.22, 0.0);
    }

    @Override
    protected Ingredient food() {
        return Ingredient.of(Items.AMETHYST_SHARD);
    }

    @Override
    protected boolean skittish() {
        return false;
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

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.isInvulnerableTo(source);
        }
        return true;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;

        if (!SectService.get(sp).rank().atLeast(SectRank.INNER_DISCIPLE)) {
            sp.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                    .append(Component.translatable("message.projectzero.lorehorn.not_worthy")
                            .withStyle(ChatFormatting.GRAY)));
            return InteractionResult.CONSUME;
        }

        long now = level().getGameTime();
        long last = MythStanding.lastLorehornVisit(sp);
        if (last > 0 && now - last < MythRules.LOREHORN_VISIT_COOLDOWN_TICKS) {
            sp.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                    .append(Component.translatable("message.projectzero.lorehorn.cooldown")
                            .withStyle(ChatFormatting.GRAY)));
            return InteractionResult.CONSUME;
        }

        MythStanding.markLorehornVisit(sp, now);
        List<ResourceLocation> pool = new ArrayList<>(AffinityRegistry.all().keySet());
        Collections.shuffle(pool);
        int granted = 0;
        for (ResourceLocation id : pool) {
            if (granted >= MythRules.LOREHORN_NOTES_PER_VISIT) break;
            if (HuntersNotes.unlockDirect(sp, id)) {
                granted++;
            }
        }
        String rumourKey = RUMOURS[random.nextInt(RUMOURS.length)];
        level().playSound(null, blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.NEUTRAL, 1.2F, 0.85F);
        sp.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                .append(Component.translatable("message.projectzero.lorehorn.notes", granted)
                        .withStyle(ChatFormatting.WHITE)));
        sp.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                .append(Component.translatable(rumourKey).withStyle(ChatFormatting.GOLD)));
        playAction(ACT_ALERT, 20);
        return InteractionResult.CONSUME;
    }
}
