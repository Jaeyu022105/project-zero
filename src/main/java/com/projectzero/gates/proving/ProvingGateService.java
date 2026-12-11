package com.projectzero.gates.proving;

import com.projectzero.ProjectZero;
import com.projectzero.association.AssociationService;
import com.projectzero.association.HunterRank;
import com.projectzero.economy.WalletService;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateBlock;
import com.projectzero.gates.GateBlockEntity;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateRules;
import com.projectzero.gates.GateService;
import com.projectzero.gates.GateSize;
import com.projectzero.jobs.Job;
import com.projectzero.jobs.JobRegistry;
import com.projectzero.jobs.JobService;
import com.projectzero.jobs.PlayerJob;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModItems;
import com.projectzero.standing.StandingRequirement;
import com.projectzero.standing.StandingService;
import com.projectzero.towers.boss.FloorBossController;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side orchestrator for the solo Proving Gate job trial (DESIGN-DOCUMENT.md §5, §24b).
 */
public final class ProvingGateService {
    private ProvingGateService() {}

    public static final String LAST_PROVING_TICK_KEY = ProjectZero.MOD_ID + ":last_proving_tick";

    private static final Map<Integer, FloorBossController> CONTROLLERS_BY_SLOT = new ConcurrentHashMap<>();
    private static final Map<UUID, FloorBossController> CONTROLLERS_BY_BOSS = new ConcurrentHashMap<>();
    private static final Map<Integer, UUID> SHADE_BY_SLOT = new ConcurrentHashMap<>();

    public static void clearRuntimeState() {
        CONTROLLERS_BY_SLOT.clear();
        CONTROLLERS_BY_BOSS.clear();
        SHADE_BY_SLOT.clear();
    }

    public static @Nullable FloorBossController controllerForBoss(UUID bossId) {
        return CONTROLLERS_BY_BOSS.get(bossId);
    }

    public static @Nullable String validateRequest(ServerPlayer player) {
        if (player.getServer() == null) return "Server unavailable.";
        HunterRank rank = AssociationService.rank(player);
        if (rank.ordinal() < ProvingRules.MIN_RANK.ordinal()) {
            return "Requires Hunter Rank " + ProvingRules.MIN_RANK.name() + " or higher.";
        }
        StandingRequirement req = new StandingRequirement(StandingService.FACTION_ASSOCIATION, ProvingRules.MIN_STANDING);
        if (!req.isMet(player)) {
            return "Requires " + ProvingRules.MIN_STANDING.displayName() + " standing with the Hunter's Association.";
        }
        PlayerJob pj = JobService.get(player);
        if (!pj.hasJob()) return "You must hold a base job first.";
        if (pj.hasAdvancedForm()) return "Your job has already advanced.";
        if (JobRegistry.advancedFormOf(pj.jobId()) == null) return "Your current job has no advanced form on record.";

        long now = player.getServer().overworld().getGameTime();
        long last = player.getPersistentData().getLong(LAST_PROVING_TICK_KEY);
        if (last > 0L && now - last < ProvingRules.COOLDOWN_TICKS) {
            long daysLeft = Math.max(1L, (ProvingRules.COOLDOWN_TICKS - (now - last) + 23_999L) / 24_000L);
            return "The Association allows one Proving Gate per in-game week (" + daysLeft + " day(s) remaining).";
        }
        if (WalletService.balance(player) < ProvingRules.FEE) {
            return "The Proving Gate fee is " + ProvingRules.FEE + " Marks (no refunds).";
        }
        return null;
    }

