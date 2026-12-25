package com.projectzero.client.map;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.client.hud.HudShapes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Mob heads for the world map, taken from each creature's own model, so every creature of the mod gets one without a
 * drawing of its own. A creature whose model has no head part shows as a plain dot.
 */
final class MapMobHeads {
    private MapMobHeads() {}

    /** A head, the texture it wears, and the box it fills in model units (16 to a block). */
    private record Head(ModelPart part, ResourceLocation texture, Vector3f middle, float size) {}

    private static final Map<Integer, Optional<Head>> HEADS = new HashMap<>();

    static void draw(GuiGraphics g, int type, float x, float y, float size, int color) {
        HudShapes.disc(g, x, y, size * 0.62F + 1.4F, 0xFF071321);
        HudShapes.disc(g, x, y, size * 0.62F + 0.7F, color);
        HudShapes.disc(g, x, y, size * 0.62F - 0.3F, 0xFF16283A);
        Head head = HEADS.computeIfAbsent(type, MapMobHeads::find).orElse(null);
        if (head == null) {
            HudShapes.disc(g, x, y, size * 0.3F, color);
            return;
        }
        g.flush();
        float scale = size * 0.78F / head.size;
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 60F);
        pose.scale(scale * 16F, scale * 16F, scale * 16F);
        // The face looks out of the map, turned a little to the side and seen from slightly above.
        pose.mulPose(new Quaternionf().rotationX(-0.30F).rotateY((float) Math.PI - 0.45F));
        pose.translate(-head.middle.x / 16F, -head.middle.y / 16F, -head.middle.z / 16F);
        boolean shown = head.part.visible;
        var was = head.part.storePose();
        head.part.visible = true;
        head.part.setPos(0F, 0F, 0F);
        head.part.setRotation(0F, 0F, 0F);
        Lighting.setupForEntityInInventory();
        head.part.render(pose, g.bufferSource().getBuffer(RenderType.entityCutoutNoCull(head.texture)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        g.flush();
        Lighting.setupFor3DItems();
        head.part.loadPose(was);
        head.part.visible = shown;
        pose.popPose();
    }

    static void clear() {
        HEADS.clear();
    }

    private static Optional<Head> find(int type) {
        Minecraft mc = Minecraft.getInstance();
        EntityType<?> kind = BuiltInRegistries.ENTITY_TYPE.byId(type);
        try {
            Entity creature = kind.create(mc.level);
            if (!(creature instanceof LivingEntity living)
                    || !(mc.getEntityRenderDispatcher().getRenderer(living) instanceof LivingEntityRenderer<?, ?> renderer)) {
                return Optional.empty();
            }
            ModelPart part = headOf(renderer.getModel());
            if (part == null) return Optional.empty();
            return Optional.ofNullable(measure(part, texture(renderer, living)));
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.debug("No map head for {}", kind, e);
            return Optional.empty();
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends LivingEntity> ResourceLocation texture(LivingEntityRenderer<T, ?> renderer, LivingEntity living) {
        return renderer.getTextureLocation((T) living);
    }

    private static ModelPart headOf(EntityModel<?> model) throws ReflectiveOperationException {
        if (model instanceof HierarchicalModel<?> tree) {
            var head = tree.getAnyDescendantWithName("head");
            if (head.isPresent()) return head.get();
        }
        if (model instanceof HeadedModel headed) return headed.getHead();
        if (model instanceof AgeableListModel<?>) {
            Method parts = AgeableListModel.class.getDeclaredMethod("headParts");
            parts.setAccessible(true);
            for (Object part : (Iterable<?>) parts.invoke(model)) return (ModelPart) part;
        }
        // Our own models keep their root under different names: look for a part called "head" below any of them.
        for (Class<?> c = model.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (var field : c.getDeclaredFields()) {
                if (field.getType() != ModelPart.class || Modifier.isStatic(field.getModifiers())) continue;
                field.setAccessible(true);
                if (!(field.get(model) instanceof ModelPart part)) continue;
                if (field.getName().equals("head")) return part;
                Optional<ModelPart> below = part.getAllParts().filter(p -> p.hasChild("head")).findFirst().map(p -> p.getChild("head"));
                if (below.isPresent()) return below.get();
            }
        }
        return null;
    }

    private static Head measure(ModelPart part, ResourceLocation texture) {
        Vector3f low = new Vector3f(Float.MAX_VALUE), high = new Vector3f(-Float.MAX_VALUE);
        var was = part.storePose();
        part.setPos(0F, 0F, 0F);
        part.setRotation(0F, 0F, 0F);
        part.visit(new PoseStack(), (pose, path, index, cube) -> {
            for (int corner = 0; corner < 8; corner++) {
                Vector3f v = new Vector3f((corner & 1) == 0 ? cube.minX : cube.maxX, (corner & 2) == 0 ? cube.minY : cube.maxY,
                        (corner & 4) == 0 ? cube.minZ : cube.maxZ).div(16F);
                pose.pose().transformPosition(v);
                low.min(v.mul(16F, new Vector3f()));
                high.max(v.mul(16F, new Vector3f()));
            }
        });
        part.loadPose(was);
        if (low.x > high.x) return null;
        float size = Math.max(4F, Math.max(high.x - low.x, high.y - low.y));
        return new Head(part, texture, low.add(high).mul(0.5F), size);
    }
}
