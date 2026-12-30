package com.projectzero.worldgen.town;

import com.projectzero.association.shop.AssociationShopRegistry;
import com.projectzero.association.shop.ShopOffer;
import com.projectzero.association.shop.ShopStockData;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.economy.EconomyRules;
import com.projectzero.economy.WalletService;
import com.projectzero.standing.StandingService;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What a townsperson does for a hunter besides talking (DESIGN-DOCUMENT.md §16b "NPCs have roles"): a day-stocked
 * shop for the trades that make things, and a service for the smith, the shrine keeper, the healer, the carter
 * and the clerk. Prices and lengths live in {@link TownServiceRules}.
 */
public final class TownServices {
    private TownServices() {}

    private static final String BLESSING_DAY = com.projectzero.ProjectZero.MOD_ID + ":blessing_day";

    /** The shop list this job sells from, or null when the job sells nothing. */
    public static @Nullable String shopFor(TownJob job) {
        return switch (job) {
            case TAVERNKEEP -> AssociationShopRegistry.TAVERN_MENU;
            case BAKER -> "town_bakery";
            case SMITH_HELPER -> "town_smithy";
            case CARPENTER -> "town_carpenter";
            case TANNER -> "town_tannery";
            case STABLEHAND -> "town_stables";
            case FARMER -> "town_farm";
            case SHOPKEEP -> "town_general";
            case ALCHEMIST -> "town_alchemist";
            case SCHOLAR -> "town_scholar";
            case FISHMONGER -> "town_fish";
            default -> null;
        };
    }

    /** The shop's offers at the prices this NPC gives this player, or an empty list. */
    public static List<ShopOffer> offers(ServerPlayer player, TownsfolkEntity folk) {
        String shop = shopFor(folk.job());
        if (shop == null) return List.of();
        return EconomyRules.adjustShopOffersForNpc(player, folk, StandingService.adjustShopOffers(
                player, StandingService.FACTION_FRONTIER_TOWNS, AssociationShopRegistry.offers(shop)));
    }

    public static void openShop(ServerPlayer player, TownsfolkEntity folk) {
        String shop = shopFor(folk.job());
        if (shop == null) return;
        com.projectzero.association.AssociationService.sync(player);
        com.projectzero.network.ModNetwork.sendToPlayer(player, new com.projectzero.network.OpenTradePacket(folk.getId(), shop,
                offers(player, folk), ShopStockData.remaining(player, shop, AssociationShopRegistry.offers(shop))));
    }

    /** Service choices this job adds to its dialogue, priced for this player right now. */
    public static List<DialogueOption> options(ServerPlayer player, TownsfolkEntity folk) {
        List<DialogueOption> out = new ArrayList<>();
        if (shopFor(folk.job()) != null) {
            out.add(new DialogueOption("trade", Component.translatable(folk.job() == TownJob.TAVERNKEEP
                    ? "dialogue.projectzero.tavernkeep.choice.trade" : "dialogue.projectzero.townsfolk.choice.trade"),
                    DialogueOption.OptionKind.TRADE));
        }
        if (TownDesks.of(folk) != null) out.add(new DialogueOption("desk",
                Component.translatable("dialogue.projectzero.townsfolk.choice.desk." + folk.job().id()), DialogueOption.OptionKind.TRADE));
        switch (folk.job()) {
            case SMITH_HELPER -> {
                long cost = mendCost(player, folk);
                out.add(talk("mend", cost > 0
                        ? Component.translatable("dialogue.projectzero.townsfolk.choice.mend", player.getMainHandItem().getHoverName(), cost)
                        : Component.translatable("dialogue.projectzero.townsfolk.choice.mend_none")));
            }
            case PRIEST -> out.add(talk("bless", Component.translatable("dialogue.projectzero.townsfolk.choice.bless", blessCost(player, folk))));
            case HEALER -> out.add(talk("treat", Component.translatable("dialogue.projectzero.townsfolk.choice.treat", treatCost(player, folk))));
            case CARTER, CLERK -> out.add(talk("roads", Component.translatable("dialogue.projectzero.townsfolk.choice.roads")));
            default -> {}
        }
        return out;
    }

    private static DialogueOption talk(String id, Component label) {
        return new DialogueOption(id, label, DialogueOption.OptionKind.TALK);
    }

    /** Carries out a service and returns what the NPC says, or null when {@code optionId} is not a service of this job. */
    public static @Nullable Component perform(ServerPlayer player, TownsfolkEntity folk, String optionId) {
        return switch (optionId) {
            case "mend" -> folk.job() == TownJob.SMITH_HELPER ? mend(player, folk) : null;
            case "bless" -> folk.job() == TownJob.PRIEST ? bless(player, folk) : null;
            case "treat" -> folk.job() == TownJob.HEALER ? treat(player, folk) : null;
            case "roads" -> folk.job() == TownJob.CARTER || folk.job() == TownJob.CLERK ? roads(player, folk) : null;
            default -> null;
        };
    }

    // ---------------------------------------------------------------- smith

