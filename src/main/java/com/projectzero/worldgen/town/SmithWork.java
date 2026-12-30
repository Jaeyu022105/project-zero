package com.projectzero.worldgen.town;

import com.projectzero.ProjectZero;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.forged.ForgedWeapon;
import com.projectzero.economy.EconomyRules;
import com.projectzero.economy.WalletService;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * The smith's two big jobs (DESIGN-DOCUMENT.md §16b): forging one of the monster weapons out of the parts and two
 * old weapons a hunter hands in, and working monster crystals into the weapon in their hand. Numbers live in
 * {@link TownServiceRules}.
 */
final class SmithWork {
    private SmithWork() {}

    static final String FORGE = "forge_";

    // ---------------------------------------------------------------- forging

    /** What the smith can make from what the player carries: one line each, dearest part first. */
    static List<DialogueOption> forgeOptions(ServerPlayer player, TownsfolkEntity folk) {
        List<DialogueOption> out = new ArrayList<>();
        List<ItemStack> scrap = oldWeapons(player);
        if (scrap.size() < TownServiceRules.FORGE_OLD_WEAPONS) return out;
        ForgedWeapon[] all = ForgedWeapon.values();
        for (int i = all.length - 1; i >= 0 && out.size() < TownServiceRules.MAX_ORDERS; i--) {
            ForgedWeapon w = all[i];
            if (folk.townTier() < forgeTier(w) || count(player, w.signaturePart()) < TownServiceRules.FORGE_PARTS) continue;
            out.add(new DialogueOption(FORGE + w.id, Component.translatable("dialogue.projectzero.townsfolk.choice.forge_one",
                    Component.translatable(w.nameKey()), TownServiceRules.FORGE_PARTS, w.signaturePart().getDescription(),
                    scrap.get(0).getHoverName(), scrap.get(1).getHoverName(), forgeCost(player, folk, w)),
                    DialogueOption.OptionKind.ACTION));
        }
        return out;
    }

    /** Says what is missing: old weapons, parts, or a smith in a bigger town. */
    static Component forgeAdvice(ServerPlayer player, TownsfolkEntity folk) {
        for (ForgedWeapon w : ForgedWeapon.values()) {
            if (count(player, w.signaturePart()) <= 0) continue;
            if (folk.townTier() < forgeTier(w)) {
                return Component.translatable("dialogue.projectzero.townsfolk.forge.bigger_town",
                        w.signaturePart().getDescription(), Component.translatable(w.nameKey()));
            }
            return Component.translatable("dialogue.projectzero.townsfolk.forge.need", Component.translatable(w.nameKey()),
                    TownServiceRules.FORGE_PARTS, w.signaturePart().getDescription(), TownServiceRules.FORGE_OLD_WEAPONS);
        }
        return Component.translatable("dialogue.projectzero.townsfolk.forge.no_parts", TownServiceRules.FORGE_OLD_WEAPONS);
    }

    static Component forge(ServerPlayer player, TownsfolkEntity folk, String id) {
        ForgedWeapon w = null;
        for (ForgedWeapon f : ForgedWeapon.values()) if (f.id.equals(id)) w = f;
        List<ItemStack> scrap = oldWeapons(player);
        if (w == null || folk.townTier() < forgeTier(w) || scrap.size() < TownServiceRules.FORGE_OLD_WEAPONS
                || count(player, w.signaturePart()) < TownServiceRules.FORGE_PARTS) {
            return forgeAdvice(player, folk);
        }
        if (!WalletService.charge(player, forgeCost(player, folk, w))) return TownServices.poor();
        for (int i = 0; i < TownServiceRules.FORGE_OLD_WEAPONS; i++) scrap.get(i).shrink(1);
        take(player, w.signaturePart(), TownServiceRules.FORGE_PARTS);
        ItemStack made = new ItemStack(BuiltInRegistries.ITEM.get(ProjectZero.id(w.id)));
        Component name = made.getHoverName();
        give(player, made);
        TownServices.done(player, folk, SoundEvents.ANVIL_USE);
        hammer(folk);
        return Component.translatable("dialogue.projectzero.townsfolk.forge.done", name);
    }

    private static int forgeTier(ForgedWeapon w) {
        return switch (w.rarity) {
            case COMMON, UNCOMMON -> 1;
            case RARE -> 2;
            case EPIC -> 3;
        };
    }

    private static long forgeCost(ServerPlayer player, TownsfolkEntity folk, ForgedWeapon w) {
        return EconomyRules.adjustBuyPriceForNpc(TownServiceRules.forgePrice(forgeTier(w)), player, folk);
    }

