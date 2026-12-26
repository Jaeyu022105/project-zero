package com.projectzero.sea.swell;

/** What the server last said about the sea; no client imports, so the packet can write it. Read by {@code client/sea/swell/ClientSwell}. */
public final class ClientSeaState {
    private ClientSeaState() {}

    public static volatile float rough;
}
