package com.projectzero.client;

/** Last server-synchronized wallet balance for the local player. */
public final class ClientWalletCache {
    private ClientWalletCache() {}
    private static long balance;
    public static long balance() { return balance; }
    public static void set(long value) { balance = Math.max(0L, value); }
}
