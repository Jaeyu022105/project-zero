package com.projectzero.worldgen.town;

import com.projectzero.ProjectZero;
import com.projectzero.board.Board;
import com.projectzero.board.BoardService;
import com.projectzero.curio.CurioDesk;
import com.projectzero.economy.WalletService;
import com.projectzero.equipment.AccessoryData;
import com.projectzero.equipment.EquipmentRules;
import com.projectzero.jobs.JobRarity;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A craft for each continent that no other civilization knows (DESIGN-DOCUMENT §16b, §16e). The first kingdom's
 * Oathbinder swears a thing to its owner so it survives one death; the modern continent's Mana Engineer rolls an
 * accessory anew; the temple towns' Sky Monk gives a blessing for the day; the islands' Rune-Carver cuts runes deeper.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CivCrafts implements BoardService.Desk {
    private static final String OATH = ProjectZero.MOD_ID + "_oath", KEPT = ProjectZero.MOD_ID + ":oath_kept", MONK_DAY = ProjectZero.MOD_ID + ":monk_day";

    private final TownJob job;

    public CivCrafts(TownJob job) { this.job = job; }

    /** The keeper of this land's own craft. */
    public static @Nullable TownJob jobOf(Continent c) {
        return switch (c) {
            case FIRST -> TownJob.OATHBINDER;
            case SECOND -> TownJob.MANA_ENGINEER;
            case THIRD -> TownJob.SKY_MONK;
            case FOURTH -> TownJob.RUNE_CARVER;
        };
    }

    private enum Rune {
        EDGE(Enchantments.SHARPNESS), WARD(Enchantments.PROTECTION), ENDURANCE(Enchantments.UNBREAKING), HASTE(Enchantments.EFFICIENCY),
        FLIGHT(Enchantments.POWER), FEATHER(Enchantments.FEATHER_FALLING);

        final ResourceKey<Enchantment> cut;
        Rune(ResourceKey<Enchantment> cut) { this.cut = cut; }
        String key() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    private enum Blessing {
        CLOUDSTEP(Items.FEATHER, MobEffects.MOVEMENT_SPEED, MobEffects.JUMP), STONE_BREATH(Items.STONE, MobEffects.HEALTH_BOOST, MobEffects.FIRE_RESISTANCE),
        CLEAR_SIGHT(Items.ENDER_EYE, MobEffects.NIGHT_VISION, MobEffects.LUCK);

        final net.minecraft.world.item.Item icon;
        final Holder<MobEffect> a, b;
        Blessing(net.minecraft.world.item.Item icon, Holder<MobEffect> a, Holder<MobEffect> b) {
            this.icon = icon;
            this.a = a;
            this.b = b;
        }
        String key() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    // ---------------------------------------------------------------- the window

    @Override
    public Board board(ServerPlayer p, String wanted) {
        Board.Builder b = new Board.Builder(Component.translatable("screen.projectzero.craft." + job.id()));
        b.subtitle(Component.translatable("craft.projectzero." + job.id() + ".sub"));
        Inventory inv = p.getInventory();
        switch (job) {
            case OATHBINDER -> {
                for (int i = 0; i < size(inv); i++) {
                    ItemStack s = inv.getItem(i);
                    if (s.isEmpty() || s.getMaxStackSize() != 1) continue;
                    boolean sworn = sworn(s);
                    b.row("i" + i, s, s.getHoverName(), Component.translatable(sworn ? "craft.projectzero.oath.sworn" : "craft.projectzero.oath.free"),
                            price("swear", CivCraftRules.OATH_PRICE, p, !sworn));
                }
            }
            case MANA_ENGINEER -> {
                for (int i = 0; i < size(inv); i++) {
                    AccessoryData d = inv.getItem(i).get(ModDataComponents.ACCESSORY_DATA.get());
                    if (d == null) continue;
                    long cost = CivCraftRules.retunePrice(d);
                    b.row("i" + i, inv.getItem(i), inv.getItem(i).getHoverName(), CurioDesk.describe(inv.getItem(i)),
                            named("stats", "craft.projectzero.engineer.stats", cost, p, true),
                            named("line", "craft.projectzero.engineer.line", cost, p, d.rarity() != JobRarity.COMMON));
                }
            }
            case SKY_MONK -> {
                boolean had = blessedToday(p);
                for (Blessing x : Blessing.values()) b.row(x.key(), new ItemStack(x.icon), Component.translatable("craft.projectzero.monk." + x.key()),
                        Component.translatable("craft.projectzero.monk." + x.key() + ".tip"), price("bless", CivCraftRules.MONK_PRICE, p, !had));
            }
            case RUNE_CARVER -> {
                for (Rune r : Rune.values()) b.tab(r.key(), Component.translatable("craft.projectzero.rune." + r.key()));
                Rune r = Rune.valueOf(b.open(wanted).toUpperCase(java.util.Locale.ROOT));
                for (int i = 0; i < size(inv); i++) {
                    ItemStack s = inv.getItem(i);
                    int next = nextStep(p, s, r);
                    if (next < 0) continue;
                    b.row("i" + i, s, s.getHoverName(), next == 0 ? Component.translatable("craft.projectzero.rune.deepest")
                                    : Component.translatable("craft.projectzero.rune.step", Enchantment.getFullname(cut(p, r), next)),
                            price("carve", CivCraftRules.runePrice(Math.max(1, next)), p, next > 0));
                }
            }
            default -> { }
        }
        b.footer(Component.translatable("craft.projectzero." + job.id() + ".hint"));
        return b.build();
    }

    /** Pack, armour and off hand, but no crafting grid. */
    private static int size(Inventory inv) { return inv.getContainerSize(); }

    private static Board.Button price(String id, long cost, ServerPlayer p, boolean open) {
        return named(id, "land.projectzero.button.price", cost, p, open);
    }

    private static Board.Button named(String id, String key, long cost, ServerPlayer p, boolean open) {
        return new Board.Button(id, Component.translatable(key, cost), open && WalletService.canAfford(p, cost));
    }

    @Override
    public @Nullable Component press(ServerPlayer p, String tab, String row, String button, long amount) {
        if (job == TownJob.SKY_MONK) return bless(p, row);
        if (!row.matches("i\\d{1,2}")) return null;
        int i = Integer.parseInt(row.substring(1));
        if (i >= size(p.getInventory())) return null;
        ItemStack s = p.getInventory().getItem(i);
        if (s.isEmpty()) return null;
        return switch (job) {
            case OATHBINDER -> swear(p, s);
            case MANA_ENGINEER -> retune(p, s, button);
            case RUNE_CARVER -> {
                for (Rune r : Rune.values()) if (r.key().equals(tab)) yield carve(p, s, r);
                yield null;
            }
            default -> null;
        };
    }

    private static Component poor(long cost) { return Component.translatable("land.projectzero.poor", cost); }

    private static void done(ServerPlayer p, SoundEvent sound) {
        p.serverLevel().playSound(null, p.blockPosition(), sound, SoundSource.NEUTRAL, 0.8F, 1);
        p.inventoryMenu.broadcastChanges();
    }

    // ---------------------------------------------------------------- oaths

    private static boolean sworn(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d != null && d.contains(OATH);
    }

    private static Component swear(ServerPlayer p, ItemStack s) {
        if (sworn(s) || s.getMaxStackSize() != 1) return null;
        if (!WalletService.charge(p, CivCraftRules.OATH_PRICE)) return poor(CivCraftRules.OATH_PRICE);
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putBoolean(OATH, true));
        MutableComponent mark = Component.translatable("craft.projectzero.oath.lore").withStyle(st -> st.withColor(ChatFormatting.GOLD).withItalic(false));
        s.set(DataComponents.LORE, s.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).withLineAdded(mark));
        done(p, SoundEvents.ENCHANTMENT_TABLE_USE);
        return Component.translatable("craft.projectzero.oath.done", s.getHoverName());
    }

    /** The oath is spent: takes the mark and its line off again. */
    private static void release(ItemStack s) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.remove(OATH));
        if (s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).isEmpty()) s.remove(DataComponents.CUSTOM_DATA);
        ItemLore lore = s.get(DataComponents.LORE);
        if (lore == null) return;
        List<Component> rest = new ArrayList<>(lore.lines());
        rest.removeIf(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().equals("craft.projectzero.oath.lore"));
        if (rest.isEmpty()) s.remove(DataComponents.LORE);
        else s.set(DataComponents.LORE, new ItemLore(rest));
    }

    /** Sworn things don't fall with their owner. They wait in the player's own data, so leaving the game loses nothing. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        ListTag kept = p.getPersistentData().getList(KEPT, Tag.TAG_COMPOUND);
        event.getDrops().removeIf(e -> {
            ItemStack s = e.getItem();
            if (!sworn(s)) return false;
            release(s);
            kept.add(s.save(p.registryAccess()));
            return true;
        });
        if (!kept.isEmpty()) p.getPersistentData().put(KEPT, kept);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag was = event.getOriginal().getPersistentData();
        if (was.contains(MONK_DAY)) event.getEntity().getPersistentData().putLong(MONK_DAY, was.getLong(MONK_DAY));
        for (Tag t : was.getList(KEPT, Tag.TAG_COMPOUND)) {
            ItemStack s = ItemStack.parseOptional(event.getEntity().registryAccess(), (CompoundTag) t);
            if (!s.isEmpty() && !event.getEntity().getInventory().add(s)) event.getEntity().drop(s, false);
        }
        was.remove(KEPT);
    }

    // ---------------------------------------------------------------- the engineer

    private static Component retune(ServerPlayer p, ItemStack s, String what) {
        AccessoryData d = s.get(ModDataComponents.ACCESSORY_DATA.get());
        boolean line = what.equals("line");
        if (d == null || !line && !what.equals("stats") || line && d.rarity() == JobRarity.COMMON) return null;
        long cost = CivCraftRules.retunePrice(d);
        if (!WalletService.charge(p, cost)) return poor(cost);
        AccessoryData roll = EquipmentRules.rollData(p.getRandom(), d.rarity(), d.rank());
        // whoever pays for a line gets a line
        for (int i = 0; line && roll.special().isEmpty() && i < 100; i++) roll = EquipmentRules.rollData(p.getRandom(), d.rarity(), d.rank());
        s.set(ModDataComponents.ACCESSORY_DATA.get(), line ? new AccessoryData(d.rarity(), d.rank(), d.stats(), roll.special())
                : new AccessoryData(d.rarity(), d.rank(), roll.stats(), d.special()));
        done(p, SoundEvents.BEACON_POWER_SELECT);
        return Component.translatable("craft.projectzero.engineer.done", CurioDesk.describe(s));
    }

    // ---------------------------------------------------------------- the monk

    private static boolean blessedToday(ServerPlayer p) {
        return p.getPersistentData().contains(MONK_DAY) && p.getPersistentData().getLong(MONK_DAY) == p.server.overworld().getDayTime() / 24000L;
    }

    private static Component bless(ServerPlayer p, String which) {
        for (Blessing x : Blessing.values()) {
            if (!x.key().equals(which)) continue;
            if (blessedToday(p)) return Component.translatable("craft.projectzero.monk.again");
            if (!WalletService.charge(p, CivCraftRules.MONK_PRICE)) return poor(CivCraftRules.MONK_PRICE);
            p.getPersistentData().putLong(MONK_DAY, p.server.overworld().getDayTime() / 24000L);
            p.addEffect(new MobEffectInstance(x.a, CivCraftRules.MONK_TICKS, 0, true, false, true));
            p.addEffect(new MobEffectInstance(x.b, CivCraftRules.MONK_TICKS, 0, true, false, true));
            done(p, SoundEvents.BELL_RESONATE);
            return Component.translatable("craft.projectzero.monk.done");
        }
        return null;
    }

    // ---------------------------------------------------------------- runes

    private static Holder<Enchantment> cut(ServerPlayer p, Rune r) { return p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(r.cut); }

    /** The step a rune would be cut to; 0 when it is as deep as it goes, -1 when this thing can't carry it. */
    private static int nextStep(ServerPlayer p, ItemStack s, Rune r) {
        if (s.isEmpty() || s.is(Items.BOOK) || s.is(Items.ENCHANTED_BOOK)) return -1;
        Holder<Enchantment> cut = cut(p, r);
        if (!cut.value().canEnchant(s)) return -1;
        var on = EnchantmentHelper.getEnchantmentsForCrafting(s);
        int now = on.getLevel(cut);
        if (now == 0) for (Holder<Enchantment> other : on.keySet()) if (!Enchantment.areCompatible(other, cut)) return -1;
        return now >= cut.value().getMaxLevel() ? 0 : now + 1;
    }

    private static Component carve(ServerPlayer p, ItemStack s, Rune r) {
        int next = nextStep(p, s, r);
        if (next <= 0) return null;
        long cost = CivCraftRules.runePrice(next);
        if (!WalletService.charge(p, cost)) return poor(cost);
        s.enchant(cut(p, r), next);
        done(p, SoundEvents.GRINDSTONE_USE);
        return Component.translatable("craft.projectzero.rune.done", s.getHoverName(), Enchantment.getFullname(cut(p, r), next));
    }
}
