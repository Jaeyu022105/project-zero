package com.projectzero.guilds;

import com.projectzero.ProjectZero;
import com.projectzero.association.building.AssociationSiteData;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Forge bus events for player and NPC guilds (§23d):
 * reload listeners, commands, login sync, nameplate & chat tags, guild chat prefix toggle,
 * guild chest break protection, and spawning NPC guild members in Association lounges.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GuildEvents {
    private GuildEvents() {}

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new GuildPerkRegistry());
        event.addListener(new NpcGuildRegistry());
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        GuildCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        GuildService.clearRuntimeState();
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        GuildService.copyPlayerData(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            GuildData g = GuildService.guildOf(sp);
            if (g != null && sp.getServer() != null) {
                GuildData.Member m = g.member(sp.getUUID());
                if (m != null && !m.name().equals(sp.getGameProfile().getName())) {
                    g.members().put(sp.getUUID(), new GuildData.Member(m.id(), sp.getGameProfile().getName(), m.rank(), m.joinedAt()));
                    GuildSavedData.get(sp.getServer()).setDirty();
                }
                GuildService.attuneMemberToHallWaypoint(sp.getServer(), g, sp);
            }
            sp.refreshDisplayName();
            sp.refreshTabListName();
            GuildService.sync(sp);
        }
    }

    @SubscribeEvent
    public static void onNameFormat(PlayerEvent.NameFormat event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            GuildData g = GuildService.guildOf(sp);
            if (g != null) {
                event.setDisplayname(Component.literal("[" + g.tag() + "] ").withStyle(ChatFormatting.GOLD)
                        .append(event.getDisplayname()));
            }
        }
    }

    @SubscribeEvent
    public static void onTabListName(PlayerEvent.TabListNameFormat event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            GuildData g = GuildService.guildOf(sp);
            if (g != null) {
                Component base = event.getDisplayName() != null ? event.getDisplayName() : sp.getName();
                event.setDisplayName(Component.literal("[" + g.tag() + "] ").withStyle(ChatFormatting.GOLD).append(base));
            }
        }
    }

    @SubscribeEvent
    public static void onServerChat(ServerChatEvent event) {
        ServerPlayer sp = event.getPlayer();
        GuildData g = GuildService.guildOf(sp);
        if (g == null) return;
        String raw = event.getRawText();
        if (GuildService.isGuildChatMode(sp)) {
            if (raw.startsWith("!") && raw.length() > 1) {
                // Escape prefix '!' sends to global chat while guild chat toggle is active.
                event.setMessage(Component.literal(raw.substring(1)));
                return;
            }
            event.setCanceled(true);
            GuildService.sendGuildChat(sp, raw);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer sp)) return;
        if (sp.getAbilities().instabuild) return;
        if (!event.getState().is(ModBlocks.GUILD_CHEST.get())) return;
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof GuildChestBlockEntity be && be.guildId() != null) {
            GuildData g = GuildService.guildOf(sp);
            boolean allowed = g != null && g.id().equals(be.guildId())
                    && g.member(sp.getUUID()) != null
                    && (g.member(sp.getUUID()).rank() == GuildRank.GUILD_MASTER
                        || g.member(sp.getUUID()).rank() == GuildRank.VICE_MASTER);
            if (!allowed) {
                event.setCanceled(true);
                sp.sendSystemMessage(Component.literal("[Guild] Only the Guild Master or Vice-Master can break this Guild Chest.")
                        .withStyle(ChatFormatting.RED));
            }
        }
    }

    /**
     * Periodically ensures each discovered Hunter Association lounge hosts visiting NPC guild members
     * (Lantern Wardens, Ironvow Company, Ashen Hand) so players can meet them via dialogue (§23d).
     */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        var server = event.getServer();
        long tick = server.overworld().getGameTime();
        if (tick % 200L != 40L) return;

        // Prune expired gate claims every 10 seconds and process pending NPC guild applications (§26b).
        GuildService.tickPendingApplications(server, tick);
        GuildSavedData data = GuildSavedData.get(server);
        boolean pruned = false;
        for (GuildData g : data.allGuilds()) {
            if (g.pruneExpiredClaims(tick)) pruned = true;
        }
        if (pruned) {
            data.setDirty();
            GuildService.broadcastPublicClaims(server);
        }

        // Populate NPC guild visitors inside loaded Association halls.
        if (tick % 600L != 40L) return;
        List<NpcGuildDefinition> npcGuilds = NpcGuildRegistry.list();
        if (npcGuilds.isEmpty()) return;

        ServerLevel overworld = server.overworld();
        AssociationSiteData sites = AssociationSiteData.get(overworld);
        for (BlockPos site : sites.sites()) {
            if (!overworld.isLoaded(site)) continue;
            AABB box = new AABB(site).inflate(20.0, 10.0, 20.0);
            List<NpcGuildMemberEntity> existing = overworld.getEntitiesOfClass(NpcGuildMemberEntity.class, box);
            if (existing.size() >= 2) continue;

            for (int i = existing.size(); i < 2; i++) {
                NpcGuildDefinition def = npcGuilds.get(Math.floorMod(site.hashCode() + i, npcGuilds.size()));
                String mName = def.memberNames().isEmpty()
                        ? def.masterNpc()
                        : def.memberNames().get(Math.floorMod(site.getX() + i, def.memberNames().size()));
                // Keep Vesk Marrow reserved for Act III's scripted spawn so there aren't duplicates.
                if ("Vesk Marrow".equals(mName) && def.memberNames().size() > 1) {
                    mName = def.memberNames().get(1);
                }
                NpcGuildMemberEntity npc = ModEntities.NPC_GUILD_MEMBER.get().create(overworld);
                if (npc != null) {
                    npc.moveTo(site.getX() + 0.5 + (i == 0 ? -3.0 : 3.0), site.getY() + 1.0, site.getZ() + 2.5, 180.0F, 0.0F);
                    npc.configure(def.id(), mName, i + Math.abs(def.id().hashCode()), null);
                    overworld.addFreshEntity(npc);
                }
            }
        }
    }
}
