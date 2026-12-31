package com.projectzero.mobs.drake;

import com.projectzero.gates.GateRank;
import com.projectzero.mobs.elder.AncientDragonRules;
import com.projectzero.registry.ModEntities;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * Catalogue of the six new wyvern, drake, and sky-serpent kinds (DESIGN-DOCUMENT.md §26d).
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
    // The four ancient dragons (§22k): world bosses, never tamed; raised by the Umbral Monarch they are flown like drakes.
    ASHKARRON(
            "ashkarron", "Ashkarron", BodyPlan.DRAKE, GateRank.S,
            AncientDragonRules.WIDTH, AncientDragonRules.HEIGHT,
            AncientDragonRules.BASE_HEALTH, AncientDragonRules.BASE_ATTACK_DAMAGE, AncientDragonRules.ARMOR, AncientDragonRules.MOVEMENT_SPEED,
            false, true, false, 0.0F,
            () -> ModEntities.ASHKARRON.get()),
    MERROWGAST(
            "merrowgast", "Merrowgast", BodyPlan.DRAKE, GateRank.S,
            AncientDragonRules.WIDTH, AncientDragonRules.HEIGHT,
            AncientDragonRules.BASE_HEALTH, AncientDragonRules.BASE_ATTACK_DAMAGE, AncientDragonRules.ARMOR, AncientDragonRules.MOVEMENT_SPEED,
            false, true, false, 0.0F,
            () -> ModEntities.MERROWGAST.get()),
    CAELTHRAX(
            "caelthrax", "Caelthrax", BodyPlan.DRAKE, GateRank.S,
            AncientDragonRules.WIDTH, AncientDragonRules.HEIGHT,
            AncientDragonRules.BASE_HEALTH, AncientDragonRules.BASE_ATTACK_DAMAGE, AncientDragonRules.ARMOR, AncientDragonRules.MOVEMENT_SPEED,
            false, true, false, 0.0F,
            () -> ModEntities.CAELTHRAX.get()),
    ISVARTH(
            "isvarth", "Isvarth", BodyPlan.DRAKE, GateRank.S,
            AncientDragonRules.WIDTH, AncientDragonRules.HEIGHT,
            AncientDragonRules.BASE_HEALTH, AncientDragonRules.BASE_ATTACK_DAMAGE, AncientDragonRules.ARMOR, AncientDragonRules.MOVEMENT_SPEED,
            false, true, false, 0.0F,
            () -> ModEntities.ISVARTH.get());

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

    /** One of the four world bosses of §22k: no eggs, no nests, no taming. */
    public boolean isAncient() { return this == ASHKARRON || this == MERROWGAST || this == CAELTHRAX || this == ISVARTH; }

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
