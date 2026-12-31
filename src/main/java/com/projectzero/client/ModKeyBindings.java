package com.projectzero.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.projectzero.ProjectZero;
import com.projectzero.network.CastSkillPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.client.map.WorldMapScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public final class ModKeyBindings {
    private ModKeyBindings() {}

    public static final String CATEGORY = "key.categories." + ProjectZero.MOD_ID;

    public static final KeyMapping OPEN_STATUS = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".status",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            CATEGORY);

    public static final KeyMapping SKILL_1 = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".skill_1",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            CATEGORY);

    public static final KeyMapping SKILL_2 = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".skill_2",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_X,
            CATEGORY);

    public static final KeyMapping SKILL_3 = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".skill_3",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            CATEGORY);

    public static final KeyMapping SKILL_4 = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".skill_4",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            CATEGORY);

    public static final KeyMapping OPEN_SKILLS = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".skills",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            CATEGORY);

    public static final KeyMapping OPEN_COMPANIONS = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".companions",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_U,
            CATEGORY);

    public static final KeyMapping OPEN_BACKPACK = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".backpack",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            CATEGORY);

    public static final KeyMapping OPEN_WORLD_MAP = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".world_map",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_M,
            CATEGORY);

    /** Switches the minimap between turning with the view and north-up. */
    public static final KeyMapping MINIMAP_ROTATION = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".minimap_rotation",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_N,
            CATEGORY);

    /** Swaps to the next skill preset, usable mid-fight. */
    /** Tome key (MAGIC-COMBAT-PLAN §3a): page 1, Shift for page 2. Only with a tome beside a wand. */
    public static final KeyMapping TOME = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".tome",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            CATEGORY);

    public static final KeyMapping CYCLE_PRESET = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".cycle_preset",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            CATEGORY);

    /** Optional dedicated guard/parry key (unbound by default; works with any melee item or shield). */
    public static final KeyMapping GUARD = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".guard",
            InputConstants.Type.KEYSYM,
            InputConstants.UNKNOWN.getValue(),
            CATEGORY);

    /** Shows or hides the System nameplates over ranked monsters. */
    public static final KeyMapping TOGGLE_NAMEPLATES = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".nameplates",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            CATEGORY);

    /** Wyvern mount fireball attack key (default R; takes priority over preset cycling while mounted). */
    public static final KeyMapping MOUNT_FIREBALL = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".mount_fireball",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            CATEGORY);

    /** Dodge roll / backstep key (default Left Alt; DESIGN-DOCUMENT.md §26a). */
    public static final KeyMapping DODGE = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".dodge",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_ALT,
            CATEGORY);

    /** Souls-style target lock-on: press to lock onto an enemy, press again to let go (§26a). */
    public static final KeyMapping LOCK_ON = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".lock_on",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Y,
            CATEGORY);

    /** Folds the objective lines under the minimap to an icon, or opens them (owner 2026-12-19). */
    public static final KeyMapping TOGGLE_QUEST_TRACKER = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".quest_tracker",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_O,
            CATEGORY);

    /** Opens the Main Story System window (§24f). */
    public static final KeyMapping OPEN_STORY = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".story",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_L,
            CATEGORY);

    /** Walking styles and gestures (§48). */
    public static final KeyMapping OPEN_MANNERS = new KeyMapping(
            "key." + ProjectZero.MOD_ID + ".manners",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_I,
            CATEGORY);

    public static final KeyMapping[] SKILL_KEYS = {SKILL_1, SKILL_2, SKILL_3, SKILL_4};

    @Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(OPEN_STATUS);
            event.register(OPEN_SKILLS);
            event.register(OPEN_COMPANIONS);
            event.register(OPEN_BACKPACK);
            event.register(OPEN_WORLD_MAP);
            event.register(MINIMAP_ROTATION);
            event.register(CYCLE_PRESET);
            event.register(TOME);
            event.register(GUARD);
            event.register(DODGE);
            event.register(LOCK_ON);
            event.register(TOGGLE_NAMEPLATES);
            event.register(TOGGLE_QUEST_TRACKER);
            event.register(MOUNT_FIREBALL);
            event.register(OPEN_STORY);
            event.register(OPEN_MANNERS);
            for (KeyMapping key : SKILL_KEYS) {
                event.register(key);
            }
        }
    }

    @Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Handler {
        /**
         * The Story window and vanilla's advancements share L. Vanilla opens its screen first, which kept the Story
         * window from ever opening; advancements stay reachable from the pause menu.
         */
        @SubscribeEvent
        public static void onScreenOpening(net.minecraftforge.client.event.ScreenEvent.Opening event) {
            Minecraft mc = Minecraft.getInstance();
            if (event.getNewScreen() instanceof net.minecraft.client.gui.screens.advancements.AdvancementsScreen
                    && mc.screen == null && OPEN_STORY.same(mc.options.keyAdvancements)) event.setCanceled(true);
        }

        /**
         * Reads presses every client tick, not on {@code InputEvent.Key}: that event only fires for the keyboard,
         * so a key bound to a mouse button stayed queued until the next keyboard event. A dodge on a side button
         * then fired when W was let go, with no direction held, and came out as a backstep.
         */
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            while (DODGE.consumeClick()) {
                ClientDodgeHandler.triggerFromKey();
            }
            while (LOCK_ON.consumeClick()) {
                if (mc.player != null && mc.screen == null) ClientLockOn.toggle();
            }
            while (OPEN_STATUS.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    if (!com.projectzero.client.menu.FloatingPanel.call(StatusScreen.class, StatusScreen::new, StatusScreen.W, StatusScreen.H)) {
                        mc.setScreen(new StatusScreen());
                    }
                }
            }
            while (OPEN_SKILLS.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    if (!com.projectzero.client.menu.FloatingPanel.call(SkillLoadoutScreen.class, SkillLoadoutScreen::new, SkillLoadoutScreen.W, SkillLoadoutScreen.H)) {
                        mc.setScreen(new SkillLoadoutScreen());
                    }
                }
            }
            while (OPEN_COMPANIONS.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    if (ClientJobCache.hasCompanions()) {
                        if (!com.projectzero.client.menu.FloatingPanel.call(CompanionsScreen.class, CompanionsScreen::new, CompanionsScreen.W, CompanionsScreen.H)) {
                            mc.setScreen(new CompanionsScreen());
                        }
                    } else {
                        mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal("[System] ")
                                .withStyle(net.minecraft.ChatFormatting.AQUA)
                                .append(net.minecraft.network.chat.Component.translatable("notice.projectzero.companions.job_required")
                                        .withStyle(net.minecraft.ChatFormatting.WHITE)), true);
                    }
                }
            }
            while (OPEN_BACKPACK.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    if (ClientWornGear.backpack(mc.player.getId()) != null) {
                        mc.player.playSound(net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.28F, 1.25F);
                    }
                    ModNetwork.sendToServer(new com.projectzero.network.OpenBackpackPacket());
                }
            }
            while (OPEN_WORLD_MAP.consumeClick()) {
                if (mc.player != null && mc.screen == null) mc.setScreen(new WorldMapScreen());
                else if (mc.screen instanceof WorldMapScreen) mc.setScreen(null);
            }
            while (OPEN_STORY.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    if (!com.projectzero.client.menu.FloatingPanel.call(com.projectzero.client.story.StoryScreen.class, com.projectzero.client.story.StoryScreen::new, com.projectzero.client.story.StoryScreen.W, com.projectzero.client.story.StoryScreen.H)) {
                        mc.setScreen(new com.projectzero.client.story.StoryScreen());
                    }
                } else if (mc.screen instanceof com.projectzero.client.story.StoryScreen) mc.setScreen(null);
            }
            while (OPEN_MANNERS.consumeClick()) {
                if (mc.player != null && mc.screen == null) mc.setScreen(new com.projectzero.client.manners.MannersScreen());
            }
            while (TOGGLE_QUEST_TRACKER.consumeClick()) {
                if (mc.player != null && mc.screen == null) MinimapOverlay.toggleQuestTracker();
            }
            while (TOGGLE_NAMEPLATES.consumeClick()) {
                if (mc.player != null && mc.screen == null) MobNameplateRenderer.toggle();
            }
            while (MINIMAP_ROTATION.consumeClick()) {
                if (mc.player != null && mc.screen == null) MinimapOverlay.toggleNorthUp();
            }
            while (CYCLE_PRESET.consumeClick()) {
                // With a catalyst, R is tap = preset / hold = spell wheel (ClientMagicInput).
                // While riding a wyvern, R fires the wyvern's fireball (ClientWyvernInput).
                if (mc.player != null && mc.screen == null
                        && !com.projectzero.client.magic.ClientMagicInput.active()
                        && !com.projectzero.client.mount.ClientWyvernInput.isRidingWyvern()) {
                    ModNetwork.sendToServer(new com.projectzero.network.SwitchPresetPacket(-1));
                }
            }
            for (int i = 0; i < SKILL_KEYS.length; i++) {
                while (SKILL_KEYS[i].consumeClick()) {
                    if (mc.player != null && mc.screen == null) {
                        ModNetwork.sendToServer(new CastSkillPacket(i));
                    }
                }
            }
        }
    }
}
