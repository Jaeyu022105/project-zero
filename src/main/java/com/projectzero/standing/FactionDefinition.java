package com.projectzero.standing;

import com.projectzero.npc.dialogue.DialogueSpeaker;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Data-driven faction definition loaded from {@code data/<namespace>/factions/*.json} (§22i).
 */
public record FactionDefinition(
        String id,
        String displayNameKey,
        String descriptionKey,
        Set<String> speakerFactions,
        Set<ResourceLocation> entityTypes,
        List<ResourceLocation> entityTags,
        Map<ResourceLocation, Integer> gifts,
        Map<StandingBand, String> bandUnlockKeys,
        /** Factions that take it amiss when standing is gained here, and like it when it is lost: id to the share of the change (§16h). */
        Map<String, Double> rivals
) {
    public Component displayName() {
        return Component.translatable(displayNameKey);
    }

    public Component description() {
        return Component.translatable(descriptionKey);
    }

    /** True if {@code entity} belongs to this faction by speaker id, entity type, or entity type tag. */
    public boolean matchesEntity(@Nullable Entity entity) {
        if (entity == null) return false;
        if (entity instanceof DialogueSpeaker speaker) {
            String sf = speaker.factionId();
            if (sf != null && (sf.equals(id) || speakerFactions.contains(sf))) {
                return true;
            }
        }
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        if (key != null && entityTypes.contains(key)) {
            return true;
        }
        for (ResourceLocation tagId : entityTags) {
            TagKey<EntityType<?>> tag = TagKey.create(Registries.ENTITY_TYPE, tagId);
            if (entity.getType().is(tag)) {
                return true;
            }
        }
        return false;
    }

    /** Returns standing gained for gifting {@code item}, or 0 if not an accepted gift for this faction. */
    public int giftStanding(Item item) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
        return key == null ? 0 : gifts.getOrDefault(key, 0);
    }

    /** Returns the lang key describing what reaching {@code nextBand} unlocks, or a generic key. */
    public String unlockKeyFor(@Nullable StandingBand nextBand) {
        if (nextBand == null) {
            return bandUnlockKeys.getOrDefault(StandingBand.EXALTED, "standing.projectzero.unlock.max");
        }
        return bandUnlockKeys.getOrDefault(nextBand, "standing.projectzero.unlock.default");
    }
}
