package com.projectzero.worldgen.town;

import com.projectzero.npc.schedule.NpcActivity;
import com.projectzero.npc.schedule.NpcSchedule;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;

/**
 * Frontier Town civilian jobs (DESIGN-DOCUMENT.md §16a, §22i).
 * Each townsfolk holds one job with its own workplace, schedule template, prop item, and ambient lines.
 */
public enum TownJob {
    FARMER("farmer", "Farmer", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    WELL_KEEPER("well_keeper", "Well-Keeper", NpcSchedule.TOWNSFOLK, NpcActivity.SWEEP, 3),
    CARTER("carter", "Carter", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    SMITH_HELPER("smith_helper", "Smith's Helper", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    SHOPKEEP("shopkeep", "Shopkeep", NpcSchedule.TOWNSFOLK, NpcActivity.STAND_COUNTER, 3),
    TAVERNKEEP("tavernkeep", "Tavernkeep", NpcSchedule.TAVERNKEEP, NpcActivity.STAND_COUNTER, 3),
    BAKER("baker", "Baker", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    CARPENTER("carpenter", "Carpenter", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    TANNER("tanner", "Tanner", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    STABLEHAND("stablehand", "Stablehand", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    GUARD("guard", "Town Guard", NpcSchedule.TOWNSFOLK, NpcActivity.STAND_COUNTER, 3),
    PRIEST("priest", "Shrine Keeper", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    /** Train station staff (spawned only at TRAIN_HALT / TRAIN_STATION lots; TODO(claude-art): station uniforms). */
    TICKET_MASTER("ticket_master", "Ticket Master", NpcSchedule.STATION_STAFF, NpcActivity.STAND_COUNTER, 3),
    STATION_GUARD("station_guard", "Station Guard", NpcSchedule.STATION_STAFF, NpcActivity.STAND_COUNTER, 3),
    /** Trades that need a bigger town (Tier 2 and up); each works only where its building stands. */
    ALCHEMIST("alchemist", "Alchemist", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    HEALER("healer", "Healer", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    CLERK("clerk", "Town Clerk", NpcSchedule.TOWNSFOLK, NpcActivity.STAND_COUNTER, 3),
    SCHOLAR("scholar", "Scholar", NpcSchedule.TOWNSFOLK, NpcActivity.TEND_WORKPLACE, 3),
    FISHMONGER("fishmonger", "Fishmonger", NpcSchedule.TOWNSFOLK, NpcActivity.STAND_COUNTER, 3),
    /** People aboard the trains (transport/TrainCrew); they never live in a town. */
    CONDUCTOR("conductor", "Conductor", NpcSchedule.STATION_STAFF, NpcActivity.NONE, 4),
    TRAIN_DRIVER("train_driver", "Train Driver", NpcSchedule.STATION_STAFF, NpcActivity.NONE, 3),
    TRAVELLER("traveller", "Traveller", NpcSchedule.TOWNSFOLK, NpcActivity.NONE, 3),
    COMMUTER("commuter", "Commuter", NpcSchedule.TOWNSFOLK, NpcActivity.NONE, 3),
    /** Keepers of the stalls and halls of DESIGN §16d and §16e, placed by land/LandService. */
    REALTOR("realtor", "Realtor", NpcSchedule.STALL_KEEPER, NpcActivity.STAND_COUNTER, 3),
    BUILDER("builder", "Master Builder", NpcSchedule.STALL_KEEPER, NpcActivity.STAND_COUNTER, 3),
    AUCTIONEER("auctioneer", "Auctioneer", NpcSchedule.STALL_KEEPER, NpcActivity.STAND_COUNTER, 3),
    ARENA_MASTER("arena_master", "Arena Master", NpcSchedule.STALL_KEEPER, NpcActivity.STAND_COUNTER, 3),
    CURIO_DEALER("curio_dealer", "Curio Dealer", NpcSchedule.STALL_KEEPER, NpcActivity.STAND_COUNTER, 3),
    /** One craft for each continent; no other civilization knows it (worldgen/town/CivCrafts). */
    OATHBINDER("oathbinder", "Oathbinder", NpcSchedule.STALL_KEEPER, NpcActivity.STAND_COUNTER, 3),
    MANA_ENGINEER("mana_engineer", "Mana Engineer", NpcSchedule.STALL_KEEPER, NpcActivity.STAND_COUNTER, 3),
    SKY_MONK("sky_monk", "Sky Monk", NpcSchedule.STALL_KEEPER, NpcActivity.STAND_COUNTER, 3),
    RUNE_CARVER("rune_carver", "Rune-Carver", NpcSchedule.STALL_KEEPER, NpcActivity.STAND_COUNTER, 3),
    /** The builder's crew, on a building site only (land/build/SiteWorkerEntity). */
    SITE_WORKER("site_worker", "Site Worker", NpcSchedule.STALL_KEEPER, NpcActivity.NONE, 3);

    public static final TownJob[] GENERAL_JOBS = {
            FARMER, WELL_KEEPER, CARTER, SMITH_HELPER, SHOPKEEP
    };

    public static final TownJob[] ALL_CIVILIAN_JOBS = {
            FARMER, WELL_KEEPER, CARTER, SMITH_HELPER, SHOPKEEP,
            BAKER, CARPENTER, TANNER, STABLEHAND, GUARD, PRIEST,
            ALCHEMIST, HEALER, CLERK, SCHOLAR, FISHMONGER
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
            case BAKER -> new ItemStack(Items.BREAD);
            case CARPENTER -> new ItemStack(Items.IRON_AXE);
            case TANNER -> new ItemStack(Items.LEATHER);
            case STABLEHAND -> new ItemStack(Items.WHEAT);
            case GUARD -> new ItemStack(Items.IRON_SWORD);
            case PRIEST -> new ItemStack(Items.LANTERN);
            case TICKET_MASTER -> new ItemStack(Items.PAPER);
            case STATION_GUARD -> new ItemStack(Items.IRON_SWORD);
            case ALCHEMIST -> new ItemStack(Items.GLASS_BOTTLE);
            case HEALER -> new ItemStack(Items.PAPER);
            case CLERK -> new ItemStack(Items.WRITABLE_BOOK);
            case SCHOLAR -> new ItemStack(Items.BOOK);
            case FISHMONGER -> new ItemStack(Items.COD);
            case CONDUCTOR -> new ItemStack(Items.PAPER);
            case REALTOR -> new ItemStack(Items.MAP);
            case BUILDER -> new ItemStack(Items.PAPER);
            case AUCTIONEER -> new ItemStack(Items.WRITABLE_BOOK);
            case ARENA_MASTER -> new ItemStack(Items.GOAT_HORN);
            case CURIO_DEALER -> new ItemStack(Items.AMETHYST_SHARD);
            case OATHBINDER -> new ItemStack(Items.GOLDEN_SWORD);
            case MANA_ENGINEER -> new ItemStack(Items.SPYGLASS);
            case SKY_MONK -> new ItemStack(Items.BELL);
            case RUNE_CARVER -> new ItemStack(Items.IRON_PICKAXE);
            case SITE_WORKER -> new ItemStack(Items.IRON_AXE);
            case TRAIN_DRIVER, TRAVELLER, COMMUTER -> ItemStack.EMPTY;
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