    /** Opens a solo white-edged Proving Gate in the nearest Frontier Town plaza for {@code player}. */
    public static @Nullable String openProvingGate(ServerPlayer player, boolean adminBypass) {
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        ServerLevel dungeonLevel = server.getLevel(GateService.DUNGEON);
        if (dungeonLevel == null) return "Missing projectzero:dungeon dimension.";

        if (!adminBypass) {
            String err = validateRequest(player);
            if (err != null) return err;
            if (!WalletService.charge(player, ProvingRules.FEE)) {
                return "Not enough Marks (" + ProvingRules.FEE + " required).";
            }
            player.getPersistentData().putLong(LAST_PROVING_TICK_KEY, server.overworld().getGameTime());
        }

        ServerLevel overworld = player.serverLevel();
        BlockPos gateBase = findPlazaSpot(overworld, player);
        GateRank rank = GateRank.byName(AssociationService.rank(player).name());
        if (rank == null) rank = GateRank.C;
        GateSize size = GateSize.SMALL;

        DungeonSavedData data = DungeonSavedData.get(dungeonLevel);
        DungeonSavedData.DungeonRecord rec = data.allocate(
                rank, size, overworld.dimension().location(), gateBase, true, false);
        rec.proving = true;
        rec.storyOwner = player.getUUID();
        data.setDirty();

        int pw = size.portalWidth();
        int ph = size.portalHeight();
        long now = overworld.getGameTime();
        BlockState portal = ModBlocks.GATE_PORTAL.get().defaultBlockState()
                .setValue(GateBlock.RANK, rank)
                .setValue(GateBlock.EXIT, false)
                .setValue(GateBlock.SEA, false)
                .setValue(GateBlock.BROKEN, false)
                .setValue(GateBlock.RED, false)
                .setValue(GateBlock.PROVING, true);

        for (int w = -1; w <= pw; w++) {
            for (int h = 0; h <= ph; h++) {
                BlockPos p = gateBase.offset(w, h, 0);
                boolean inside = w >= 0 && w < pw && h < ph;
                if (inside) {
                    overworld.setBlock(p, portal, Block.UPDATE_ALL);
                    if (overworld.getBlockEntity(p) instanceof GateBlockEntity be) {
                        be.configure(rank, size, now, rec.slot, gateBase);
                        be.setProvingOwner(player.getUUID());
                    }
                } else if (!overworld.getBlockState(p).isAir()
                        && overworld.getBlockState(p).getDestroySpeed(overworld, p) >= 0) {
                    overworld.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        overworld.playSound(null, gateBase, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 1.35F);
        SystemNotices.system(player, NoticeType.GATE, Component.literal("PROVING GATE"),
                Component.literal("A solo Proving Gate has opened in the town plaza at "
                        + gateBase.getX() + ", " + gateBase.getY() + ", " + gateBase.getZ() + ".")
                        .withStyle(ChatFormatting.WHITE), null);
        return null;
    }

    private static BlockPos findPlazaSpot(ServerLevel level, ServerPlayer player) {
        TownSavedData.TownRecord town = TownSavedData.get(level).findNearest(player.blockPosition());
        if (town != null && town.center().distSqr(player.blockPosition()) <= 160.0 * 160.0) {
            return town.center().offset(-1, 1, 7);
        }
        return player.blockPosition().relative(player.getDirection(), 5);
    }

    /** Enters a solo Proving Gate (strictly enforces single challenger — party members cannot follow). */
    public static void onEnterProvingGate(ServerPlayer player, BlockPos anchorPos, GateBlockEntity anchorBe) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ServerLevel dungeonLevel = server.getLevel(GateService.DUNGEON);
        if (dungeonLevel == null) return;

        DungeonSavedData data = DungeonSavedData.get(dungeonLevel);
        DungeonSavedData.DungeonRecord rec = anchorBe.dungeonSlot() >= 0 ? data.record(anchorBe.dungeonSlot()) : null;
        if (rec == null || !rec.proving) return;

        if (rec.cleared) {
            SystemNotices.system(player, NoticeType.WARNING,
                    Component.literal("This Proving Gate has already closed.").withStyle(ChatFormatting.GRAY));
            return;
        }
        // Solo-only enforcement: party members cannot follow!
        UUID owner = rec.storyOwner != null ? rec.storyOwner : anchorBe.provingOwner();
        if (owner != null && !owner.equals(player.getUUID())) {
            SystemNotices.system(player, NoticeType.WARNING, Component.literal("SOLO TRIAL"),
                    Component.literal("The Proving Gate admits only the challenger whose name is on the roll.")
                            .withStyle(ChatFormatting.WHITE), null);
            return;
        }

        if (!rec.built) {
            ProvingShadeEntity shade = ProvingArenaBuilder.buildAndPopulate(dungeonLevel, rec.slot, rec.rank, player);
            if (shade != null) {
                SHADE_BY_SLOT.put(rec.slot, shade.getUUID());
                FloorBossController ctrl = FloorBossController.forArenaBoss(
                        dungeonLevel, "proving_" + rec.slot, ProvingArenaBuilder.trialChamberCenter(rec.slot),
                        13.5, ProvingRules.SHADE_BARS, shade);
                CONTROLLERS_BY_SLOT.put(rec.slot, ctrl);
                CONTROLLERS_BY_BOSS.put(shade.getUUID(), ctrl);
            }
            data.markBuilt(rec.slot);
        }

        GateService.saveReturnPoint(player);
        player.getPersistentData().putInt(GateService.ACTIVE_SLOT_KEY, rec.slot);
        Vec3 spawn = ProvingArenaBuilder.entranceSpawn(rec.slot);
        player.teleportTo(dungeonLevel, spawn.x, spawn.y, spawn.z, 0.0F, 0.0F);
        player.getPersistentData().putLong(GateService.COOLDOWN_KEY, dungeonLevel.getGameTime() + GateRules.PORTAL_COOLDOWN_TICKS);

        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.literal("THE PROVING GATE").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.literal("Solo Trial · Face your measure").withStyle(ChatFormatting.GRAY)));
    }

