package com.projectzero.network;

import com.projectzero.magic.CastService;
import com.projectzero.magic.TestWandItem;
import com.projectzero.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client to server: a creative test wand control (MAGIC-COMBAT-PLAN §3a2). Shift + right-click
 * cycles the mode, shift + scroll changes the test level, shift + middle-click toggles wand/staff
 * scale. Only for players allowed to use test wands; the result shows on the action bar.
 */
public record TestWandPacket(int action, int amount) {
    public static final int CYCLE_MODE = 0, LEVEL = 1, TOGGLE_SCALE = 2;

    public static void encode(TestWandPacket m, FriendlyByteBuf buf) {
        buf.writeByte(m.action);
        buf.writeVarInt(m.amount);
    }

    public static TestWandPacket decode(FriendlyByteBuf buf) {
        return new TestWandPacket(buf.readByte(), buf.readVarInt());
    }

    public static void handle(TestWandPacket m, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) apply(player, m);
        ctx.setPacketHandled(true);
    }

    private static void apply(ServerPlayer player, TestWandPacket m) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof TestWandItem) || !TestWandItem.canUse(player)) return;
        if (CastService.isCasting(player)) return;
        switch (m.action) {
            case CYCLE_MODE -> stack.set(ModDataComponents.TEST_WAND_MODE.get(), (TestWandItem.mode(stack) + 1) % 3);
            case LEVEL -> {
                int step = Math.max(-25, Math.min(25, m.amount));
                int lvl = Math.max(TestWandItem.MIN_LEVEL, Math.min(TestWandItem.MAX_LEVEL, TestWandItem.testLevel(stack) + step));
                stack.set(ModDataComponents.TEST_WAND_LEVEL.get(), lvl);
            }
            case TOGGLE_SCALE -> stack.set(ModDataComponents.TEST_WAND_STAFF_SCALE.get(), !TestWandItem.staffScale(stack));
            default -> { return; }
        }
        player.displayClientMessage(Component.translatable("magic.projectzero.test_wand.state",
                TestWandItem.modeName(TestWandItem.mode(stack)), TestWandItem.testLevel(stack),
                Component.translatable(TestWandItem.staffScale(stack) ? "tooltip.projectzero.test_wand.staff"
                        : "tooltip.projectzero.test_wand.wand")).withStyle(ChatFormatting.GOLD), true);
    }
}
