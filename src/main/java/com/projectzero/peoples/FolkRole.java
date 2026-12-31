package com.projectzero.peoples;

import com.projectzero.npc.schedule.NpcActivity;
import com.projectzero.npc.schedule.NpcSchedule;
import com.projectzero.worldgen.town.TownJob;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * What an elf or a dwarf does for a living (DESIGN-DOCUMENT.md §52). {@code like} is the town job whose work they move
 * like; everything they sell, say or do for a hunter is their own.
 */
public enum FolkRole {
    SPIRIT_ELDER(People.ELVES, TownJob.PRIEST, null, Service.NONE, Items.AIR),
    BLADESINGER(People.ELVES, TownJob.GUARD, null, Service.NONE, Items.DIAMOND_SWORD),
    WARDEN(People.ELVES, TownJob.GUARD, null, Service.NONE, Items.BOW),
    LOREKEEPER(People.ELVES, TownJob.SCHOLAR, "elf_lore", Service.NONE, Items.BOOK),
    ENCHANTER(People.ELVES, TownJob.ALCHEMIST, null, Service.ENCHANT, Items.AMETHYST_SHARD),
    BOWYER(People.ELVES, TownJob.CARPENTER, "elf_bowyer", Service.NONE, Items.BOW),
    HERBALIST(People.ELVES, TownJob.ALCHEMIST, "elf_herbs", Service.NONE, Items.GLASS_BOTTLE),
    WEAVER(People.ELVES, TownJob.TANNER, "elf_weaver", Service.NONE, Items.STRING),
    GROVEKEEPER(People.ELVES, TownJob.FARMER, null, Service.ERRAND, Items.BONE_MEAL),
    SINGER(People.ELVES, TownJob.PRIEST, null, Service.SONG, Items.AIR),
    TEAKEEPER(People.ELVES, TownJob.TAVERNKEEP, "elf_tea", Service.NONE, Items.HONEY_BOTTLE),
    VILLAGER(People.ELVES, TownJob.WELL_KEEPER, null, Service.NONE, Items.AIR),

    FORGE_THANE(People.DWARVES, TownJob.SMITH_HELPER, null, Service.NONE, Items.AIR),
    RUNESMITH(People.DWARVES, TownJob.SMITH_HELPER, null, Service.RUNE, Items.IRON_PICKAXE),
    WEAPONSMITH(People.DWARVES, TownJob.SMITH_HELPER, "dwarf_smithy", Service.MEND, Items.IRON_PICKAXE),
    BREWMASTER(People.DWARVES, TownJob.TAVERNKEEP, "dwarf_brewhall", Service.NONE, Items.HONEY_BOTTLE),
    MINER(People.DWARVES, TownJob.CARTER, null, Service.ERRAND, Items.IRON_PICKAXE),
    STONEMASON(People.DWARVES, TownJob.CARPENTER, "dwarf_mason", Service.NONE, Items.BRICK),
    GEMCUTTER(People.DWARVES, TownJob.SHOPKEEP, "dwarf_gems", Service.NONE, Items.AMETHYST_SHARD),
    HEARTHKEEPER(People.DWARVES, TownJob.BAKER, "dwarf_hearth", Service.NONE, Items.BREAD),
    SHIELDGUARD(People.DWARVES, TownJob.GUARD, null, Service.NONE, Items.IRON_AXE),
    CHRONICLER(People.DWARVES, TownJob.SCHOLAR, "dwarf_lore", Service.NONE, Items.BOOK),
    DELVER(People.DWARVES, TownJob.CARTER, null, Service.NONE, Items.IRON_SHOVEL);

    /** What somebody does for a hunter besides selling. */
    public enum Service { NONE, ENCHANT, RUNE, MEND, SONG, ERRAND }

    private final People people;
    private final TownJob like;
    private final @Nullable String shop;
    private final Service service;
    private final Item prop;

    FolkRole(People people, TownJob like, @Nullable String shop, Service service, Item prop) {
        this.people = people;
        this.like = like;
        this.shop = shop;
        this.service = service;
        this.prop = prop;
    }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    public People people() { return people; }
    public TownJob like() { return like; }
    public @Nullable String shop() { return shop; }
    public Service service() { return service; }
    public ItemStack prop() { return new ItemStack(prop); }
    public Component title() { return Component.translatable("folk.projectzero.role." + id()); }

    /** The one who holds this people's last trial. */
    public boolean master() { return this == BLADESINGER || this == FORGE_THANE; }

    /** The one who opens this people's Grandmaster path and hears its first trials. */
    public boolean teacher() { return this == SPIRIT_ELDER || this == FORGE_THANE; }

    public boolean watch() { return this == WARDEN || this == SHIELDGUARD; }

    public NpcSchedule schedule() { return watch() ? NpcSchedule.NIGHT_WATCH : like.schedule(); }

    public NpcActivity work() { return watch() || this == BLADESINGER ? NpcActivity.DRILL_YARD : like.workActivity(); }

    public static FolkRole byId(String id) {
        for (FolkRole r : values()) if (r.id().equals(id)) return r;
        return VILLAGER;
    }
}
