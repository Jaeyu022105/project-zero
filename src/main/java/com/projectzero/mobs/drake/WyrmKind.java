package com.projectzero.mobs.drake;

import com.projectzero.gates.GateRank;
import com.projectzero.registry.ModEntities;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * Catalogue of the wild wyvern, drake, and sky-serpent kinds (DESIGN-DOCUMENT.md §26d, §26h).
 * Excludes the existing Ember Wyvern ({@code young_wyvern}), which stays untouched.
 */
public enum WyrmKind {
    GLOOMHOLLOW_WYVERN(
            "gloomhollow_wyvern", "Gloomhollow Wyvern", BodyPlan.WYVERN, GateRank.B,
            WyrmRules.GLOOMHOLLOW_WIDTH, WyrmRules.GLOOMHOLLOW_HEIGHT,
            WyrmRules.GLOOMHOLLOW_HP, WyrmRules.GLOOMHOLLOW_ATTACK, WyrmRules.GLOOMHOLLOW_ARMOR, WyrmRules.GLOOMHOLLOW_SPEED,
            true, false, false, WyrmRules.NEW_WYVERN_WING_REACH,
            () -> ModEntities.GLOOMHOLLOW_WYVERN.get()),
    REEDMIRE_WYVERN(
            "reedmire_wyvern", "Reedmire Wyvern", BodyPlan.WYVERN, GateRank.B,
            WyrmRules.REEDMIRE_WIDTH, WyrmRules.REEDMIRE_HEIGHT,
            WyrmRules.REEDMIRE_HP, WyrmRules.REEDMIRE_ATTACK, WyrmRules.REEDMIRE_ARMOR, WyrmRules.REEDMIRE_SPEED,
            false, false, true, WyrmRules.NEW_WYVERN_WING_REACH,
            () -> ModEntities.REEDMIRE_WYVERN.get()),
    RIMECREST_WYVERN(
            "rimecrest_wyvern", "Rimecrest Wyvern", BodyPlan.WYVERN, GateRank.A,
            WyrmRules.RIMECREST_WIDTH, WyrmRules.RIMECREST_HEIGHT,
            WyrmRules.RIMECREST_HP, WyrmRules.RIMECREST_ATTACK, WyrmRules.RIMECREST_ARMOR, WyrmRules.RIMECREST_SPEED,
            false, true, false, WyrmRules.NEW_WYVERN_WING_REACH,
            () -> ModEntities.RIMECREST_WYVERN.get()),
    CRAGBACK_DRAKE(
            "cragback_drake", "Cragback Drake", BodyPlan.DRAKE, GateRank.A,
            WyrmRules.CRAGBACK_WIDTH, WyrmRules.CRAGBACK_HEIGHT,
            WyrmRules.CRAGBACK_HP, WyrmRules.CRAGBACK_ATTACK, WyrmRules.CRAGBACK_ARMOR, WyrmRules.CRAGBACK_SPEED,
            true, true, false, 0.0F,
            () -> ModEntities.CRAGBACK_DRAKE.get()),
    CINDERHORN_DRAKE(
            "cinderhorn_drake", "Cinderhorn Drake", BodyPlan.DRAKE, GateRank.A,
            WyrmRules.CINDERHORN_WIDTH, WyrmRules.CINDERHORN_HEIGHT,
            WyrmRules.CINDERHORN_HP, WyrmRules.CINDERHORN_ATTACK, WyrmRules.CINDERHORN_ARMOR, WyrmRules.CINDERHORN_SPEED,
            false, true, false, 0.0F,
            () -> ModEntities.CINDERHORN_DRAKE.get()),
    STORMTHREAD_SERPENT(
            "stormthread_serpent", "Stormthread Serpent", BodyPlan.SERPENT, GateRank.A,
            WyrmRules.SERPENT_HEAD_SIZE, WyrmRules.SERPENT_HEAD_SIZE,
            WyrmRules.SERPENT_HP, WyrmRules.SERPENT_ATTACK, WyrmRules.SERPENT_ARMOR, WyrmRules.SERPENT_SPEED,
            false, true, false, 0.0F,
            () -> ModEntities.STORMTHREAD_SERPENT.get()),
    // §32d: four-winged frost drake of Crystal Tundra, Ice Cathedral & Rimewatch heights.
    HAILWING(
            "hailwing_drake", "Hailwing Drake", BodyPlan.DRAKE, GateRank.A,
            WyrmRules.HAILWING_WIDTH, WyrmRules.HAILWING_HEIGHT,
            WyrmRules.HAILWING_HP, WyrmRules.HAILWING_ATTACK, WyrmRules.HAILWING_ARMOR, WyrmRules.HAILWING_SPEED,
            false, true, false, 0.0F,
            () -> ModEntities.HAILWING_DRAKE.get()),
    // §26h (2026-12-30): one drake for each land that had none, and the ember drake of the Under Reach.
    SUNCOWL_DRAKE(
            "suncowl_drake", "Suncowl Drake", BodyPlan.DRAKE, GateRank.A,
            WyrmRules.SUNCOWL_WIDTH, WyrmRules.SUNCOWL_HEIGHT,
            WyrmRules.SUNCOWL_HP, WyrmRules.SUNCOWL_ATTACK, WyrmRules.SUNCOWL_ARMOR, WyrmRules.SUNCOWL_SPEED,
            false, true, false, 0.0F,
            () -> ModEntities.SUNCOWL_DRAKE.get()),
    BELLMANE_DRAKE(
            "bellmane_drake", "Bellmane Drake", BodyPlan.DRAKE, GateRank.A,
            WyrmRules.BELLMANE_WIDTH, WyrmRules.BELLMANE_HEIGHT,
            WyrmRules.BELLMANE_HP, WyrmRules.BELLMANE_ATTACK, WyrmRules.BELLMANE_ARMOR, WyrmRules.BELLMANE_SPEED,
            false, true, false, 0.0F,
            () -> ModEntities.BELLMANE_DRAKE.get()),
    SKERRYFIN_DRAKE(
            "skerryfin_drake", "Skerryfin Drake", BodyPlan.DRAKE, GateRank.A,
            WyrmRules.SKERRYFIN_WIDTH, WyrmRules.SKERRYFIN_HEIGHT,
            WyrmRules.SKERRYFIN_HP, WyrmRules.SKERRYFIN_ATTACK, WyrmRules.SKERRYFIN_ARMOR, WyrmRules.SKERRYFIN_SPEED,
            false, true, true, 0.0F,
            () -> ModEntities.SKERRYFIN_DRAKE.get()),
    KILNHEART_DRAKE(
            "kilnheart_drake", "Kilnheart Drake", BodyPlan.DRAKE, GateRank.A,
            WyrmRules.KILNHEART_WIDTH, WyrmRules.KILNHEART_HEIGHT,
            WyrmRules.KILNHEART_HP, WyrmRules.KILNHEART_ATTACK, WyrmRules.KILNHEART_ARMOR, WyrmRules.KILNHEART_SPEED,
            false, true, false, 0.0F,
            () -> ModEntities.KILNHEART_DRAKE.get());

