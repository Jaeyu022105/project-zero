package com.projectzero.npc.anim;

import java.util.Locale;

/**
 * Server-authoritative animation state synced on every Project Zero NPC via a single integer
 * {@code SynchedEntityData} slot (plus a start tick). Poses &amp; 6-tick blending live client-side in
 * {@code client.anim.npc.NpcPoses} and {@code NpcHumanoidModel}.
 */
public enum NpcAnimId {
    NONE("none", false),

    // ---- Idle posture variants (picked every 10-20s) ----
    IDLE_ARMS_CROSSED("idle_arms_crossed", true),
    IDLE_HANDS_BEHIND_BACK("idle_hands_behind_back", true),
    IDLE_LEAN_WALL("idle_lean_wall", true),
    IDLE_STRETCH("idle_stretch", false),

    // ---- Walk & run overrides (also forceable via /pz npc anim) ----
    WALK_BRISK("walk_brisk", true),
    WALK_SLOW("walk_slow", true),
    WALK_LIMP_CANE("walk_limp_cane", true),
    WALK_CURED_CANE("walk_cured_cane", true),
    RUN_FLEE("run_flee", true),

    // ---- Dialogue talking gestures (driven by DialogueMood per line) ----
    TALK_OPEN_HAND("talk_open_hand", false),
    TALK_POINT("talk_point", false),
    TALK_SHRUG("talk_shrug", false),
    TALK_NOD("talk_nod", false),
    TALK_HEAD_SHAKE("talk_head_shake", false),
    TALK_HAPPY("talk_happy", false),
    TALK_WORRIED("talk_worried", false),
    TALK_ANGRY("talk_angry", false),

    // ---- Work loops per town & Association job ----
    WORK_FARMER_HOE("work_farmer_hoe", true),
    WORK_FARMER_KNEEL("work_farmer_kneel", true),
    WORK_WELL_HAUL("work_well_haul", true),
    WORK_CARTER_CRATE("work_carter_crate", true),
    WORK_SMITH_HAMMER("work_smith_hammer", true),
    WORK_SHOPKEEP_ARRANGE("work_shopkeep_arrange", true),
    WORK_RECEPTION_WRITE("work_reception_write", true),
    WORK_RECEPTION_STAMP("work_reception_stamp", false),
    WORK_APPRAISER_WEIGH("work_appraiser_weigh", true),
    WORK_TAVERN_WIPE("work_tavern_wipe", true),
    WORK_TAVERN_POUR("work_tavern_pour", false),

    // ---- Social & tavern leisure ----
    SIT_BENCH("sit_bench", true),
    EAT_DRINK("eat_drink", true),
    TOAST("toast", false),
    LAUGH("laugh", false),

    // ---- Sleep & wake ----
    SLEEP_BED("sleep_bed", true),
    WAKE_STRETCH("wake_stretch", false),

    // ---- Greetings ----
    GREET_WAVE("greet_wave", false),
    GREET_NOD("greet_nod", false),

    // ---- World & danger reactions ----
    REACT_FLINCH("react_flinch", false),
    REACT_COWER("react_cower", true),
    REACT_THUNDER("react_thunder", false),
    REACT_GATE_LIGHT("react_gate_light", true),

    // ---- Hanging Mist Sect (migrated from SectMemberPoses + kata & chores) ----
    SECT_MEDITATE("sect_meditate", true),
    SECT_DAWN_TRAINING("sect_dawn_training", true),
    SECT_STAFF_KATA("sect_staff_kata", true),
    SECT_SWEEP_BROOM("sect_sweep_broom", true),
    SECT_SPAR_IDLE("sect_spar_idle", true),
    SECT_SPAR_JAB("sect_spar_jab", false),
    SECT_SPAR_SWEEP("sect_spar_sweep", false),
    SECT_SPAR_TWIN_1("sect_spar_twin_1", false),
    SECT_SPAR_TWIN_2("sect_spar_twin_2", false),
    SECT_SPAR_STAGGER("sect_spar_stagger", false),

    // ---- Story hunters & Ashen Hand rogues combat ----
    COMBAT_READY("combat_ready", true),
    COMBAT_ATTACK_SWORD("combat_attack_sword", false),
    COMBAT_ATTACK_HEAVY("combat_attack_heavy", false),
    COMBAT_ATTACK_FIST("combat_attack_fist", false),
    COMBAT_ATTACK_BOW("combat_attack_bow", false),
    COMBAT_BLOCK("combat_block", true),
    COMBAT_DODGE("combat_dodge", false),