    private static long mendCost(ServerPlayer player, TownsfolkEntity folk) {
        ItemStack held = player.getMainHandItem();
        if (!held.isDamageableItem() || held.getDamageValue() <= 0) return 0;
        return EconomyRules.adjustBuyPriceForNpc(TownServiceRules.mendPrice(held.getDamageValue()), player, folk);
    }

    private static Component mend(ServerPlayer player, TownsfolkEntity folk) {
        long cost = mendCost(player, folk);
        if (cost <= 0) return Component.translatable("dialogue.projectzero.townsfolk.mend.nothing");
        if (!WalletService.charge(player, cost)) return poor();
        ItemStack held = player.getMainHandItem();
        held.setDamageValue(0);
        done(player, folk, SoundEvents.ANVIL_USE);
        return Component.translatable("dialogue.projectzero.townsfolk.mend.done", held.getHoverName());
    }

    // ---------------------------------------------------------------- shrine keeper

    private static long blessCost(ServerPlayer player, TownsfolkEntity folk) {
        return EconomyRules.adjustBuyPriceForNpc(TownServiceRules.BLESSING_PRICE, player, folk);
    }

    private static Component bless(ServerPlayer player, TownsfolkEntity folk) {
        CompoundTag data = player.getPersistentData();
        long day = player.server.overworld().getDayTime() / 24000L;
        if (data.contains(BLESSING_DAY) && data.getLong(BLESSING_DAY) == day)
            return Component.translatable("dialogue.projectzero.townsfolk.bless.again");
        if (!WalletService.charge(player, blessCost(player, folk))) return poor();
        data.putLong(BLESSING_DAY, day);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, TownServiceRules.BLESSING_TICKS, TownServiceRules.BLESSING_HEARTS_LEVEL));
        player.addEffect(new MobEffectInstance(MobEffects.LUCK, TownServiceRules.BLESSING_TICKS));
        done(player, folk, SoundEvents.BELL_RESONATE);
        return Component.translatable("dialogue.projectzero.townsfolk.bless.done");
    }

    // ---------------------------------------------------------------- healer

    private static long treatCost(ServerPlayer player, TownsfolkEntity folk) {
        return EconomyRules.adjustBuyPriceForNpc(TownServiceRules.treatPrice(player.getMaxHealth() - player.getHealth()), player, folk);
    }

    private static Component treat(ServerPlayer player, TownsfolkEntity folk) {
        boolean ill = player.getActiveEffects().stream().anyMatch(TownServices::ailment);
        if (player.getHealth() >= player.getMaxHealth() && !ill)
            return Component.translatable("dialogue.projectzero.townsfolk.treat.nothing");
        if (!WalletService.charge(player, treatCost(player, folk))) return poor();
        player.setHealth(player.getMaxHealth());
        List.copyOf(player.getActiveEffects()).stream().filter(TownServices::ailment)
                .forEach(e -> player.removeEffect(e.getEffect()));
        done(player, folk, SoundEvents.BREWING_STAND_BREW);
        return Component.translatable("dialogue.projectzero.townsfolk.treat.done");
    }

    /** Only everyday vanilla ailments: effects of our own (curses, the mana-dead zone) are not a clinic's business. */
    private static boolean ailment(MobEffectInstance e) {
        return e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                && e.getEffect().unwrapKey().map(k -> k.location().getNamespace().equals("minecraft")).orElse(false);
    }

    // ---------------------------------------------------------------- roads

    /** Name, distance and bearing of the nearest other settlement that is known to this world. */
    private static Component roads(ServerPlayer player, TownsfolkEntity folk) {
        BlockPos here = folk.blockPosition();
        String home = folk.npcPlaces() != null ? folk.npcPlaces().townId() : "";
        TownSavedData.TownRecord best = null;
        double bestD = Double.MAX_VALUE;
        for (TownSavedData.TownRecord t : TownSavedData.get(player.serverLevel()).all()) {
            double d = Math.hypot(t.center().getX() - here.getX(), t.center().getZ() - here.getZ());
            if (t.id().equals(home) || d < t.radius() || d >= bestD) continue;
            best = t;
            bestD = d;
        }
        if (best == null) return Component.translatable("dialogue.projectzero.townsfolk.roads.none");
        double a = Math.toDegrees(Math.atan2(best.center().getX() - here.getX(), -(best.center().getZ() - here.getZ())));
        String way = new String[]{"n", "ne", "e", "se", "s", "sw", "w", "nw"}[Math.floorMod((int) Math.round(a / 45.0), 8)];
        return Component.translatable("dialogue.projectzero.townsfolk.roads.town", best.name(),
                Component.translatable("direction.projectzero." + way), (int) (Math.round(bestD / 50.0) * 50));
    }

    private static Component poor() { return Component.translatable("dialogue.projectzero.townsfolk.poor"); }

    private static void done(ServerPlayer player, TownsfolkEntity folk, SoundEvent sound) {
        com.projectzero.npc.mind.NpcMind.recordHelped(folk, player, 0.6F);
        player.level().playSound(null, folk.blockPosition(), sound, SoundSource.NEUTRAL, 0.6F, 1.0F);
    }
}
