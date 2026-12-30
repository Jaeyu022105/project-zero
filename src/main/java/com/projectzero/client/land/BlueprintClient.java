package com.projectzero.client.land;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.ProjectZero;
import com.projectzero.client.SystemUi;
import com.projectzero.land.build.Blueprint;
import com.projectzero.land.build.Blueprints;
import com.projectzero.network.LandPackets;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The hologram of a held schematic (DESIGN-DOCUMENT §16e). It stands where you look until a right click pins it; then
 * the arrow keys and Page Up and Down move it block by block, Sneak and the wheel turn it, and a second right click
 * starts the work. Blocks in its way glow red. The server checks everything again.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BlueprintClient {
    private BlueprintClient() {}

    private static final Map<Blueprint.Key, Blueprint> SHAPES = new HashMap<>();
    private static final Map<Blueprint.Key, VertexBuffer> MESHES = new HashMap<>();
    private static final int REACH = 28;

    private static Blueprint.Key held;
    private static int facing;
    private static boolean pinned;
    /** Lowest corner of the hologram; null while it has nowhere to stand. */
    private static BlockPos origin;
    private static List<BlockPos> clashes = List.of();
    private static Component trouble;
    private static int age;

    public static void receive(Blueprint b) {
        if (SHAPES.size() > 48) forget();
        SHAPES.put(b.key, b);
    }

    private static void forget() {
        SHAPES.clear();
        MESHES.values().forEach(VertexBuffer::close);
        MESHES.clear();
    }

    private static Blueprint shape() { return held == null ? null : SHAPES.get(held.turned(facing)); }

    private static Blueprint.Key inHand(Minecraft mc) {
        if (mc.player == null || mc.player.isSpectator()) return null;
        ItemStack main = mc.player.getMainHandItem();
        Blueprint.Key k = Blueprints.key(main);
        return k != null ? k : main.isEmpty() ? Blueprints.key(mc.player.getOffhandItem()) : null;
    }

    // ---------------------------------------------------------------- following the player

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Blueprint.Key now = mc.level == null ? null : inHand(mc);
        if (now == null) {
            held = null;
            pinned = false;
            origin = null;
            return;
        }
        now = now.turned(0);
        if (!now.equals(held)) {
            held = now;
            pinned = false;
            origin = null;
            // its front looks at whoever unrolls it
            facing = mc.player.getDirection().getOpposite().get2DDataValue();
        }
        Blueprint b = shape();
        if (b == null) return;
        age++;
        if (!pinned) {
            BlockPos aim = aim(mc);
            origin = aim == null ? null : aim.offset(-b.sizeX / 2, 0, -b.sizeZ / 2);
        }
        if (origin != null && age % 5 == 0) check(mc, b);
    }

    private static BlockPos aim(Minecraft mc) {
        HitResult hit = mc.player.pick(REACH, 1F, false);
        if (hit instanceof BlockHitResult h && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos p = h.getBlockPos();
            // the floor takes the place of the ground's top block: down through plants and trees to the soil
            while (p.getY() > mc.level.getMinBuildHeight() && (mc.level.getBlockState(p).isAir() || com.projectzero.land.PlotSurvey.grown(mc.level.getBlockState(p)))) p = p.below();
            return p;
        }
        return null;
    }

    private static void check(Minecraft mc, Blueprint b) {
        clashes = b.clashes(mc.level, origin);
        var box = b.box(origin);
        BlockPos mid = box.getCenter();
        LandPackets.PlotView plot = LandClient.at(mid.getX(), mid.getY(), mid.getZ());
        trouble = null;
        if (plot != null && plot.kind() == 0 && plot.mine() == 1) {
            if (box.minX() < plot.x0() || box.maxX() > plot.x1() || box.minZ() < plot.z0() || box.maxZ() > plot.z1()) trouble = Component.translatable("land.projectzero.place.over_edge");
        } else if (plot != null && plot.mine() == 2) {
            trouble = Component.translatable("land.projectzero.place.theirs", "?");
        } else if (LandClient.touchesOthers(box.minX(), box.minZ(), box.maxX(), box.maxZ())) {
            trouble = Component.translatable("land.projectzero.place.not_bought");
        }
        if (trouble == null && !clashes.isEmpty()) trouble = Component.translatable("land.projectzero.place.blocked", clashes.size());
    }

    // ---------------------------------------------------------------- hands on it

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || held == null || event.getHand() != (Blueprints.key(mc.player.getMainHandItem()) != null
                ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND)) return;
        // someone to talk to, or a crate to open, comes first
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) return;
        if (mc.hitResult instanceof BlockHitResult h && mc.level.getBlockState(h.getBlockPos()).is(com.projectzero.registry.ModBlocks.BUILDERS_CRATE.get())) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (origin == null) return;
        if (mc.player.isShiftKeyDown()) {
            pinned = false;
            mc.player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.7F, 0.8F);
        } else if (!pinned) {
            pinned = true;
            mc.player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.7F, 1.2F);
        } else {
            ModNetwork.sendToServer(new LandPackets.Place(origin, facing));
        }
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (held == null || mc.screen != null || !mc.player.isShiftKeyDown() || event.getDeltaY() == 0) return;
        event.setCanceled(true);
        Blueprint old = shape();
        facing = Math.floorMod(facing + (event.getDeltaY() > 0 ? 1 : -1), 4);
        Blueprint b = shape();
        // turned about its middle
        if (old != null && b != null && origin != null && pinned) {
            origin = origin.offset((old.sizeX - b.sizeX) / 2, 0, (old.sizeZ - b.sizeZ) / 2);
            check(mc, b);
        }
        mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.25F, 1.4F);
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (held == null || origin == null || mc.screen != null || event.getAction() == GLFW.GLFW_RELEASE) return;
        Direction ahead = mc.player.getDirection();
        BlockPos by = switch (event.getKey()) {
            case GLFW.GLFW_KEY_UP -> BlockPos.ZERO.relative(ahead);
            case GLFW.GLFW_KEY_DOWN -> BlockPos.ZERO.relative(ahead.getOpposite());
            case GLFW.GLFW_KEY_LEFT -> BlockPos.ZERO.relative(ahead.getCounterClockWise());
            case GLFW.GLFW_KEY_RIGHT -> BlockPos.ZERO.relative(ahead.getClockWise());
            case GLFW.GLFW_KEY_PAGE_UP -> BlockPos.ZERO.above();
            case GLFW.GLFW_KEY_PAGE_DOWN -> BlockPos.ZERO.below();
            default -> null;
        };
        if (by == null) return;
        BlockPos to = origin.offset(by);
        if (!to.closerThan(mc.player.blockPosition(), 48)) return;
        pinned = true;
        origin = to;
        Blueprint b = shape();
        if (b != null) check(mc, b);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        held = null;
        origin = null;
        forget();
    }

    // ---------------------------------------------------------------- drawing

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || origin == null) return;
        Blueprint b = shape();
        if (b == null) return;
        VertexBuffer mesh = MESHES.computeIfAbsent(b.key, k -> bake(mc, b));
        Vec3 cam = event.getCamera().getPosition();
        double dx = origin.getX() - cam.x, dy = origin.getY() - cam.y, dz = origin.getZ() - cam.z;
        boolean fits = trouble == null;
        RenderType type = RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS);
        type.setupRenderState();
        float pulse = 0.62F + 0.06F * (float) Math.sin((age + mc.getTimer().getGameTimeDeltaPartialTick(false)) * 0.12);
        if (fits) RenderSystem.setShaderColor(0.62F, 0.92F, 1F, pulse);
        else RenderSystem.setShaderColor(1F, 0.62F, 0.55F, pulse);
        Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrix()).translate((float) dx, (float) dy, (float) dz);
        mesh.bind();
        mesh.drawWithShader(view, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
        VertexBuffer.unbind();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        type.clearRenderState();

        PoseStack pose = new PoseStack();
        pose.translate(dx, dy, dz);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        LevelRenderer.renderLineBox(pose, lines, 0, 0, 0, b.sizeX, b.sizeY, b.sizeZ, fits ? .4F : 1F, fits ? .9F : .35F, fits ? 1F : .3F, pinned ? 1F : .5F);
        int n = 0;
        for (BlockPos c : clashes) {
            if (++n > 400) break;
            LevelRenderer.renderLineBox(pose, lines, c.getX() + .02, c.getY() + .02, c.getZ() + .02, c.getX() + .98, c.getY() + .98, c.getZ() + .98, 1F, .15F, .1F, 1F);
        }
        // where the door opens
        LevelRenderer.renderLineBox(pose, lines, b.door.getX() + .2, b.door.getY(), b.door.getZ() + .2, b.door.getX() + .8, b.door.getY() + .1, b.door.getZ() + .8, 1F, .85F, .3F, 1F);
        buffers.endBatch(RenderType.lines());
    }

    private static VertexBuffer bake(Minecraft mc, Blueprint b) {
        VertexBuffer out = new VertexBuffer(VertexBuffer.Usage.STATIC);
        try (ByteBufferBuilder bytes = new ByteBufferBuilder(1 << 20)) {
            BufferBuilder buf = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
            PoseStack pose = new PoseStack();
            RandomSource random = RandomSource.create();
            for (int y = 0; y < b.sizeY; y++) {
                for (int z = 0; z < b.sizeZ; z++) {
                    for (int x = 0; x < b.sizeX; x++) {
                        BlockState s = stand(b.at(x, y, z));
                        if (s == null) continue;
                        var model = mc.getBlockRenderer().getBlockModel(s);
                        int tint = mc.getBlockColors().getColor(s, null, null, 0);
                        pose.pushPose();
                        pose.translate(x, y, z);
                        for (int side = 0; side < 7; side++) {
                            Direction d = side == 6 ? null : Direction.from3DDataValue(side);
                            if (d != null) {
                                BlockState next = b.at(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ());
                                if (next != null && next.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) continue;
                            }
                            random.setSeed(42);
                            for (BakedQuad q : model.getQuads(s, d, random)) {
                                float shade = q.getDirection().getAxis() == Direction.Axis.X ? .7F : q.getDirection().getAxis() == Direction.Axis.Z ? .85F : 1F;
                                boolean t = q.isTinted() && tint != -1;
                                buf.putBulkData(pose.last(), q, shade * (t ? (tint >> 16 & 255) / 255F : 1), shade * (t ? (tint >> 8 & 255) / 255F : 1),
                                        shade * (t ? (tint & 255) / 255F : 1), 1F, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                            }
                        }
                        pose.popPose();
                    }
                }
            }
            MeshData data = buf.build();
            if (data != null) {
                out.bind();
                out.upload(data);
                VertexBuffer.unbind();
            }
        }
        return out;
    }

    /** Beds, chests and banners have no block model of their own: something of their size stands in for them. */
    private static BlockState stand(BlockState s) {
        if (s == null || s.getRenderShape() == RenderShape.MODEL) return s;
        if (s.is(net.minecraft.tags.BlockTags.BEDS)) return Blocks.RED_CARPET.defaultBlockState();
        if (s.getBlock() instanceof net.minecraft.world.level.block.AbstractChestBlock<?>) return Blocks.BARREL.defaultBlockState();
        return null;
    }

    /** What to press, over the hotbar; hung into the game's own overlay by {@link LandClient}. */
    public static void renderHint(GuiGraphics g, net.minecraft.client.DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (held == null || mc.options.hideGui || mc.screen != null) return;
        Component state = shape() == null ? Component.translatable("land.projectzero.hint.wait") : origin == null ? Component.translatable("land.projectzero.hint.aim")
                : trouble != null ? trouble : Component.translatable("land.projectzero.hint.fits");
        Component keys = Component.translatable(pinned ? "land.projectzero.hint.pinned" : "land.projectzero.hint.free");
        int w = Math.max(mc.font.width(state), mc.font.width(keys)) + 20, x = (g.guiWidth() - w) / 2, y = g.guiHeight() - 98;
        g.fill(x, y, x + w, y + 26, SystemUi.PANEL);
        g.renderOutline(x, y, w, 26, SystemUi.BORDER_DIM);
        g.drawCenteredString(mc.font, state, x + w / 2, y + 4, trouble == null && origin != null ? SystemUi.GOOD : SystemUi.DANGER);
        g.drawCenteredString(mc.font, keys, x + w / 2, y + 15, SystemUi.MUTED);
    }
}