    // ---- Life Moments phases (pose keyframes come from data/projectzero/npc_moments/*.json) ----
    MOMENT_SETTLE_IN("moment_settle_in", false),
    MOMENT_ACTIVE("moment_active", true),
    MOMENT_GET_UP("moment_get_up", false),

    // ---- More work loops (§26c art polish). Appended so older ordinals stay put. ----
    WORK_SMITH_QUENCH("work_smith_quench", true),
    WORK_BAKER_KNEAD("work_baker_knead", true),
    WORK_CARPENTER_SAW("work_carpenter_saw", true),
    WORK_TANNER_SCRAPE("work_tanner_scrape", true),
    WORK_STABLE_BRUSH("work_stable_brush", true),
    WORK_PRIEST_PRAY("work_priest_pray", true),

    // ---- Aboard the trains (§16f). The seated ones hang from the hip like a riding player: no body drop. ----
    TRAIN_SIT("train_sit", true),
    TRAIN_READ("train_read", true),
    TRAIN_DOZE("train_doze", true),
    TRAIN_CHAT("train_chat", true),
    TRAIN_EAT("train_eat", true),
    TRAIN_DRIVE_SEATED("train_drive_seated", true),
    TRAIN_DRIVE("train_drive", true),
    TRAIN_STOKE("train_stoke", true),
    TRAIN_PUNCH("train_punch", true),

    // ---- Everyday gestures (§49): keyed in client.manners.HumanClips, shared with the players. ----
    // Start them with manners.Gestures.play. Arms a gesture doesn't use keep swinging, so they work on the walk too.
    GESTURE_WHISTLE("gesture_whistle", false),
    GESTURE_HALT("gesture_halt", false),
    GESTURE_POINT("gesture_point", false),
    GESTURE_BECKON("gesture_beckon", false),
    GESTURE_ASK_PAPERS("gesture_ask_papers", false),
    GESTURE_READ_PAPERS("gesture_read_papers", false),
    GESTURE_SALUTE("gesture_salute", false),
    GESTURE_BOW("gesture_bow", false),
    GESTURE_CLAP("gesture_clap", false),
    GESTURE_THINK("gesture_think", false),
    GESTURE_FACEPALM("gesture_facepalm", false),
    GESTURE_CHEER("gesture_cheer", false),
    GESTURE_SHRUG("gesture_shrug", false),
    GESTURE_NOD("gesture_nod", false),
    GESTURE_SHAKE_HEAD("gesture_shake_head", false),
    GESTURE_WAVE("gesture_wave", false),
    GESTURE_LAUGH("gesture_laugh", false),
    GESTURE_HANDS_ON_HIPS("gesture_hands_on_hips", false),
    // hands while talking
    TALK_CHOP("talk_chop", false),
    TALK_HEART("talk_heart", false),
    TALK_WEIGH("talk_weigh", false),
    TALK_COUNT("talk_count", false),
    TALK_WAVE_OFF("talk_wave_off", false),
    // the one who is listening
    LISTEN_NOD("listen_nod", false),
    LISTEN_TILT("listen_tilt", false),
    LISTEN_THINK("listen_think", false);

    private final String id;
    private final boolean looping;

    NpcAnimId(String id, boolean looping) {
        this.id = id;
        this.looping = looping;
    }

    public String id() { return id; }
    public boolean looping() { return looping; }

    public boolean isMomentPhase() {
        return this == MOMENT_SETTLE_IN || this == MOMENT_ACTIVE || this == MOMENT_GET_UP;
    }

    /** Drawn from {@code client.manners.HumanClips} instead of {@code NpcPoses}. */
    public boolean isClip() { return ordinal() >= GESTURE_WHISTLE.ordinal() && ordinal() <= LISTEN_THINK.ordinal(); }

    /** The mouth is moving. */
    public boolean talking() {
        return ordinal() >= TALK_OPEN_HAND.ordinal() && ordinal() <= TALK_ANGRY.ordinal()
                || ordinal() >= TALK_CHOP.ordinal() && ordinal() <= TALK_WAVE_OFF.ordinal();
    }

    /** Sitting in a train seat. */
    public boolean trainSeat() {
        return ordinal() >= TRAIN_SIT.ordinal() && ordinal() <= TRAIN_DRIVE_SEATED.ordinal();
    }

    public static NpcAnimId byOrdinal(int ord) {
        NpcAnimId[] all = values();
        return ord >= 0 && ord < all.length ? all[ord] : NONE;
    }

    public static NpcAnimId byId(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (NpcAnimId a : values()) {
            if (a.id.equals(norm)) return a;
        }
        return null;
    }
}
