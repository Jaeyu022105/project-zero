package com.projectzero.peoples;

import com.projectzero.association.AssociationService;
import com.projectzero.association.shop.AssociationShopRegistry;
import com.projectzero.association.shop.ShopStockData;
import com.projectzero.economy.EconomyRules;
import com.projectzero.economy.WalletService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenTradePacket;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.npc.mind.NpcMind;
import com.projectzero.npc.schedule.ScheduleBlock;
import com.projectzero.standing.StandingBand;
import com.projectzero.standing.StandingService;
import com.projectzero.worldgen.town.TownServiceRules;
import com.projectzero.worldgen.town.TownServices;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** What elves and dwarves say, and what each trade among them does for a hunter (DESIGN-DOCUMENT.md §52). */
final class FolkDialogue {
    private FolkDialogue() {}

    private static final String DATA = com.projectzero.ProjectZero.MOD_ID + ":folk";
    static final net.minecraft.resources.ResourceLocation RUNE = com.projectzero.ProjectZero.id("dwarf_rune");
    private static final int LINES = 3, GOSSIP = 8;

    /** Something a people asks for on a day. */
    private record Errand(Item item, int count) {}

    private static final Errand[] ELVEN = {new Errand(Items.GLOW_BERRIES, 12), new Errand(Items.BONE_MEAL, 24), new Errand(Items.HONEYCOMB, 6),
            new Errand(Items.AMETHYST_SHARD, 8), new Errand(Items.MOSS_BLOCK, 16), new Errand(Items.STRING, 16), new Errand(Items.FEATHER, 16)};
    private static final Errand[] DWARVEN = {new Errand(Items.RAW_IRON, 16), new Errand(Items.COAL, 32), new Errand(Items.RAW_GOLD, 8),
            new Errand(Items.REDSTONE, 24), new Errand(Items.LEATHER, 8), new Errand(Items.OAK_LOG, 32), new Errand(Items.WHEAT, 24)};

    static DialogueView open(FolkEntity folk, ServerPlayer player) {
        Component line;
        if (StandingService.isColdShouldered(player, folk.factionId()) || StandingService.band(player, folk.factionId()) == StandingBand.HOSTILE) {
            return view(folk, tr("cold." + folk.factionId()), List.of(bye()));
        }
        if (folk.currentScheduleBlock() == ScheduleBlock.SLEEP) line = tr("sleepy." + folk.factionId());
        else line = folk.currentScheduleBlock() == ScheduleBlock.WORK ? workLine(folk) : gossip(folk);
        return view(folk, line, options(folk, player));
    }

    static @Nullable DialogueView choose(FolkEntity folk, ServerPlayer player, String id) {
        if ("bye".equals(id)) return null;
        if (id.startsWith("gm")) return FolkTrials.choose(folk, player, id);
        Component said = switch (id) {
            case "gossip" -> gossip(folk);
            case "work" -> workLine(folk);
            case "enchant" -> folk.role().service() == FolkRole.Service.ENCHANT ? enchant(folk, player) : null;
            case "rune" -> folk.role().service() == FolkRole.Service.RUNE ? rune(folk, player) : null;
            case "mend" -> folk.role().service() == FolkRole.Service.MEND ? mend(folk, player) : null;
            case "song" -> folk.role().service() == FolkRole.Service.SONG ? song(folk, player) : null;
            case "errand" -> folk.role().service() == FolkRole.Service.ERRAND ? askErrand(folk, player) : null;
            case "errand_give" -> folk.role().service() == FolkRole.Service.ERRAND ? giveErrand(folk, player) : null;
            default -> null;
        };
        if ("trade".equals(id) && folk.shopId() != null && awake(folk)) {
            openShop(folk, player);
            return null;
        }
        return said == null ? null : view(folk, said, options(folk, player));
    }

    private static boolean awake(FolkEntity folk) { return folk.currentScheduleBlock() != ScheduleBlock.SLEEP; }

