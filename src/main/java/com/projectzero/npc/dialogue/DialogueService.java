package com.projectzero.npc.dialogue;

import com.projectzero.network.CloseDialoguePacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenDialoguePacket;
import com.projectzero.story.StoryDialogueHook;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative manager for active NPC dialogue sessions.
 * Tracks which entity each player is speaking with and which option ids are valid right now.
 */
public final class DialogueService {
    private DialogueService() {}

    private static final class Session {
        final ResourceKey<Level> dimension;
        final int entityId;
        final @Nullable DialogueSpeaker speakerOverride;
        Set<String> validOptions;
        long lastActivityTick;
        /** What each option says, so the player's hands can go with the words. */
        Map<String, String> optionWords = Map.of();

        Session(ResourceKey<Level> dimension, int entityId, @Nullable DialogueSpeaker speakerOverride,
                Set<String> validOptions, long tick) {
            this.dimension = dimension;
            this.entityId = entityId;
            this.speakerOverride = speakerOverride;
            this.validOptions = validOptions;
            this.lastActivityTick = tick;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    public static boolean open(Entity entity, ServerPlayer player) {
        if (!(entity instanceof DialogueSpeaker speaker)) return false;
        return open(entity, speaker, player, false);
    }

    public static boolean openWithSpeaker(Entity entity, DialogueSpeaker speaker, ServerPlayer player) {
        return open(entity, speaker, player, true);
    }

    private static boolean open(Entity entity, DialogueSpeaker speaker, ServerPlayer player, boolean override) {
        if (entity == null || !entity.isAlive() || !player.isAlive()) return false;
        if (entity.level() != player.level()) return false;
        if (tooFar(entity, player)) return false;

        DialogueView view = speaker.open(player);
        if (view == null) {
            close(player, true);
            return false;
        }
        view = StoryDialogueHook.injectStoryOption(player, speaker, view);
        view = com.projectzero.standing.StandingDialogueHook.onDialogueOpen(player, entity, speaker, view);
        view = com.projectzero.association.reading.ManaReading.onOpen(player, speaker, com.projectzero.hired.HireDialogue.onOpen(player, speaker, view));
        long now = player.serverLevel().getGameTime();
        if (entity instanceof com.projectzero.npc.mind.NpcMind.Holder mindHolder) {
            com.projectzero.npc.mind.NpcMind.onDialogueStarted(entity, player);
            com.projectzero.npc.mind.NpcMind mind = mindHolder.npcMind();
            DialogueMood mindMood = mind.greetingMoodFor(player.getUUID(), now);
            DialogueMood resolvedMood = view.mood() == DialogueMood.NEUTRAL ? mindMood : view.mood();
            net.minecraft.network.chat.Component line = view.line();
            if (mind.memory().hasRecent(com.projectzero.npc.mind.NpcMemory.MemoryType.PLAYER_HURT, player.getUUID(), now)) {
                line = net.minecraft.network.chat.Component.translatable("dialogue.projectzero.mind.greeting.cold")
                        .append(net.minecraft.network.chat.Component.literal(" "))
                        .append(line);
                resolvedMood = DialogueMood.ANGRY;
            }
            if (resolvedMood != view.mood() || line != view.line()) {
                view = new DialogueView(view.entityId(), view.speakerName(), view.speakerTitle(), line, view.options(), resolvedMood);
            }
        }
        Set<String> valid = collectOptionIds(view);
        SESSIONS.put(player.getUUID(), new Session(
                player.serverLevel().dimension(),
                entity.getId(),
                override ? speaker : null,
                valid,
                now
        ));
        SESSIONS.get(player.getUUID()).optionWords = words(view);
        ModNetwork.sendToPlayer(player, new OpenDialoguePacket(view));
        facePlayer(entity, player);
        if (entity instanceof net.minecraft.world.entity.PathfinderMob mob) {
            com.projectzero.npc.anim.NpcAnimController.onDialogueLine(mob, view.mood(), view.line().getString());
        }
        return true;
    }

    public static void choose(ServerPlayer player, int entityId, String optionId) {
        if (optionId == null || optionId.isEmpty()) return;
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || session.entityId != entityId) return;
        if (!session.validOptions.contains(optionId)) return;

        if (!player.isAlive() || !player.serverLevel().dimension().equals(session.dimension)) {
            close(player, true);
            return;
        }
        Entity entity = player.serverLevel().getEntity(entityId);
        if (entity == null || !entity.isAlive() || tooFar(entity, player)) {
            close(player, true);
            return;
        }
        DialogueSpeaker speaker = session.speakerOverride != null
                ? session.speakerOverride
                : (entity instanceof DialogueSpeaker ds ? ds : null);
        if (speaker == null) {
            close(player, true);
            return;
        }

        if (session.optionWords.get(optionId) instanceof String words) {
            com.projectzero.manners.MannersService.onPlayerSpeaks(player, words);
        }
        DialogueView next;
        if (StoryDialogueHook.isStoryOption(optionId)) {
            next = StoryDialogueHook.handleChoice(player, entity, speaker, optionId);
        } else if (com.projectzero.standing.StandingDialogueHook.isStandingOption(optionId)) {
            next = com.projectzero.standing.StandingDialogueHook.handleChoice(player, entity, speaker, optionId);
        } else if (com.projectzero.association.reading.ManaReading.isOption(optionId)) {
            next = com.projectzero.association.reading.ManaReading.choose(player, entity, speaker);
        } else if (com.projectzero.hired.HireDialogue.isHireOption(optionId)) {
            next = com.projectzero.hired.HireDialogue.choose(player, entity, speaker, optionId);
        } else {
            next = speaker.choose(player, optionId);
        }
        if (next == null) {
            close(player, true);
            return;
        }
        if (!StoryDialogueHook.isStoryOption(optionId) && !com.projectzero.standing.StandingDialogueHook.isStandingOption(optionId)
                && "back".equals(optionId)) {
            next = StoryDialogueHook.injectStoryOption(player, speaker, next);
            next = com.projectzero.standing.StandingDialogueHook.onDialogueOpen(player, entity, speaker, next);
            next = com.projectzero.association.reading.ManaReading.onOpen(player, speaker, com.projectzero.hired.HireDialogue.onOpen(player, speaker, next));
        }
        session.validOptions = collectOptionIds(next);
        session.optionWords = words(next);
        session.lastActivityTick = player.serverLevel().getGameTime();
        ModNetwork.sendToPlayer(player, new OpenDialoguePacket(next));
        facePlayer(entity, player);
        if (entity instanceof net.minecraft.world.entity.PathfinderMob mob) {
            com.projectzero.npc.anim.NpcAnimController.onDialogueLine(mob, next.mood(), next.line().getString());
        }
    }

