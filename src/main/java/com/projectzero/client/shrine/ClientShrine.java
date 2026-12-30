package com.projectzero.client.shrine;

/** What the server told this client about the player's own shrines. */
public final class ClientShrine {
    private ClientShrine() {}

    private static int fallen;
    private static boolean taken;

    public static void set(int chains, boolean sword) {
        fallen = chains;
        taken = sword;
    }

    public static boolean holds(int chain) { return (fallen & 1 << chain) == 0; }
    public static boolean taken() { return taken; }
}
