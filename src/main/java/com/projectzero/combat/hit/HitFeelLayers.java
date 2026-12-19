package com.projectzero.combat.hit;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The four layers of the heavy hit recipe (DESIGN-DOCUMENT.md §29b), each switchable per attacker
 * with {@code /pz feel layers <digits|all|none>} so a tester can add them one at a time and feel
 * what each does. Debug only: not saved, everyone starts with all four on.
 * <ol>
 *   <li>Hit reaction + hitstop: the victim's flinch pose and shake, the hitstop freeze.</li>
 *   <li>Flash + shake: the white flash, the coloured rim and the camera shake.</li>
 *   <li>Blood: the spray on hit.</li>
 *   <li>Slash + sparks: the sparks, the edge smear and the falling embers or chips.</li>
 * </ol>
 * The impact sound always plays.
 */
public final class HitFeelLayers {
    private HitFeelLayers() {}

    public static final int REACTION = 1, FLASH = 1 << 1, BLOOD = 1 << 2, SPARKS = 1 << 3;
    public static final int ALL = REACTION | FLASH | BLOOD | SPARKS;

    private static final Map<UUID, Integer> MASKS = new ConcurrentHashMap<>();

    /** The layers on for hits dealt by this entity (all, for anything but a player who changed them). */
    public static int of(Entity attacker) {
        return attacker instanceof ServerPlayer p ? MASKS.getOrDefault(p.getUUID(), ALL) : ALL;
    }

    public static boolean on(Entity attacker, int layer) {
        return (of(attacker) & layer) != 0;
    }

    public static void clearAll() {
        MASKS.clear();
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("feel")
                        .then(Commands.literal("layers")
                                .executes(ctx -> show(ctx.getSource()))
                                .then(Commands.argument("layers", StringArgumentType.word())
                                        .suggests((ctx, b) -> {
                                            for (String s : new String[]{"all", "none", "1", "12", "123", "1234"}) b.suggest(s);
                                            return b.buildFuture();
                                        })
                                        .executes(ctx -> set(ctx.getSource(), StringArgumentType.getString(ctx, "layers")))))));
    }

    private static int set(CommandSourceStack src, String arg) {
        ServerPlayer player = src.getPlayer();
        if (player == null) {
            src.sendFailure(Component.literal("Run this as a player."));
            return 0;
        }
        int mask;
        if (arg.equalsIgnoreCase("all")) mask = ALL;
        else if (arg.equalsIgnoreCase("none")) mask = 0;
        else {
            mask = 0;
            for (char c : arg.toCharArray()) {
                if (c < '1' || c > '4') {
                    src.sendFailure(Component.literal("Use digits 1 to 4 (e.g. 12), all or none."));
                    return 0;
                }
                mask |= 1 << (c - '1');
            }
        }
        if (mask == ALL) MASKS.remove(player.getUUID());
        else MASKS.put(player.getUUID(), mask);
        return show(src);
    }

    private static int show(CommandSourceStack src) {
        int mask = src.getPlayer() == null ? ALL : of(src.getPlayer());
        String line = "Hit feel layers: "
                + mark(mask, REACTION) + "1 reaction + hitstop  "
                + mark(mask, FLASH) + "2 flash + shake  "
                + mark(mask, BLOOD) + "3 blood  "
                + mark(mask, SPARKS) + "4 slash + sparks";
        src.sendSuccess(() -> Component.literal(line), false);
        return mask == 0 ? 1 : mask;
    }

    private static String mark(int mask, int layer) {
        return (mask & layer) != 0 ? "[x] " : "[ ] ";
    }
}
