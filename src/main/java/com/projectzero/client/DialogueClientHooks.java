package com.projectzero.client;

import com.projectzero.npc.dialogue.DialogueView;
import net.minecraft.client.Minecraft;

/** Client-only entry points for opening, updating, and closing {@link DialogueScreen}. */
public final class DialogueClientHooks {
    private DialogueClientHooks() {}

    public static void openOrUpdate(DialogueView view) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DialogueScreen current) {
            current.updateView(view);
        } else {
            mc.setScreen(new DialogueScreen(view));
        }
    }

    public static void close() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DialogueScreen) {
            mc.setScreen(null);
        }
    }
}
