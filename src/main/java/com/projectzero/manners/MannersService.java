package com.projectzero.manners;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.WalkStylePacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/** Players' own manners (§48): the walk they picked, gestures they ask for, and hands that move when they chat. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MannersService {
    private MannersService() {}

    private static final String KEY = "projectzero_walk";
    /** At most one gesture this often, so nobody can flood the others. */
    private static final int GESTURE_GAP = 8;
    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

    public static WalkStyle walk(Player player) {
        return WalkStyle.byId(player.getPersistentData().getCompound(ServerPlayer.PERSISTED_NBT_TAG).getInt(KEY));
    }

    public static void setWalk(ServerPlayer player, WalkStyle style) {
        if (style == WalkStyle.HURT) return;
        CompoundTag kept = player.getPersistentData().getCompound(ServerPlayer.PERSISTED_NBT_TAG);
        kept.putInt(KEY, style.ordinal());
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
        ModNetwork.sendToTrackingAndSelf(player, new WalkStylePacket(player.getId(), style.ordinal()));
    }

    public static void requestGesture(ServerPlayer player, Gesture gesture) {
        if (gesture == null || !gesture.forPlayers || !player.isAlive() || player.isSpectator()) return;
        long now = player.level().getGameTime();
        Long last = LAST.get(player.getUUID());
        if (last != null && now - last >= 0 && now - last < GESTURE_GAP) return;
        LAST.put(player.getUUID(), now);
        Gestures.play(player, gesture);
    }

    /** A player answering in a conversation: hands and head go with the words. */
    public static void onPlayerSpeaks(ServerPlayer player, String words) {
        if (player.isSpectator() || player.isInvisible()) return;
        Gestures.play(player, forWords(words, player.getRandom().nextInt(5)));
    }

    private static final Pattern HELLO = Pattern.compile("\\b(hi|hey|hello|yo|sup|bye|goodbye|cya|farewell|wave)\\b");
    private static final Pattern LAUGH = Pattern.compile("(\\b(lol|lmao|lmfao|rofl|xd)\\b|haha|hehe)");
    private static final Pattern YES = Pattern.compile("^(yes|yeah|yep|yup|ok|okay|sure|right|agreed|deal)\\b");
    private static final Pattern NO = Pattern.compile("^(no|nope|nah|never)\\b");
    private static final Pattern DUNNO = Pattern.compile("(\\b(idk|dunno|maybe|whatever)\\b|don'?t know|not sure)");
    private static final Pattern COME = Pattern.compile("(\\bcome (here|on|over)\\b|follow me|let'?s go)");
    private static final Pattern THERE = Pattern.compile("(over there|\\blook\\b|that way)");
    private static final Pattern THANKS = Pattern.compile("\\b(thanks|thank you|ty|thx)\\b");
    private static final Pattern GREAT = Pattern.compile("(\\b(gg|yay|nice|great|awesome)\\b|let'?s goo+)");

    static Gesture forWords(String words, int pick) {
        String w = words.toLowerCase(Locale.ROOT).trim();
        if (LAUGH.matcher(w).find()) return Gesture.LAUGH;
        if (HELLO.matcher(w).find()) return Gesture.WAVE;
        if (DUNNO.matcher(w).find()) return Gesture.SHRUG;
        if (COME.matcher(w).find()) return Gesture.BECKON;
        if (THANKS.matcher(w).find()) return Gesture.TALK_HEART;
        if (GREAT.matcher(w).find()) return Gesture.CHEER;
        if (YES.matcher(w).find()) return Gesture.NOD;
        if (NO.matcher(w).find()) return Gesture.SHAKE_HEAD;
        if (THERE.matcher(w).find()) return Gesture.POINT;
        return switch (pick) {
            case 0 -> Gesture.TALK_CHOP;
            case 1 -> Gesture.TALK_WEIGH;
            case 2 -> Gesture.TALK_COUNT;
            case 3 -> w.endsWith("?") ? Gesture.SHRUG : Gesture.TALK_HEART;
            default -> Gesture.TALK_OPEN_HAND;
        };
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onChat(ServerChatEvent event) {
        if (event.isCanceled()) return;
        ServerPlayer player = event.getPlayer();
        String words = event.getRawText();
        // chat may arrive off the main thread
        player.server.execute(() -> onPlayerSpeaks(player, words));
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer viewer) {
            WalkStyle style = walk(seen);
            if (style != WalkStyle.NORMAL) ModNetwork.sendToPlayer(viewer, new WalkStylePacket(seen.getId(), style.ordinal()));
        }
    }

    private static void sendOwn(Player who) {
        if (who instanceof ServerPlayer player) {
            ModNetwork.sendToPlayer(player, new WalkStylePacket(player.getId(), walk(player).ordinal()));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) { sendOwn(event.getEntity()); }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) { sendOwn(event.getEntity()); }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) { sendOwn(event.getEntity()); }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) { LAST.remove(event.getEntity().getUUID()); }
}