    public static void close(ServerPlayer player, boolean sendPacket) {
        Session removed = SESSIONS.remove(player.getUUID());
        if (sendPacket && removed != null) {
            ModNetwork.sendToPlayer(player, new CloseDialoguePacket());
        }
    }

    public static boolean isInDialogue(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static boolean isEntityTalking(Entity entity) {
        if (entity == null) return false;
        int id = entity.getId();
        ResourceKey<Level> dim = entity.level().dimension();
        for (Session s : SESSIONS.values()) {
            if (s.entityId == id && s.dimension.equals(dim)) return true;
        }
        return false;
    }

    /** Called once per tick for each player on the server. */
    public static void tickPlayer(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (!player.isAlive() || !level.dimension().equals(session.dimension)
                || now - session.lastActivityTick > DialogueRules.TIMEOUT_TICKS) {
            close(player, true);
            return;
        }
        Entity entity = level.getEntity(session.entityId);
        if (entity == null || !entity.isAlive() || tooFar(entity, player)) {
            close(player, true);
            return;
        }
        facePlayer(entity, player);
    }

    public static void clearAll() {
        SESSIONS.clear();
    }

    private static Set<String> collectOptionIds(DialogueView view) {
        Set<String> ids = new HashSet<>();
        for (DialogueOption opt : view.options()) {
            ids.add(opt.id());
        }
        return ids;
    }

    private static Map<String, String> words(DialogueView view) {
        Map<String, String> words = new java.util.HashMap<>();
        for (DialogueOption opt : view.options()) words.put(opt.id(), opt.label().getString());
        return words;
    }

    private static boolean tooFar(Entity entity, ServerPlayer player) {
        double reach = entity instanceof DialogueSpeaker s ? s.talkReach() : DialogueRules.MAX_DISTANCE;
        return entity.distanceToSqr(player) > reach * reach;
    }

    private static void facePlayer(Entity entity, ServerPlayer player) {
        if (!(entity instanceof Mob mob) || entity instanceof DialogueSpeaker s && !s.turnsToSpeaker()) return;
        mob.getNavigation().stop();
        mob.getLookControl().setLookAt(player, 30.0F, 30.0F);
        double dx = player.getX() - mob.getX();
        double dz = player.getZ() - mob.getZ();
        if (dx * dx + dz * dz > 1.0E-4) {
            float targetYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
            float nextYaw = Mth.approachDegrees(mob.getYRot(), targetYaw, 20.0F);
            mob.setYRot(nextYaw);
            mob.yBodyRot = nextYaw;
            mob.yHeadRot = nextYaw;
        }
    }
}
