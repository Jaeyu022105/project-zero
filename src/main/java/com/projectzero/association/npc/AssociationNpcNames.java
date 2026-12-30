package com.projectzero.association.npc;

import net.minecraft.util.RandomSource;

/** Original name pools and lounge rumor count for Association staff NPCs. */
public final class AssociationNpcNames {
    private AssociationNpcNames() {}

    public static final int LOUNGE_RUMOR_COUNT = 12;
    public static final int LOUNGE_ADVICE_PER_VARIANT = 3;

    private static final String[] RECEPTIONIST_NAMES = {
            "Maren", "Sera", "Talia", "Corin", "Nadia", "Linnea"
    };
    private static final String[] QUEST_CLERK_NAMES = {
            "Bram", "Gideon", "Hollis", "Ronan", "Vesper", "Kellan"
    };
    private static final String[] APPRAISER_NAMES = {
            "Orin", "Dahlia", "Soren", "Mirelle", "Caspian", "Beryl"
    };
    private static final String[] LOUNGE_HUNTER_NAMES = {
            "Kael", "Fenn", "Lyra", "Torin", "Sable", "Rowan", "Vane", "Briar"
    };

    private static final String[] HALL_NAMES = {
            "Aldric", "Bettany", "Corvin", "Delphine", "Edmund", "Farrah", "Gareth", "Helene", "Isolde", "Joram",
            "Katrin", "Leopold", "Marguerite", "Nestor", "Ottilie", "Percival", "Rosalind", "Sigmund", "Thessaly", "Wendell"
    };

    public static String pick(StaffRole role, RandomSource random) {
        String[] pool = switch (role) {
            case RECEPTIONIST -> RECEPTIONIST_NAMES;
            case QUEST_CLERK -> QUEST_CLERK_NAMES;
            case APPRAISER -> APPRAISER_NAMES;
            case LOUNGE_HUNTER -> LOUNGE_HUNTER_NAMES;
            default -> HALL_NAMES;
        };
        return pool[random.nextInt(pool.length)];
    }
}
