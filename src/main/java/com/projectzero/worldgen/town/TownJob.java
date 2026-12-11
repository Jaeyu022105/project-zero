package com.projectzero.worldgen.town;

import com.projectzero.npc.schedule.NpcActivity;
import com.projectzero.npc.schedule.NpcSchedule;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;

/**
 * Frontier Town civilian jobs (DESIGN-DOCUMENT.md §22i).
 * Each townsfolk holds one job with its own workplace, schedule template, prop item, and ambient lines.
 */
public enum TownJob {
    FARMER("farmer", "Farmer", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    WELL_KEEPER("well_keeper", "Well-Keeper", NpcSchedule.TOWNSFOLK, NpcActivity.SWEEP, 3),
    CARTER("carter", "Carter", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    SMITH_HELPER("smith_helper", "Smith's Helper", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    SHOPKEEP("shopkeep", "Shopkeep", NpcSchedule.TOWNSFOLK, NpcActivity.STAND_COUNTER, 3),
    TAVERNKEEP("tavernkeep", "Tavernkeep", NpcSchedule.TAVERNKEEP, NpcActivity.STAND_COUNTER, 3);

    public static final TownJob[] GENERAL_JOBS = {
            FARMER, WELL_KEEPER, CARTER, SMITH_HELPER, SHOPKEEP
    };

    private final String id;
    private final String displayName;
    private final NpcSchedule schedule;
    private final NpcActivity workActivity;
    private final int ambientLineCount;

    TownJob(String id, String displayName, NpcSchedule schedule, NpcActivity workActivity, int ambientLineCount) {
        this.id = id;
        this.displayName = displayName;
        this.schedule = schedule;
        this.workActivity = workActivity;
        this.ambientLineCount = ambientLineCount;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public NpcSchedule schedule() { return schedule; }
    public NpcActivity workActivity() { return workActivity; }
    public int ambientLineCount() { return ambientLineCount; }

    public String ambientLineKey(int index) {
        int i = Math.floorMod(index, ambientLineCount);
        return "dialogue.projectzero.townsfolk.job." + id + "." + i;
    }

    /** Small visual work prop held during WORK block (empty during SLEEP/LEISURE). */
    public ItemStack workProp() {
        return switch (this) {
            case FARMER -> new ItemStack(Items.IRON_HOE);
            case WELL_KEEPER -> new ItemStack(Items.WATER_BUCKET);
            case CARTER -> new ItemStack(Items.LEAD);
            case SMITH_HELPER -> new ItemStack(Items.IRON_PICKAXE);
            case SHOPKEEP -> new ItemStack(Items.BOOK);
            case TAVERNKEEP -> new ItemStack(Items.HONEY_BOTTLE);
        };
    }

    public static TownJob byId(String id) {
        if (id == null) return FARMER;
        String norm = id.trim().toLowerCase(Locale.ROOT);
        for (TownJob j : values()) {
            if (j.id.equals(norm)) return j;
        }
        return FARMER;
    }
}
