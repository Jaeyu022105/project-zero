package com.projectzero.client.life;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The parts of a model that {@link CreatureLife} moves, found by the names the generators in {@code tools/mobs} give
 * them, so any model works without a list of its own. Built once per baked model.
 */
final class CreatureRig {
    private static final String[] CHESTS = {"chest", "torso", "body"}, CORES = {"torso", "body", "chest"},
            NECKS = {"neck", "neck0", "neck1"};

    /** Eyelids ({@code blink0..N}): hinged at the top edge of the eye, shut at full height. */
    final List<ModelPart> lids = new ArrayList<>();
    /** What swells with a breath, and what leans when the weight shifts. */
    final @Nullable ModelPart chest, core;
    final @Nullable ModelPart neck, head, jaw;
    /** Neck and head when they hang from the chest: they are scaled back so only the ribs swell. */
    final List<ModelPart> onChest = new ArrayList<>();
    final boolean fourLegged, bird;

    CreatureRig(ModelPart root) {
        Map<String, ModelPart> parts = new HashMap<>();
        Set<String> seen = new HashSet<>();
        root.visit(new PoseStack(), (at, path, index, cube) -> {
            if (index != 0) return;
            StringBuilder upTo = new StringBuilder();
            ModelPart p = root;
            for (String name : path.split("/")) {
                if (name.isEmpty()) continue;
                p = p.getChild(name);
                upTo.append('/').append(name);
                if (!seen.add(upTo.toString())) continue;
                parts.putIfAbsent(name, p);
                if (name.matches("blink\\d+")) lids.add(p);
            }
        });
        chest = first(parts, CHESTS);
        core = first(parts, CORES);
        neck = first(parts, NECKS);
        head = parts.get("head");
        jaw = parts.get("jaw");
        if (chest != null) for (String n : new String[]{"neck", "neck0", "neck1", "head"}) if (chest.hasChild(n)) onChest.add(chest.getChild(n));
        fourLegged = parts.containsKey("leg_fl") || parts.containsKey("left_front_leg");
        bird = !fourLegged && parts.containsKey("wing_l") && parts.containsKey("leg_l") && !parts.containsKey("finger_l0");
    }

    private static @Nullable ModelPart first(Map<String, ModelPart> parts, String... names) {
        for (String n : names) if (parts.containsKey(n)) return parts.get(n);
        return null;
    }
}
