package com.projectzero.reach;

import com.projectzero.equipment.AccessoryData;
import com.projectzero.equipment.AccessoryItem;
import com.projectzero.equipment.AccessorySlotType;
import com.projectzero.gates.GateRank;
import com.projectzero.jobs.JobRarity;
import com.projectzero.leveling.Stat;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** What the hidden realms give and what leads there (§16h). Icons and models: tools/textures/reach_items.py. */
public final class ReachItems {
    private ReachItems() {}

    private static final List<RegistryObject<Item>> ALL = new ArrayList<>();

    private static RegistryObject<Item> add(RegistryObject<Item> i) {
        ALL.add(i);
        return i;
    }

    private static RegistryObject<Item> told(String id, Rarity rarity) { return add(ModItems.ITEMS.register(id, () -> new Told(new Item.Properties().stacksTo(1).rarity(rarity)))); }

    // ---- the way in
    public static final RegistryObject<Item> COCKPIT_KEY = told("cockpit_key", Rarity.UNCOMMON);
    public static final RegistryObject<Item> PALE_FEATHER = told("pale_feather", Rarity.UNCOMMON);
    public static final RegistryObject<Item> WARM_ASH = told("warm_ash", Rarity.UNCOMMON);

    // ---- parts
    public static final RegistryObject<Item> VIGIL_FEATHER = add(ModMaterials.material("vigil_feather", "tooltip.projectzero.source.upper_reach"));
    public static final RegistryObject<Item> CINDER_LINK = add(ModMaterials.material("cinder_link", "tooltip.projectzero.source.under_reach"));
    public static final RegistryObject<Item> KEEPERS_HALO = add(ModMaterials.material("keepers_halo", "tooltip.projectzero.source.upper_keeper"));
    public static final RegistryObject<Item> KEEPERS_EMBER = add(ModMaterials.material("keepers_ember", "tooltip.projectzero.source.under_keeper"));

    // ---- helps
    /** Cools whoever drinks it; made for the Under Reach. */
    public static final RegistryObject<Item> ASHWATER_FLASK = add(ModItems.ITEMS.register("ashwater_flask", () -> new Flask(new Item.Properties().stacksTo(16))));
    public static final RegistryObject<Item> SKYWARD_FEATHER = add(ModItems.ITEMS.register("skyward_feather", () -> new Token(Realm.UPPER)));
    public static final RegistryObject<Item> DOWNWARD_EMBER = add(ModItems.ITEMS.register("downward_ember", () -> new Token(Realm.UNDER)));

    // ---- weapons
    /** The Veilkeeper's own chain, with one of his clock's hands at the end. */
    public static final RegistryObject<Item> SEVENTH_HOUR = weapon("seventh_hour", 6, -2.2F, Rarity.EPIC);
    public static final RegistryObject<Item> DAWNMEASURE = weapon("dawnmeasure", 5, -2.4F, Rarity.EPIC);
    public static final RegistryObject<Item> GRUDGEHOOK = weapon("grudgehook", 9, -3.1F, Rarity.EPIC);

    private static RegistryObject<Item> weapon(String id, int damage, float speed, Rarity rarity) {
        return add(ModItems.ITEMS.register(id, () -> new Blade(id, new Item.Properties().rarity(rarity).fireResistant()
                .attributes(SwordItem.createAttributes(Tiers.NETHERITE, damage, speed)))));
    }

    // ---- accessories
    public static final RegistryObject<Item> TWELFTH_HAND = worn("twelfth_hand", AccessorySlotType.RELIC, Map.of(Stat.INTELLIGENCE, 16, Stat.VITALITY, 12, Stat.SENSE, 12), AccessoryData.AffixType.MANA_REGEN, 0.12);
    public static final RegistryObject<Item> HALCYAR_CIRCLET = worn("halcyar_circlet", AccessorySlotType.EARRINGS, Map.of(Stat.VITALITY, 14, Stat.SENSE, 14), AccessoryData.AffixType.DAMAGE_VS_UNDEAD, 0.15);
    public static final RegistryObject<Item> CINDRAL_SHACKLE = worn("cindral_shackle", AccessorySlotType.GAUNTLETS, Map.of(Stat.STRENGTH, 16, Stat.AGILITY, 12), AccessoryData.AffixType.LIFESTEAL, 0.04);

    private static RegistryObject<Item> worn(String id, AccessorySlotType slot, Map<Stat, Integer> stats, AccessoryData.AffixType affix, double by) {
        return add(ModItems.ITEMS.register(id, () -> new AccessoryItem(slot, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()) {
            @Override
            public void verifyComponentsAfterLoad(ItemStack stack) {
                if (stack.get(ModDataComponents.ACCESSORY_DATA.get()) == null) {
                    stack.set(ModDataComponents.ACCESSORY_DATA.get(), new AccessoryData(JobRarity.LEGENDARY, GateRank.S, stats, Optional.of(new AccessoryData.SpecialLine(affix, by))));
                }
            }
        }));
    }

    public static List<Item> all() { return ALL.stream().map(RegistryObject::get).toList(); }

    public static void init() {}

    // ------------------------------------------------------------------ kinds

    /** Something whose only use is what it tells. */
    private static final class Told extends Item {
        Told(Properties p) { super(p); }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable(getDescriptionId() + ".told").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    private static final class Blade extends SwordItem {
        private final String id;

        Blade(String id, Properties p) {
            super(Tiers.NETHERITE, p);
            this.id = id;
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            super.appendHoverText(s, c, out, f);
            out.add(Component.translatable("tooltip.projectzero.reach." + id).withStyle(ChatFormatting.AQUA));
        }
    }

    private static final class Flask extends Item {
        Flask(Properties p) { super(p); }

        @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 24; }
        @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.DRINK; }

        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
            p.startUsingItem(h);
            return InteractionResultHolder.consume(p.getItemInHand(h));
        }

        @Override
        public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
            if (e instanceof ServerPlayer p) {
                ReachRules.cool(p);
                p.clearFire();
                p.awardStat(Stats.ITEM_USED.get(this));
            }
            s.consume(1, e);
            return s;
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("tooltip.projectzero.reach.ashwater").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Takes one person to a realm from anywhere, or from that realm home. */
    private static final class Token extends Item {
        private final Realm realm;

        Token(Realm realm) {
            super(new Properties().stacksTo(8).rarity(Rarity.RARE));
            this.realm = realm;
        }

        @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 60; }
        @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.BOW; }

        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
            boolean allowed = l.dimension().equals(realm.level) || !Realm.anywhere(l) && com.projectzero.worldgen.continent.Continent.isContinent(l);
            if (!allowed) {
                if (!l.isClientSide()) p.displayClientMessage(Component.translatable("message.projectzero.reach.token_no"), true);
                return InteractionResultHolder.fail(p.getItemInHand(h));
            }
            p.startUsingItem(h);
            l.playSound(null, p.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1F, realm == Realm.UPPER ? 1.6F : 0.6F);
            return InteractionResultHolder.consume(p.getItemInHand(h));
        }

        @Override
        public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
            if (!(e instanceof ServerPlayer p)) return s;
            s.consume(1, e);
            if (l.dimension().equals(realm.level)) ReachTravel.goHome(p, realm);
            else {
                net.minecraft.nbt.CompoundTag from = new net.minecraft.nbt.CompoundTag();
                from.putString("Level", l.dimension().location().toString());
                from.putLong("Pos", p.blockPosition().asLong());
                ReachTravel.crash(p, realm, from);
            }
            return s;
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("tooltip.projectzero.reach.token", realm.title()).withStyle(ChatFormatting.GRAY));
        }
    }
}
