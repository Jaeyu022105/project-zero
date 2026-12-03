package com.projectzero.npc.dialogue;

import com.mojang.brigadier.CommandDispatcher;
import com.projectzero.ProjectZero;
import com.projectzero.association.npc.AssociationStaffEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/** Lifecycle hooks and op-only test command for the NPC dialogue framework. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DialogueEvents {
    private DialogueEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player instanceof ServerPlayer sp) {
            DialogueService.tickPlayer(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            DialogueService.close(sp, false);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            DialogueService.close(sp, true);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        DialogueService.clearAll();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        registerCommands(event.getDispatcher());
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .then(Commands.literal("dialogue")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("test")
                                .executes(ctx -> runTestDialogue(ctx.getSource())))));
    }

    private static int runTestDialogue(CommandSourceStack source) {
        ServerPlayer player;
        try {
            player = source.getPlayerOrException();
        } catch (Exception e) {
            return 0;
        }
        AABB box = player.getBoundingBox().inflate(DialogueRules.MAX_DISTANCE);
        List<AssociationStaffEntity> staff = player.serverLevel().getEntitiesOfClass(AssociationStaffEntity.class, box);
        Mob target = staff.stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                .map(e -> (Mob) e)
                .orElseGet(() -> player.serverLevel().getEntitiesOfClass(Mob.class, box).stream()
                        .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                        .orElse(null));
        if (target == null) {
            source.sendFailure(Component.literal("No staff NPC within 6 blocks to test dialogue."));
            return 0;
        }
        Component name = target instanceof AssociationStaffEntity s
                ? Component.literal(s.staffName())
                : target.getDisplayName();
        Component title = target instanceof AssociationStaffEntity s
                ? Component.literal(s.role().displayName)
                : Component.literal("Speaker");

        DialogueSpeaker testSpeaker = new DialogueSpeaker() {
            @Override
            public DialogueView open(ServerPlayer p) {
                return new DialogueView(target.getId(), name, title,
                        Component.literal("Testing the Association desk line. Can you hear me clearly?"),
                        List.of(
                                new DialogueOption("next1", Component.literal("Loud and clear."), DialogueOption.OptionKind.TALK),
                                new DialogueOption("bye", Component.literal("Never mind."), DialogueOption.OptionKind.LEAVE)
                        ));
            }

            @Override
            public @Nullable DialogueView choose(ServerPlayer p, String optionId) {
                return switch (optionId) {
                    case "next1" -> new DialogueView(target.getId(), name, title,
                            Component.literal("Good. Choice icons, keyboard numbers, and walking away all report back to the server."),
                            List.of(
                                    new DialogueOption("next2", Component.literal("One more line."), DialogueOption.OptionKind.ACTION),
                                    new DialogueOption("bye", Component.literal("Goodbye."), DialogueOption.OptionKind.LEAVE)
                            ));
                    case "next2" -> new DialogueView(target.getId(), name, title,
                            Component.literal("All three lines checked. Talk again whenever you need anything."),
                            List.of(
                                    new DialogueOption("bye", Component.literal("Close."), DialogueOption.OptionKind.LEAVE)
                            ));
                    default -> null;
                };
            }
        };

        boolean opened = DialogueService.openWithSpeaker(target, testSpeaker, player);
        return opened ? 1 : 0;
    }
}
