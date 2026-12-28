package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Makes structure templates safe to read from several threads. Each of the game's templates remembers its blocks by kind
 * in a plain HashMap that it fills while it is read, and world generation and the far view's workers
 * ({@code farview.FarBuilds}) read the same templates at once: villages then failed with a
 * ConcurrentModificationException. Every template gets a concurrent map before anybody else can see it.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SharedTemplates {
    private SharedTemplates() {}

    /** Before the levels are made, so before the first template is loaded. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        try {
            StructureTemplateManager manager = event.getServer().getStructureManager();
            Map<ResourceLocation, Optional<StructureTemplate>> old =
                    ObfuscationReflectionHelper.getPrivateValue(StructureTemplateManager.class, manager, "structureRepository");
            Repository safe = new Repository();
            old.forEach(safe::put);
            ObfuscationReflectionHelper.setPrivateValue(StructureTemplateManager.class, manager, safe, "structureRepository");
        } catch (RuntimeException e) {
            ProjectZero.LOGGER.warn("Structure templates stay as the game has them: some far away villages may be missing", e);
        }
    }

    private static Optional<StructureTemplate> prepare(Optional<StructureTemplate> template) {
        template.ifPresent(t -> {
            List<StructureTemplate.Palette> palettes = ObfuscationReflectionHelper.getPrivateValue(StructureTemplate.class, t, "palettes");
            for (StructureTemplate.Palette p : palettes) {
                ObfuscationReflectionHelper.setPrivateValue(StructureTemplate.Palette.class, p, new ConcurrentHashMap<>(), "cache");
            }
        });
        return template;
    }

    /** The manager's own store of templates; it only ever adds with these two. */
    private static final class Repository extends ConcurrentHashMap<ResourceLocation, Optional<StructureTemplate>> {
        @Override
        public Optional<StructureTemplate> put(ResourceLocation id, Optional<StructureTemplate> template) {
            return super.put(id, prepare(template));
        }

        @Override
        public Optional<StructureTemplate> computeIfAbsent(ResourceLocation id, Function<? super ResourceLocation, ? extends Optional<StructureTemplate>> load) {
            return super.computeIfAbsent(id, k -> prepare(load.apply(k)));
        }
    }
}