    private static List<DialogueOption> options(FolkEntity folk, ServerPlayer player) {
        List<DialogueOption> out = new ArrayList<>();
        FolkTrials.options(folk, player, out);
        if (awake(folk)) {
            if (folk.shopId() != null) out.add(new DialogueOption("trade", tr("option.trade"), OptionKind.TRADE));
            ItemStack held = player.getMainHandItem();
            int tier = tier(folk, player);
            switch (folk.role().service()) {
                case ENCHANT -> out.add(act("enchant", tier < 0 ? tr("option.enchant_locked")
                        : tr("option.enchant", held.isEmpty() ? tr("your_hands") : held.getHoverName(), price(FolkRules.ENCHANT_PRICE[tier], player, folk))));
                case RUNE -> out.add(act("rune", tier < 0 ? tr("option.rune_locked")
                        : tr("option.rune", held.isEmpty() ? tr("your_hands") : held.getHoverName(), price(FolkRules.RUNE_PRICE[tier], player, folk))));
                case MEND -> out.add(act("mend", mendPrice(folk, player) > 0 ? tr("option.mend", held.getHoverName(), mendPrice(folk, player)) : tr("option.mend_none")));
                case SONG -> out.add(act("song", tr("option.song")));
                case ERRAND -> {
                    Errand e = errand(folk.people(), player);
                    if (doneToday(folk.people(), player)) break;
                    out.add(act("errand", tr("option.errand")));
                    if (player.getInventory().countItem(e.item) >= e.count)
                        out.add(act("errand_give", tr("option.errand_give", e.count, e.item.getDescription())));
                }
                case NONE -> {}
            }
        }
        out.add(new DialogueOption("gossip", tr("option.gossip"), OptionKind.TALK));
        if (awake(folk)) out.add(new DialogueOption("work", tr("option.work"), OptionKind.TALK));
        out.add(bye());
        return out;
    }

    static DialogueOption act(String id, Component label) { return new DialogueOption(id, label, OptionKind.ACTION); }

    static DialogueOption bye() { return new DialogueOption("bye", Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE); }

    static DialogueView view(FolkEntity folk, Component line, List<DialogueOption> options) {
        return new DialogueView(folk.getId(), Component.literal(folk.folkName()), folk.role().title(), line, options);
    }

    static MutableComponent tr(String key, Object... args) { return Component.translatable("folk.projectzero." + key, args); }

    private static Component workLine(FolkEntity folk) { return tr("line." + folk.role().id() + "." + folk.getRandom().nextInt(LINES)); }

    private static Component gossip(FolkEntity folk) { return tr("gossip." + folk.factionId() + "." + folk.getRandom().nextInt(GOSSIP)); }

    // ------------------------------------------------------------------ trades

    private static void openShop(FolkEntity folk, ServerPlayer player) {
        AssociationService.sync(player);
        ModNetwork.sendToPlayer(player, new OpenTradePacket(folk.getId(), folk.shopId(), TownServices.offers(player, folk),
                ShopStockData.remaining(player, folk.shopId(), AssociationShopRegistry.offers(folk.shopId()))));
    }

    /** 0 to 3 for friendly to exalted, -1 below. */
    private static int tier(FolkEntity folk, ServerPlayer player) {
        return Math.min(3, StandingService.band(player, folk.factionId()).ordinal() - StandingBand.FRIENDLY.ordinal());
    }

    private static long price(long base, ServerPlayer player, FolkEntity folk) { return EconomyRules.adjustBuyPriceForNpc(base, player, folk); }

    private static Component enchant(FolkEntity folk, ServerPlayer player) {
        int tier = tier(folk, player);
        ItemStack held = player.getMainHandItem();
        if (tier < 0) return tr("enchant.stranger");
        if (held.isEmpty() || held.getCount() != 1 || !held.isEnchantable()) return tr("enchant.not_this");
        var pool = player.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getTag(EnchantmentTags.IN_ENCHANTING_TABLE);
        if (pool.isEmpty()) return tr("enchant.not_this");
        var picked = EnchantmentHelper.selectEnchantment(player.getRandom(), held, FolkRules.ENCHANT_LEVEL[tier], pool.get().stream());
        if (picked.isEmpty()) return tr("enchant.not_this");
        if (!WalletService.charge(player, price(FolkRules.ENCHANT_PRICE[tier], player, folk))) return tr("poor");
        picked.forEach(e -> held.enchant(e.enchantment, e.level));
        done(folk, player, SoundEvents.ENCHANTMENT_TABLE_USE);
        return tr("enchant.done", held.getHoverName());
    }

