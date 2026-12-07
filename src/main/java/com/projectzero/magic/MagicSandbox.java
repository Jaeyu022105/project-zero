package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.LevelingRules;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.skills.SkillService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Test sandbox ({@code /pz magic sandbox on|off}, owner request 2026-12-07): level 200, Circle VII, every spell
 * learned, no mana cost and no cooldowns on anything, and a kit of every test wand (level 200, staff size,
 * free + no cooldown), the legendary items and the Staff of Condensed Ruin. A dev and testing tool only; ops only.
 */
public final class MagicSandbox {
    private MagicSandbox() {}

    public static final String KEY = ProjectZero.MOD_ID + ":sandbox";

    public static boolean on(Player player) {
        return player.getPersistentData().getBoolean(KEY);
    }

    public static void enable(ServerPlayer player, boolean giveKit) {
        player.getPersistentData().putBoolean(KEY, true);
        LevelingService.breakCeiling(player);
        LevelingService.setLevel(player, LevelingRules.MAX_LEVEL);
        CircleRank.set(player, CircleRank.MAX);
        MageProgress.grantRitual(player);
        for (Skill s : SkillRegistry.all()) {
            if (s.isSpell()) SkillService.learn(player, s, false);
        }
        com.projectzero.equipment.EquipmentService.refreshEffects(player);
        SkillService.setMana(player, SkillService.maxMana(player));
        if (giveKit) giveKit(player);
    }

    public static void disable(ServerPlayer player) {
        player.getPersistentData().remove(KEY);
    }

    public static void giveKit(ServerPlayer player) {
        List<ItemStack> kit = new ArrayList<>();
        for (MagicElement e : MagicElement.values()) {
            Item wand = ModItems.testWand(e);
            if (wand == null) continue;
            ItemStack stack = new ItemStack(wand);
            stack.set(ModDataComponents.TEST_WAND_LEVEL.get(), TestWandItem.MAX_LEVEL);
            stack.set(ModDataComponents.TEST_WAND_MODE.get(), TestWandItem.MODE_FREE_NO_COOLDOWN);
            stack.set(ModDataComponents.TEST_WAND_STAFF_SCALE.get(), true);
            kit.add(stack);
        }
        kit.add(new ItemStack(ModItems.CONDENSED_RUIN_STAFF.get()));
        kit.add(new ItemStack(ModItems.LAKELIGHT.get()));
        kit.add(new ItemStack(ModItems.THORNWAKE.get()));
        kit.add(new ItemStack(ModItems.VOLLEY_CROWN.get()));
        kit.add(new ItemStack(ModItems.STORMSPIRE.get()));
        kit.add(new ItemStack(ModItems.MIRRORWALL.get()));
        kit.add(new ItemStack(ModItems.DAWNLANCE.get()));
        kit.add(new ItemStack(ModItems.PACTBREAKER.get()));
        kit.add(new ItemStack(ModItems.APPRENTICE_STAFF.get()));
        kit.add(new ItemStack(ModItems.APPRENTICE_TOME.get()));
        for (ItemStack s : kit) {
            if (!player.getInventory().add(s)) player.drop(s, false);
        }
    }

    /** Set once the sandbox world has been prepared for this player. */
    public static final String SETUP_KEY = ProjectZero.MOD_ID + ":sandbox_setup";

    /**
     * First join of a dev sandbox world (JVM property {@code projectzero.sandbox.world}): moves the player and the
     * world spawn onto the nearest plains, sets keepInventory and magicTerrain, clear weather, and turns the
     * sandbox on with the kit. Runs once per player; does nothing without the property.
     */
    public static void firstJoin(ServerPlayer player) {
        if (System.getProperty("projectzero.sandbox.world") == null) return;
        if (player.getPersistentData().getBoolean(SETUP_KEY)) return;
        player.getPersistentData().putBoolean(SETUP_KEY, true);
        net.minecraft.server.level.ServerLevel level = player.serverLevel();
        net.minecraft.server.MinecraftServer server = level.getServer();
        net.minecraft.world.level.GameRules rules = level.getGameRules();
        rules.getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY).set(true, server);
        rules.getRule(BlockBlast.RULE_TERRAIN).set(true, server);
        level.setWeatherParameters(1_000_000, 0, false, false);
        level.setDayTime(6000);
        var found = level.findClosestBiome3d(b -> b.is(net.minecraft.world.level.biome.Biomes.PLAINS),
                player.blockPosition(), 6400, 32, 64);
        if (found != null) {
            net.minecraft.core.BlockPos p = found.getFirst();
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ());
            net.minecraft.core.BlockPos spawn = new net.minecraft.core.BlockPos(p.getX(), y, p.getZ());
            level.setDefaultSpawnPos(spawn, 0.0F);
            player.teleportTo(level, spawn.getX() + 0.5, y, spawn.getZ() + 0.5, player.getYRot(), 0.0F);
            player.setRespawnPosition(level.dimension(), spawn, 0.0F, true, false);
            ProjectZero.LOGGER.info("[Sandbox] spawn moved to plains at {}", spawn);
        } else {
            ProjectZero.LOGGER.warn("[Sandbox] no plains within 6400 blocks; staying at world spawn");
        }
        enable(player, true);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "[Sandbox] Level 200, Circle VII, every spell, no mana cost, no cooldowns. Kit is in your inventory."));
    }

    /** Every tick while on: mana stays full and nothing is on cooldown. */
    public static void tick(ServerPlayer player) {
        if (!on(player)) return;
        for (ItemStack held : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
            if (!held.isEmpty() && player.getCooldowns().isOnCooldown(held.getItem())) {
                player.getCooldowns().removeCooldown(held.getItem());
            }
        }
        PlayerSkills data = SkillService.get(player);
        int max = SkillService.maxMana(player);
        boolean dirty = data.rawMana() < max;
        for (Skill s : SkillRegistry.all()) {
            if (data.cooldownRemaining(s.id()) > 0) {
                data.setCooldown(s.id(), 0);
                dirty = true;
            }
        }
        if (dirty) {
            data.setMana(max, max);
            SkillService.set(player, data);
        }
    }
}