    /** Structural anatomy read by placeholder renderers and Claude's upcoming 3D models. */
    public enum BodyPlan {
        /** Two hind legs + two folded wing-arms reaching forward by {@code wingReach}. */
        WYVERN,
        /** Four legs + two separate wings folded on the back. */
        DRAKE,
        /** Segmented sky serpent (head + 32 tapering body links), legless, always airborne. */
        SERPENT
    }

    /** Synced movement state ordinal read by client animation models. */
    public enum MoveState {
        GROUND("ground"),
        CLIMBING("climbing"),
        PERCHED("perched"),
        FLYING("flying"),
        GLIDING("gliding"),
        SWIMMING("swimming");

        private final String id;

        MoveState(String id) {
            this.id = id;
        }

        public String id() { return id; }

        public static MoveState byOrdinal(int ord) {
            MoveState[] vals = values();
            return ord >= 0 && ord < vals.length ? vals[ord] : GROUND;
        }
    }

    private final String id;
    private final String displayName;
    private final BodyPlan bodyPlan;
    private final GateRank rank;
    private final float width;
    private final float height;
    private final double maxHealth;
    private final double attackDamage;
    private final double armor;
    private final double moveSpeed;
    private final boolean canClimb;
    private final boolean canFly;
    private final boolean canSwim;
    private final float defaultWingReach;
    private final Supplier<? extends EntityType<? extends AbstractWyrmEntity>> entityType;

    WyrmKind(String id, String displayName, BodyPlan bodyPlan, GateRank rank,
             float width, float height, double maxHealth, double attackDamage, double armor, double moveSpeed,
             boolean canClimb, boolean canFly, boolean canSwim, float defaultWingReach,
             Supplier<? extends EntityType<? extends AbstractWyrmEntity>> entityType) {
        this.id = id;
        this.displayName = displayName;
        this.bodyPlan = bodyPlan;
        this.rank = rank;
        this.width = width;
        this.height = height;
        this.maxHealth = maxHealth;
        this.attackDamage = attackDamage;
        this.armor = armor;
        this.moveSpeed = moveSpeed;
        this.canClimb = canClimb;
        this.canFly = canFly;
        this.canSwim = canSwim;
        this.defaultWingReach = defaultWingReach;
        this.entityType = entityType;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public BodyPlan bodyPlan() { return bodyPlan; }
    public GateRank rank() { return rank; }
    public float width() { return width; }
    public float height() { return height; }
    public double maxHealth() { return maxHealth; }
    public double attackDamage() { return attackDamage; }
    public double armor() { return armor; }
    public double moveSpeed() { return moveSpeed; }
    public boolean canClimb() { return canClimb; }
    public boolean canFly() { return canFly; }
    public boolean canSwim() { return canSwim; }
    public float defaultWingReach() { return defaultWingReach; }
    public EntityType<? extends AbstractWyrmEntity> entityType() { return entityType.get(); }

    public static @Nullable WyrmKind byId(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (WyrmKind k : values()) {
            if (k.id.equals(norm) || k.name().equalsIgnoreCase(norm)) return k;
        }
        return null;
    }
}
