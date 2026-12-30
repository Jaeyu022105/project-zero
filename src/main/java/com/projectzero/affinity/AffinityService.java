package com.projectzero.affinity;

import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.ShieldRules;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.moves.MoveRunner;
import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SkillVisualPacket;
import com.projectzero.registry.ModDataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Set;

/**
 * Core Affinity 2.0 combat resolver (DESIGN-DOCUMENT.md §22b): resolves every mob's
 * {@link AffinityProfile}, computes incoming physical + elemental {@link DamageTag}s,
 * scales damage, shows [WEAK]/[RESIST] hit tags, and triggers elemental ailments.
 */
public final class AffinityService {
    private AffinityService() {}

    /** Resolves the effective affinity profile for any living entity (JSON first, then NBT/vanilla defaults). */
    public static AffinityProfile profileOf(LivingEntity entity) {
        ResourceLocation key = EntityType.getKey(entity.getType());
        AffinityProfile fromJson = AffinityRegistry.get(key);
        if (fromJson != null) return fromJson;

        String tagged = entity.getPersistentData().getString("pz_boss_kind");
        MobKind forced = MobKind.byName(tagged);
        if (forced != null) return forced.defaultProfile();

        return defaultKindFor(entity).defaultProfile();
    }

    public static AffinityProfile profileOfType(EntityType<?> type) {
        ResourceLocation key = EntityType.getKey(type);
        AffinityProfile fromJson = AffinityRegistry.get(key);
        if (fromJson != null) return fromJson;
        if (type.is(EntityTypeTags.UNDEAD)) return MobKind.UNDEAD.defaultProfile();
        if (type == EntityType.IRON_GOLEM) return MobKind.CONSTRUCT.defaultProfile();
        if (type == EntityType.SLIME || type == EntityType.MAGMA_CUBE) return MobKind.OOZE.defaultProfile();
        if (type == EntityType.ENDER_DRAGON) return MobKind.DRACONIC.defaultProfile();
        if (type == EntityType.VEX || type == EntityType.ALLAY) return MobKind.SPIRIT.defaultProfile();
        return MobKind.BEAST.defaultProfile();
    }

    private static MobKind defaultKindFor(LivingEntity e) {
        if (e.getType().is(EntityTypeTags.UNDEAD)) return MobKind.UNDEAD;
        if (e instanceof Guardian) return MobKind.AQUATIC;
        if (e instanceof EnderDragon) return MobKind.DRACONIC;
        if (e instanceof EnderMan || e instanceof Shulker || e.getType() == EntityType.WARDEN) return MobKind.ABYSSAL;
        if (e instanceof Blaze || e instanceof Ghast || e instanceof AbstractPiglin) return MobKind.INFERNAL;
        if (e instanceof Slime) return MobKind.OOZE;
        if (e instanceof Vex) return MobKind.SPIRIT;
        if (e.getType() == EntityType.IRON_GOLEM) return MobKind.CONSTRUCT;
        if (e instanceof AbstractIllager || e instanceof Witch || e instanceof Player) return MobKind.HUMANOID;
        return MobKind.BEAST;
    }

    /** Returns the active weapon-oil element on {@code stack} if unexpired, or null. */
    public static @Nullable DamageTag activeOilElement(ItemStack stack, long gameTime) {
        if (stack.isEmpty()) return null;
        String raw = stack.get(ModDataComponents.WEAPON_OIL_ELEMENT.get());
        Long until = stack.get(ModDataComponents.WEAPON_OIL_UNTIL.get());
        if (raw == null || until == null || gameTime >= until) return null;
        DamageTag tag = DamageTag.byName(raw);
        return (tag != null && tag.isElemental()) ? tag : null;
    }

    /** Collects all incoming {@link DamageTag}s for a hurt event. */
    public static Set<DamageTag> incomingTags(DamageSource source, LivingEntity target) {
        EnumSet<DamageTag> tags = EnumSet.noneOf(DamageTag.class);
        Entity attacker = source.getEntity();
        Entity direct = source.getDirectEntity();

        // 0. A player's spell hit carries its element (MAGIC-COMBAT-PLAN §7, §11).
        com.projectzero.magic.MagicElement spellEl = com.projectzero.magic.MagicDamage.activeElement();
        if (spellEl != null && attacker instanceof ServerPlayer) {
            DamageTag t = spellEl.damageTag();
            if (t != null) tags.add(t);
            return tags;
        }

        // 1. Active skill cast via BossAffinity.begin/end.
        ServerPlayer skillCaster = BossAffinity.activeCaster();
        BossAffinity.Element skillEl = BossAffinity.activeElement();
        if (skillCaster != null && skillEl != null && attacker == skillCaster) {
            if (skillEl == BossAffinity.Element.PHYSICAL) {
                WeaponClass wc = WeaponClassRules.forPlayer(skillCaster);
                tags.add(DamageTag.physicalFor(wc));
            } else {
                DamageTag mapped = mapBossElement(skillEl);
                if (mapped != null) tags.add(mapped);
            }
            DamageTag oil = activeOilElement(skillCaster.getMainHandItem(), skillCaster.level().getGameTime());
            if (oil != null) tags.add(oil);
            return tags;
        }

        // 2. Projectiles (arrows/tridents = Pierce).
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            tags.add(DamageTag.PIERCE);
            return tags;
        }

        // 3. Direct melee hit from a player (shield bash = Blunt, else WeaponClass + active oil).
        if (direct instanceof ServerPlayer player && attacker == player) {
            if (ShieldRules.isBashHitThisTick(target)) {
                tags.add(DamageTag.BLUNT);
            } else {
                WeaponClass wc = MoveRunner.strikeClass(player);
                tags.add(DamageTag.physicalFor(wc));
                // The oil of the blade that struck; a gauntlet strike beside a weapon carries none.
                DamageTag oil = activeOilElement(MoveRunner.strikeWeapon(player), player.level().getGameTime());
                if (oil != null) tags.add(oil);
                // The blessing of the Upturned Palms rides on every blow (§28d).
                if (player.hasEffect(com.projectzero.shrine.ShrineContent.SUN_BLESSING.getHolder().orElseThrow())) tags.add(DamageTag.SUN);
            }
        }
        return tags;
    }

    private static @Nullable DamageTag mapBossElement(BossAffinity.Element el) {
        return switch (el) {
            case SUN -> DamageTag.SUN;
            case STORM -> DamageTag.STORM;
            case HEX -> DamageTag.HEX;
            case SOUL -> DamageTag.SOUL;
            case PHYSICAL -> null;
        };
    }

    /** Applies Affinity 2.0 scaling, hit tags, and elemental ailments to {@code event}. */
    public static void handleLivingHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide() || target instanceof Player) return;

        Set<DamageTag> tags = incomingTags(event.getSource(), target);
        if (tags.isEmpty()) return;

        AffinityProfile profile = profileOf(target);
        float mult = profile.multiplier(tags);
        if (Math.abs(mult - 1.0F) > 0.01F) {
            event.setAmount(event.getAmount() * mult);
            if (event.getSource().getEntity() instanceof ServerPlayer player) {
                ModNetwork.sendToPlayer(player, new SkillVisualPacket(
                        target.getId(), ClientSkillVisuals.Kind.TAG.ordinal(), mult > 1.0F ? 1 : 0, 24));
            }
        }

        LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity le ? le : null;
        for (DamageTag tag : tags) {
            if (tag.isElemental()) {
                AilmentService.applyElementalAilment(tag, target, attacker);
            }
        }
    }
}
