package com.projectzero.reach.folk;

import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.reach.Realm;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** Everyone this part of the mod puts somewhere: the four at an airport who each know a piece, the crew, and the two peoples. */
public enum ReachRole {
    RETIRED_PILOT(null, 1, NpcAnimId.IDLE_HANDS_BEHIND_BACK), MECHANIC(null, 1, NpcAnimId.IDLE_ARMS_CROSSED),
    CLEANER(null, 1, NpcAnimId.SECT_SWEEP_BROOM), TRAVELLER(null, 1, NpcAnimId.IDLE_ARMS_CROSSED),
    CAPTAIN(null, 1, NpcAnimId.TRAIN_DRIVE_SEATED), FIRST_OFFICER(null, 1, NpcAnimId.TRAIN_DRIVE_SEATED),
    ANGEL_ELDER(Realm.UPPER, 1, NpcAnimId.IDLE_HANDS_BEHIND_BACK), ANGEL_TRADER(Realm.UPPER, 1, NpcAnimId.WORK_SHOPKEEP_ARRANGE),
    ANGEL_KEEPER(Realm.UPPER, 1, NpcAnimId.IDLE_ARMS_CROSSED), ANGEL(Realm.UPPER, 3, NpcAnimId.IDLE_HANDS_BEHIND_BACK),
    DEVIL_ELDER(Realm.UNDER, 1, NpcAnimId.IDLE_HANDS_BEHIND_BACK), DEVIL_TRADER(Realm.UNDER, 1, NpcAnimId.WORK_SHOPKEEP_ARRANGE),
    DEVIL_KEEPER(Realm.UNDER, 1, NpcAnimId.IDLE_ARMS_CROSSED), DEVIL(Realm.UNDER, 3, NpcAnimId.IDLE_ARMS_CROSSED);

    public final @Nullable Realm realm;
    public final int looks;
    public final NpcAnimId habit;

    ReachRole(@Nullable Realm realm, int looks, NpcAnimId habit) {
        this.realm = realm;
        this.looks = looks;
        this.habit = habit;
    }

    public String key() { return name().toLowerCase(Locale.ROOT); }
    public boolean trader() { return this == ANGEL_TRADER || this == DEVIL_TRADER; }
    public boolean elder() { return this == ANGEL_ELDER || this == DEVIL_ELDER; }
    public boolean keeper() { return this == ANGEL_KEEPER || this == DEVIL_KEEPER; }
    public boolean crew() { return this == CAPTAIN || this == FIRST_OFFICER; }
    public boolean airport() { return ordinal() <= TRAVELLER.ordinal(); }

    /** The realm's people by post: elder, trader, keeper, then everybody else. */
    public static ReachRole at(Realm r, int post) {
        int base = r == Realm.UPPER ? ANGEL_ELDER.ordinal() : DEVIL_ELDER.ordinal();
        return values()[base + Math.min(3, post)];
    }
}