    /** A dwarven rune: a small lasting strength cut into a weapon or a piece of armour, once per piece. */
    private static Component rune(FolkEntity folk, ServerPlayer player) {
        int tier = tier(folk, player);
        ItemStack held = player.getMainHandItem();
        if (tier < 0) return tr("rune.stranger");
        if (held.isEmpty() || held.getCount() != 1 || !held.isDamageableItem()) return tr("rune.not_this");
        ItemAttributeModifiers mods = held.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (mods.modifiers().isEmpty()) mods = held.getItem().getDefaultAttributeModifiers(held);
        boolean armor = held.getItem() instanceof ArmorItem;
        if (!armor && mods.modifiers().stream().noneMatch(m -> m.attribute().is(Attributes.ATTACK_DAMAGE))) return tr("rune.not_this");
        if (mods.modifiers().stream().anyMatch(m -> m.modifier().id().equals(RUNE))) return tr("rune.again");
        if (!WalletService.charge(player, price(FolkRules.RUNE_PRICE[tier], player, folk))) return tr("poor");
        EquipmentSlot slot = armor ? ((ArmorItem) held.getItem()).getEquipmentSlot() : EquipmentSlot.MAINHAND;
        held.set(DataComponents.ATTRIBUTE_MODIFIERS, mods.withModifierAdded(armor ? Attributes.ARMOR : Attributes.ATTACK_DAMAGE,
                new AttributeModifier(RUNE, armor ? FolkRules.RUNE_ARMOR[tier] : FolkRules.RUNE_DAMAGE[tier], AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.bySlot(slot)));
        var lore = held.getOrDefault(DataComponents.LORE, net.minecraft.world.item.component.ItemLore.EMPTY);
        held.set(DataComponents.LORE, lore.withLineAdded(tr(armor ? "rune.mountain" : "rune.hammer").withStyle(net.minecraft.ChatFormatting.GOLD)));
        done(folk, player, SoundEvents.SMITHING_TABLE_USE);
        return tr("rune.done", held.getHoverName());
    }

    private static long mendPrice(FolkEntity folk, ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        return held.isDamageableItem() && held.getDamageValue() > 0 ? price(TownServiceRules.mendPrice(held.getDamageValue()), player, folk) : 0;
    }

    private static Component mend(FolkEntity folk, ServerPlayer player) {
        long cost = mendPrice(folk, player);
        if (cost <= 0) return tr("mend.nothing");
        if (!WalletService.charge(player, cost)) return tr("poor");
        player.getMainHandItem().setDamageValue(0);
        done(folk, player, SoundEvents.ANVIL_USE);
        return tr("mend.done", player.getMainHandItem().getHoverName());
    }

    private static Component song(FolkEntity folk, ServerPlayer player) {
        CompoundTag t = data(player);
        if (t.getLong("SongDay") == day(player) + 1) return tr("song.again");
        t.putLong("SongDay", day(player) + 1);
        int level = Math.max(0, tier(folk, player)) / 2;
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, FolkRules.SONG_TICKS, level));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, FolkRules.SONG_TICKS));
        player.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.NOTE, folk.getX(), folk.getY() + 2.2, folk.getZ(), 10, 0.6, 0.3, 0.6, 1);
        done(folk, player, SoundEvents.AMETHYST_BLOCK_CHIME);
        return tr("song.done." + player.getRandom().nextInt(3));
    }

    private static void done(FolkEntity folk, ServerPlayer player, SoundEvent sound) {
        NpcMind.recordHelped(folk, player, 0.6F);
        StandingService.onTrade(player, folk.factionId(), 4);
        player.level().playSound(null, folk.blockPosition(), sound, SoundSource.NEUTRAL, 0.7F, 1.0F);
    }

    // ------------------------------------------------------------------ errands

    static CompoundTag data(Player player) {
        CompoundTag all = player.getPersistentData();
        if (!all.contains(DATA)) all.put(DATA, new CompoundTag());
        return all.getCompound(DATA);
    }

    static void copy(Player from, Player to) { to.getPersistentData().put(DATA, data(from).copy()); }

    private static long day(ServerPlayer player) { return player.server.overworld().getDayTime() / 24000L; }

    private static boolean doneToday(People people, ServerPlayer player) { return data(player).getLong(people.faction() + "Day") == day(player) + 1; }

    static int errandsDone(People people, Player player) { return data(player).getInt(people.faction() + "Errands"); }

    private static Errand errand(People people, ServerPlayer player) {
        Errand[] all = people == People.ELVES ? ELVEN : DWARVEN;
        return all[Math.floorMod((int) (day(player) * 5 + player.getUUID().hashCode() % 7), all.length)];
    }

    private static Component askErrand(FolkEntity folk, ServerPlayer player) {
        Errand e = errand(folk.people(), player);
        return tr("errand." + folk.factionId(), e.count, e.item.getDescription());
    }

    private static Component giveErrand(FolkEntity folk, ServerPlayer player) {
        People people = folk.people();
        Errand e = errand(people, player);
        if (doneToday(people, player) || player.getInventory().countItem(e.item) < e.count) return askErrand(folk, player);
        player.getInventory().clearOrCountMatchingItems(s -> s.is(e.item), e.count, player.inventoryMenu.getCraftSlots());
        player.containerMenu.broadcastChanges();
        CompoundTag t = data(player);
        t.putLong(people.faction() + "Day", day(player) + 1);
        t.putInt(people.faction() + "Errands", errandsDone(people, player) + 1);
        StandingService.addStanding(player, folk.factionId(), FolkRules.ERRAND_STANDING);
        WalletService.pay(player, FolkRules.ERRAND_PAY);
        NpcMind.recordHelped(folk, player, 1.0F);
        player.level().playSound(null, folk.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.8F, 1.1F);
        return tr("errand." + folk.factionId() + ".done");
    }
}