    /**
     * Weapons the smith may melt down: plain ones only. Anything enchanted, named, improved or of a better make is
     * left alone, and so is what the player holds.
     */
    private static List<ItemStack> oldWeapons(ServerPlayer player) {
        List<ItemStack> out = new ArrayList<>();
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.items.size() && out.size() < TownServiceRules.FORGE_OLD_WEAPONS; i++) {
            ItemStack s = inv.items.get(i);
            if (i == inv.selected || s.isEmpty() || s.getRarity() != Rarity.COMMON || s.isEnchanted()
                    || s.has(DataComponents.CUSTOM_NAME) || level(s) > 0) continue;
            WeaponClass wc = WeaponClassRules.classifyByItemType(s);
            if (wc != null && wc != WeaponClass.TOOL && wc != WeaponClass.FIST) out.add(s);
        }
        return out;
    }

    // ---------------------------------------------------------------- enhancing

    static int level(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SMITH_LEVEL.get(), 0);
    }

    private static Item crystal(int level) {
        return switch (level) {
            case 1 -> ModMaterials.MONSTER_CRYSTAL_E.get();
            case 2 -> ModMaterials.MONSTER_CRYSTAL_D.get();
            case 3 -> ModMaterials.MONSTER_CRYSTAL_C.get();
            case 4 -> ModMaterials.MONSTER_CRYSTAL_B.get();
            default -> ModMaterials.MONSTER_CRYSTAL_A.get();
        };
    }

    private static boolean canEnhance(ItemStack held) {
        if (held.isEmpty() || held.getMaxStackSize() > 1) return false;
        return modifiers(held).modifiers().stream().anyMatch(e -> e.attribute().is(Attributes.ATTACK_DAMAGE)
                && e.slot().test(net.minecraft.world.entity.EquipmentSlot.MAINHAND));
    }

    private static ItemAttributeModifiers modifiers(ItemStack stack) {
        ItemAttributeModifiers own = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        return own.modifiers().isEmpty() ? stack.getItem().getDefaultAttributeModifiers(stack) : own;
    }

    static Component enhanceLabel(ServerPlayer player, TownsfolkEntity folk) {
        ItemStack held = player.getMainHandItem();
        int next = level(held) + 1;
        if (!canEnhance(held) || next > TownServiceRules.maxEnhance(folk.townTier())) {
            return Component.translatable("dialogue.projectzero.townsfolk.choice.enhance_none");
        }
        return Component.translatable("dialogue.projectzero.townsfolk.choice.enhance", held.getHoverName(), next,
                TownServiceRules.ENHANCE_CRYSTALS, crystal(next).getDescription(), enhanceCost(player, folk, next));
    }

    private static long enhanceCost(ServerPlayer player, TownsfolkEntity folk, int next) {
        return EconomyRules.adjustBuyPriceForNpc(TownServiceRules.enhancePrice(next), player, folk);
    }

    static Component enhance(ServerPlayer player, TownsfolkEntity folk) {
        ItemStack held = player.getMainHandItem();
        if (!canEnhance(held)) return Component.translatable("dialogue.projectzero.townsfolk.enhance.nothing");
        int next = level(held) + 1;
        if (next > TownServiceRules.ENHANCE_MAX) return Component.translatable("dialogue.projectzero.townsfolk.enhance.max", held.getHoverName());
        if (next > TownServiceRules.maxEnhance(folk.townTier())) {
            return Component.translatable("dialogue.projectzero.townsfolk.enhance.bigger_town", held.getHoverName());
        }
        Item crystal = crystal(next);
        if (count(player, crystal) < TownServiceRules.ENHANCE_CRYSTALS) {
            return Component.translatable("dialogue.projectzero.townsfolk.enhance.need", TownServiceRules.ENHANCE_CRYSTALS, crystal.getDescription());
        }
        if (!WalletService.charge(player, enhanceCost(player, folk, next))) return TownServices.poor();
        take(player, crystal, TownServiceRules.ENHANCE_CRYSTALS);
        // one modifier with a fixed id: each grade replaces the last instead of piling up
        held.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers(held).withModifierAdded(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(ProjectZero.id("smith_work"), next * TownServiceRules.ENHANCE_DAMAGE,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND));
        held.set(ModDataComponents.SMITH_LEVEL.get(), next);
        List<Component> lore = new ArrayList<>(held.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
        String key = "tooltip.projectzero.smith_work";
        lore.removeIf(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().equals(key));
        lore.add(0, Component.translatable(key, next).withStyle(s -> s.withColor(ChatFormatting.GOLD).withItalic(false)));
        held.set(DataComponents.LORE, new ItemLore(lore));
        TownServices.done(player, folk, SoundEvents.SMITHING_TABLE_USE);
        hammer(folk);
        return Component.translatable("dialogue.projectzero.townsfolk.enhance.done", held.getHoverName(), next);
    }

    // ---------------------------------------------------------------- shared

    private static void hammer(TownsfolkEntity folk) {
        if (!folk.isForcedAnim()) folk.playTimedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_SMITH_HAMMER, 40);
        if (folk.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, folk.getX(), folk.getY() + 1.1, folk.getZ(),
                    12, 0.35, 0.15, 0.35, 0.15);
        }
    }

    static int count(ServerPlayer player, Item item) {
        return player.getInventory().countItem(item);
    }

    static void take(ServerPlayer player, Item item, int n) {
        player.getInventory().clearOrCountMatchingItems(s -> s.is(item), n, player.inventoryMenu.getCraftSlots());
        player.inventoryMenu.broadcastChanges();
    }

    static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        player.inventoryMenu.broadcastChanges();
    }
}
