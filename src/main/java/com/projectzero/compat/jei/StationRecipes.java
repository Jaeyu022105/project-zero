package com.projectzero.compat.jei;

import com.projectzero.ProjectZero;
import com.projectzero.awakening.AwakeningRules;
import com.projectzero.awakening.ShardVesselService;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.MagicRules;
import com.projectzero.magic.armor.MageArmor;
import com.projectzero.magic.armor.MageSet;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import com.projectzero.skills.SkillbookItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Everything the Runeloom, the Skill Workbench and the Shard Vessel can do, listed for JEI. Mirrors
 * {@code RuneloomBlock.work}, {@code SkillWorkbenchBlock.bind} and {@code ShardVesselService.addCharge}: change one,
 * change the other.
 */
final class StationRecipes {
    private StationRecipes() {}

    private static final List<MageSet> SCHOOLS = Arrays.stream(MageSet.values()).filter(MageSet::isSchool).toList();

    static List<StationRecipe> runeloom() {
        List<StationRecipe> out = new ArrayList<>();
        for (MageSet school : SCHOOLS) {
            for (Item item : MageArmor.allItems()) {
                out.add(new StationRecipe(id("runeloom/" + school.id() + "_" + path(item)),
                        List.of(List.of(MageArmor.create(item, MageSet.APPRENTICE)),
                                List.of(withElement(ModItems.SCHOOL_RUNE.get(), school.element)),
                                shards(MagicRules.CONVERT_SHARDS)),
                        List.of(MageArmor.create(item, school)), note("runeloom.convert")));
            }
        }
        for (Item item : MageArmor.allItems()) {
            List<ItemStack> plain = SCHOOLS.stream().map(s -> MageArmor.create(item, s)).toList();
            out.add(new StationRecipe(id("runeloom/ascend_" + path(item)),
                    List.of(plain, List.of(new ItemStack(ModItems.AWAKENING_SHARD.get())), shards(MagicRules.ASCEND_SHARDS)),
                    changed(plain, s -> s.set(ModDataComponents.MAGE_ASCENDANT.get(), true)), note("runeloom.ascend")));
        }
        for (Item item : MageArmor.coreItems()) {
            List<ItemStack> plain = Arrays.stream(MageSet.values()).map(s -> MageArmor.create(item, s)).toList();
            out.add(new StationRecipe(id("runeloom/battlemage_" + path(item)),
                    List.of(plain, List.of(new ItemStack(Items.IRON_INGOT, MagicRules.BATTLEMAGE_INGOTS))),
                    changed(plain, s -> s.set(ModDataComponents.MAGE_BATTLEMAGE.get(), true)), note("runeloom.battlemage")));
        }
        out.add(stitch("mana", new ItemStack(ModItems.MANA_STITCH.get())));
        out.add(stitch("swiftweave", new ItemStack(ModItems.SWIFTWEAVE_STITCH.get())));
        out.add(stitch("wardthread", new ItemStack(ModItems.WARDTHREAD_STITCH.get())));
        for (MagicElement element : MagicElement.values()) {
            out.add(stitch("school:" + element.id(), withElement(ModItems.SCHOOL_STITCH.get(), element)));
        }
        List<ItemStack> pieces = apprenticePieces();
        out.add(new StationRecipe(id("runeloom/unpick"),
                List.of(changed(pieces, s -> MageArmor.setStitches(s, List.of("mana"))),
                        List.of(new ItemStack(ModItems.UNPICKING_NEEDLE.get()))),
                List.of(new ItemStack(ModItems.MANA_STITCH.get())), note("runeloom.unpick")));
        ItemStack robe = MageArmor.create(ModItems.MAGE_ROBE.get(), MageSet.APPRENTICE);
        out.add(new StationRecipe(id("runeloom/weave"), List.of(List.of(robe), shards(MagicRules.WEAVE_SHARDS)),
                List.of(robe.copy()), note("runeloom.weave")));
        ItemStack hat = MageArmor.create(ModItems.MAGE_HAT.get(), MageSet.APPRENTICE);
        out.add(new StationRecipe(id("runeloom/hood"), List.of(List.of(hat)),
                changed(List.of(hat), s -> s.set(ModDataComponents.MAGE_HOOD.get(), true)), note("runeloom.hood")));
        return out;
    }

    static List<StationRecipe> skillWorkbench() {
        List<StationRecipe> out = new ArrayList<>();
        for (Map.Entry<String, String> e : new TreeMap<>(MagicRules.WORKBENCH_SPELLS).entrySet()) {
            out.add(new StationRecipe(id("skill_workbench/" + e.getKey()), List.of(shards(MagicRules.WORKBENCH_SHARDS)),
                    List.of(SkillbookItem.createFor(ResourceLocation.parse(e.getValue()))),
                    note("skill_workbench." + e.getKey().replace('/', '.'))));
        }
        return out;
    }

    static List<StationRecipe> shardVessel() {
        List<StationRecipe> out = new ArrayList<>();
        for (int tier = 1; tier <= AwakeningRules.MAX_SHARD_TIER; tier++) {
            int percent = (int) Math.round(tier * AwakeningRules.VESSEL_TIER_FRACTION * 100);
            out.add(new StationRecipe(id("shard_vessel/tier_" + tier),
                    List.of(List.of(ShardVesselService.createShardStack(1, tier - 1))),
                    List.of(ShardVesselService.createShardStack(1, tier)),
                    note("shard_vessel.charge", percent, (int) Math.round(AwakeningRules.VESSEL_DIVERT * 100))));
        }
        return out;
    }

    /** Outputs the creative tabs do not list, so JEI can show them and look them up. */
    static List<ItemStack> extraItems() {
        List<ItemStack> out = new ArrayList<>();
        for (StationRecipe r : skillWorkbench()) out.addAll(r.output());
        for (StationRecipe r : shardVessel()) out.addAll(r.output());
        return out;
    }

    private static StationRecipe stitch(String stitch, ItemStack reagent) {
        List<ItemStack> pieces = apprenticePieces();
        return new StationRecipe(id("runeloom/stitch_" + stitch.replace(':', '_')), List.of(pieces, List.of(reagent)),
                changed(pieces, s -> MageArmor.setStitches(s, List.of(stitch))),
                note("runeloom.stitch", MagicRules.STITCH_SOCKETS));
    }

    private static List<ItemStack> apprenticePieces() {
        return Arrays.stream(MageArmor.allItems()).map(i -> MageArmor.create(i, MageSet.APPRENTICE)).toList();
    }

    private static List<ItemStack> changed(List<ItemStack> from, Consumer<ItemStack> change) {
        return from.stream().map(ItemStack::copy).peek(change).toList();
    }

    private static List<ItemStack> shards(int count) {
        return List.of(new ItemStack(ModItems.MANA_CRYSTAL_SHARD.get(), count));
    }

    private static ItemStack withElement(Item item, MagicElement element) {
        ItemStack stack = new ItemStack(item);
        stack.set(ModDataComponents.RUNE_ELEMENT.get(), element.id());
        return stack;
    }

    private static Component note(String key, Object... args) {
        return Component.translatable("jei.projectzero.note." + key, args);
    }

    private static String path(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getPath();
    }

    private static ResourceLocation id(String path) {
        return ProjectZero.id(path);
    }
}