    /** Ticks active Proving Shade FloorBossControllers inside {@code projectzero:dungeon}. */
    public static void tickDungeon(ServerLevel dungeonLevel) {
        if (CONTROLLERS_BY_SLOT.isEmpty()) return;
        DungeonSavedData data = DungeonSavedData.get(dungeonLevel);
        for (int slot : new ArrayList<>(CONTROLLERS_BY_SLOT.keySet())) {
            FloorBossController ctrl = CONTROLLERS_BY_SLOT.get(slot);
            DungeonSavedData.DungeonRecord rec = data.record(slot);
            if (ctrl == null || rec == null || rec.cleared) {
                CONTROLLERS_BY_SLOT.remove(slot);
                continue;
            }
            BlockPos center = ProvingArenaBuilder.trialChamberCenter(slot);
            List<ServerPlayer> inChamber = new ArrayList<>();
            for (ServerPlayer sp : dungeonLevel.players()) {
                if (sp.blockPosition().distSqr(center) <= 22.0 * 22.0) {
                    inChamber.add(sp);
                }
            }
            ctrl.tick(dungeonLevel, inChamber);
            if (ctrl.isBossDefeated()) {
                CONTROLLERS_BY_SLOT.remove(slot);
                CONTROLLERS_BY_BOSS.remove(ctrl.bossId());
                SHADE_BY_SLOT.remove(slot);
                onShadeDefeated(dungeonLevel, data, rec, inChamber);
            }
        }
    }

    private static void onShadeDefeated(ServerLevel dungeonLevel, DungeonSavedData data,
                                        DungeonSavedData.DungeonRecord rec, List<ServerPlayer> inChamber) {
        data.markCleared(rec.slot);
        ProvingArenaBuilder.openExitPortal(dungeonLevel, rec.slot, rec.rank);

        // Close the town plaza white-edged rift
        ServerLevel originLevel = dungeonLevel.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, rec.originDim));
        if (originLevel != null) {
            for (int w = -1; w <= rec.size.portalWidth(); w++) {
                for (int h = 0; h <= rec.size.portalHeight(); h++) {
                    BlockPos p = rec.gateAnchor.offset(w, h, 0);
                    if (originLevel.getBlockState(p).is(ModBlocks.GATE_PORTAL.get())) {
                        originLevel.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
        }

        ServerPlayer challenger = rec.storyOwner != null
                ? dungeonLevel.getServer().getPlayerList().getPlayer(rec.storyOwner)
                : (inChamber.isEmpty() ? null : inChamber.get(0));
        if (challenger == null) return;

        PlayerJob pj = JobService.get(challenger);
        if (pj.hasJob() && !pj.hasAdvancedForm() && JobRegistry.advancedFormOf(pj.jobId()) != null) {
            SystemNotices.system(challenger, NoticeType.QUEST, Component.literal("TRIAL COMPLETE"),
                    Component.translatable("message.projectzero.proving.complete_1").withStyle(ChatFormatting.WHITE), null);
            SystemNotices.system(challenger, NoticeType.QUEST,
                    Component.translatable("message.projectzero.proving.complete_2").withStyle(ChatFormatting.AQUA));
            JobService.advance(challenger, "proving_gate");
        } else {
            // Already advanced (e.g. re-entered via /pz): grant an Awakening Shard instead.
            ItemStack shard = new ItemStack(ModItems.AWAKENING_SHARD.get());
            if (!challenger.getInventory().add(shard)) challenger.drop(shard, false);
            SystemNotices.system(challenger, NoticeType.ITEM, Component.literal("TRIAL COMPLETE"),
                    Component.literal("Already advanced — awarded an Awakening Shard.").withStyle(ChatFormatting.GOLD), null);
        }
    }
}
