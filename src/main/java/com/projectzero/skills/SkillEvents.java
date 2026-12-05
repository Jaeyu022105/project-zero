package com.projectzero.skills;

import com.projectzero.ProjectZero;
import com.projectzero.jobs.JobService;
import com.projectzero.jobs.PlayerJob;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.PlayerLevelUpEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server-side Forge bus events for skills and mana. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SkillEvents {
    private SkillEvents() {}

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(SkillRegistry.INSTANCE);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        SkillCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player instanceof ServerPlayer sp) {
            SkillService.tickPlayer(sp);
        }
    }

    @SubscribeEvent
    public static void onLevelUp(PlayerLevelUpEvent event) {
        SkillService.grantBasicSkillsForLevel(event.getPlayer(), event.getNewLevel(), true);
        SkillService.awardSkillPointsForLevel(event.getPlayer(), event.getNewLevel(), true);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            int lvl = LevelingService.get(sp).level();
            SkillService.grantBasicSkillsForLevel(sp, lvl, false);
            SkillService.awardSkillPointsForLevel(sp, lvl, false);
            PlayerJob job = JobService.get(sp);
            if (job.hasJob()) {
                SkillService.grantJobSkills(sp, job.jobId(), job.jobLevel(), false);
            }
            SkillService.sync(sp);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        SkillService.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            if (!event.isEndConquered()) {
                SkillService.setMana(sp, SkillService.maxMana(sp));
            } else {
                SkillService.sync(sp);
            }
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            SkillService.sync(sp);
        }
    }
}
