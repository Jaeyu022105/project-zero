package com.projectzero.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientSkillVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Player animation hooks: whole-body lean (skill poses and sprinting), first-person item motion for
 * skills and blade swings, and the faint swipe trail on sword swings.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class PlayerAnimEvents {
    private PlayerAnimEvents() {}

    private static final float SPRINT_LEAN = 9F;
    private static final Map<Player, float[]> LEAN = new WeakHashMap<>();

    /**
     * Swaps each player renderer's model and armor models for versions with matching elbows and knees.
     */
    public static void install(PlayerRenderer renderer, EntityModelSet models, boolean slim) {
        try {
            for (Field f : LivingEntityRenderer.class.getDeclaredFields()) {
                if (EntityModel.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    f.set(renderer, new AnimatedPlayerModel(models.bakeLayer(slim ? Joints.PLAYER_SLIM : Joints.PLAYER), slim));
                } else if (java.util.List.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    for (Object layer : (java.util.List<?>) f.get(renderer)) {
                        if (layer instanceof net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<?, ?, ?>) {
                            jointArmor(layer, models);
                        }
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Player animations off: could not install model", e);
        }
    }

    /** The armor layer holds its inner model first, then the outer one. */
    private static void jointArmor(Object layer, EntityModelSet models) throws ReflectiveOperationException {
        int n = 0;
        for (Field f : net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer.class.getDeclaredFields()) {
            if (!net.minecraft.client.model.HumanoidModel.class.isAssignableFrom(f.getType())) continue;
            f.setAccessible(true);
            f.set(layer, new JointedArmorModel(models.bakeLayer(n++ == 0 ? Joints.ARMOR_INNER : Joints.ARMOR_OUTER)));
            if (n == 2) return;
        }
    }

    /** Place accessory gauntlets beneath vanilla armor so they do not draw across the hand or sleeve. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static boolean addLayerBeforeArmor(PlayerRenderer renderer,
            net.minecraft.client.renderer.entity.layers.RenderLayer layer) {
        try {
            for (Field f : LivingEntityRenderer.class.getDeclaredFields()) {
                if (!java.util.List.class.isAssignableFrom(f.getType())) continue;
                f.setAccessible(true);
                java.util.List layers = (java.util.List) f.get(renderer);
                for (int i = 0; i < layers.size(); i++) {
                    if (layers.get(i) instanceof net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<?, ?, ?>) {
                        layers.add(i, layer);
                        return true;
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Could not place gauntlet layer under armor", e);
        }
        return false;
    }

    // ---- whole-body lean ----

    /** Lowest priority so we only push when the render really happens (Post pops). */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (event.isCanceled() || !(event.getEntity() instanceof AbstractClientPlayer p)) return;
        float partial = event.getPartialTick();
        float[] cur = LEAN.computeIfAbsent(p, k -> new float[1]);
        float target = p.isSprinting() && p.onGround() && !p.isSwimming() ? SPRINT_LEAN : 0F;
        cur[0] += (target - cur[0]) * 0.12F;
        MoveState ms = MoveState.of(p);
        // Forward flight leans in; backward flight leans away and sideways flight banks.
        float forward = ms.flyForward(partial), side = ms.flyStrafe(partial);
        float flyLean = ms.fly(partial) * ms.flySpeed(partial) * (Math.max(0F, forward) * 22F - Math.max(0F, -forward) * 12F);
        float lean = cur[0] + AnimatedPlayerModel.animLean(p, partial) + flyLean;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        if (Math.abs(lean) > 0.05F || Math.abs(side * ms.fly(partial)) > 0.02F) {
            float yaw = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(lean));
            pose.mulPose(Axis.ZP.rotationDegrees(-side * ms.fly(partial) * ms.flySpeed(partial) * 14F));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
        }
        applySoulsBodyMotion(p, pose, partial);
        float land = MoveState.of(p).land(partial) * MoveState.of(p).landPower;
        if (land > 0.01F) pose.scale(1F + land * 0.05F, 1F - land * 0.09F, 1F + land * 0.05F);
    }

    /** Last horizontal roll direction per player, so the tumble keeps its axis when movement stalls. */
    private static final Map<Player, float[]> ROLL_DIR = new WeakHashMap<>();

    /**
     * Whole-body motion the limb poses can't do (§26a): HEAVY_SPIN turns the body once round between its
     * wind-up and the end of the active frames, and DODGE_ROLL tumbles the body forward round the hips in
     * the direction you are moving (position delta, so it works for other players too).
     */
    private static void applySoulsBodyMotion(AbstractClientPlayer p, PoseStack pose, float partial) {
        ClientSkillVisuals.Visual v = ClientSkillVisuals.find(p.getId(), ClientSkillVisuals.Kind.ANIM);
        if (v == null) return;
        PlayerAnim anim = PlayerAnim.byId(v.rgb);
        float t = v.progress(partial);
        if (PoseTiming.isSpin(anim)) {
            // Right to left round the front, the way the blade travels, over the ticks that hit.
            float turn = PoseTiming.frame(v, partial).spin;
            if (turn != 0F) pose.mulPose(Axis.YP.rotationDegrees(turn));
        } else if (anim == PlayerAnim.DODGE_ROLL) {
            float[] dir = ROLL_DIR.computeIfAbsent(p, k -> new float[2]);
            double dx = p.getX() - p.xo, dz = p.getZ() - p.zo;
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len > 0.02) {
                dir[0] = (float) (dx / len);
                dir[1] = (float) (dz / len);
            } else if (dir[0] == 0F && dir[1] == 0F) {
                float yaw = p.getYRot() * Mth.DEG_TO_RAD;
                dir[0] = -Mth.sin(yaw);
                dir[1] = Mth.cos(yaw);
            }
            float f = smoothStep(Mth.clamp((t - 0.06F) / 0.80F, 0F, 1F));
            if (f <= 0F || f >= 1F) return;
            float angle = Mth.TWO_PI * f;
            float hip = 0.56F;
            // Head toward the move direction: the axis is up x dir. Sinks a little so the ball meets the ground.
            pose.translate(0.0, hip - 0.30F * Mth.sin(angle * 0.5F), 0.0);
            pose.mulPose(new org.joml.Quaternionf().fromAxisAngleRad(dir[1], 0F, -dir[0], angle));
            pose.translate(0.0, -hip, 0.0);
        } else {
            ROLL_DIR.remove(p);
        }
    }

    private static float smoothStep(float x) {
        return x * x * (3F - 2F * x);
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (event.getEntity() instanceof AbstractClientPlayer) event.getPoseStack().popPose();
    }

    // ---- first person ----

    private static long frame;
    private static long snapFrame = -1;
    private static final org.joml.Matrix4f SNAP_POSE = new org.joml.Matrix4f();
    private static final org.joml.Matrix3f SNAP_NORMAL = new org.joml.Matrix3f();

    @SubscribeEvent
    public static void onRenderLevel(net.minecraftforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY) frame++;
    }

    /**
     * Every first-person frame: both hands move with your body (stride, sprint pump, jump, landing,
     * crouch, breathing, turn sway). The main hand also plays skill and blade-swing motion.
     * Hands are rendered by vanilla right after this event without their own push, so we snapshot
     * the pose on the first hand and restore it for the second, keeping the two hands independent.
     */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        PoseStack pose = event.getPoseStack();
        if (snapFrame == frame) {
            pose.last().pose().set(SNAP_POSE);
            pose.last().normal().set(SNAP_NORMAL);
        } else {
            SNAP_POSE.set(pose.last().pose());
            SNAP_NORMAL.set(pose.last().normal());
            snapFrame = frame;
        }
        float partial = event.getPartialTick();
        boolean mainHand = event.getHand() == InteractionHand.MAIN_HAND;
        HumanoidArm arm = mainHand ? player.getMainArm() : player.getMainArm().getOpposite();
        float i = arm == HumanoidArm.RIGHT ? 1F : -1F;
        if (!player.isUsingItem()) locomotion(pose, player, partial, i, mainHand);

        ItemStack stack = event.getItemStack();
        ClientSkillVisuals.Visual v = ClientSkillVisuals.find(player.getId(), ClientSkillVisuals.Kind.ANIM);
        boolean weaponAnimation = MeleeAttackClient.isWeaponAnimation(v);
        PlayerAnim activeAnim = v == null ? null : PlayerAnim.byId(v.rgb);
        // A gesture (§48): empty hands make it themselves, a held item only goes along with it.
        var doing = com.projectzero.client.manners.FirstPersonManners.doing(player, player.tickCount + partial);
        if (doing != null && (activeAnim != null || player.swinging || player.isUsingItem())) {
            com.projectzero.client.manners.PlayerManners.drop(player);
            doing = null;
        }
        if (doing != null && !player.isInvisible()) {
            float age = player.tickCount + partial, w = doing.weight(age);
            float[] to = com.projectzero.client.manners.FirstPersonManners.fist(doing.gesture, arm == HumanoidArm.RIGHT, doing.elapsed(age));
            if (to != null && stack.isEmpty()) {
                event.setCanceled(true);
                drawFist(pose, event.getMultiBufferSource(), event.getPackedLight(), player, arm,
                        lerp6(mainHand ? FIST_REST : FIST_AWAY, to, w));
                return;
            }
            if (to != null) pose.translate(i * (to[0] - FIST_REST[0]) * 0.45F * w, (to[1] - FIST_REST[1]) * 0.6F * w, 0F);
        }
        boolean interacting = activeAnim == PlayerAnim.INTERACT || activeAnim == PlayerAnim.INTERACT_BLOCK
                || activeAnim == PlayerAnim.INTERACT_ENTITY;
        if (mainHand && interacting && stack.isEmpty()) {
            event.setCanceled(true);
            PoseTiming.Frame hand = PoseTiming.frame(v, partial);
            float w = hand.arms;
            float[] fp = hand.key.fp();
            pose.pushPose();
            pose.translate(i * 0.56F + i * fp[0] * w, -0.52F + fp[1] * w, -0.72F + fp[2] * w);
            pose.mulPose(Axis.YP.rotationDegrees(i * fp[4] * w));
            pose.mulPose(Axis.ZP.rotationDegrees(i * fp[5] * w));
            pose.mulPose(Axis.XP.rotationDegrees(fp[3] * w));
            renderGripArm(pose, event.getMultiBufferSource(), event.getPackedLight(), player, arm, i);
            pose.popPose();
            return;
        }
        // The free gauntlet striking beside a held weapon: the off fist comes up from out of view.
        if (!mainHand && stack.isEmpty() && !player.getMainHandItem().isEmpty() && !player.isInvisible()
                && activeAnim != null && activeAnim.isGauntletStrike() && activeAnim != PlayerAnim.GAUNTLET_POMMEL) {
            event.setCanceled(true);
            PoseTiming.Frame hand = PoseTiming.frame(v, partial);
            int strike = activeAnim == PlayerAnim.GAUNTLET_CROSS ? 1 : activeAnim == PlayerAnim.GAUNTLET_HOOK ? 2 : FOREARM_RAM;
            drawFist(pose, event.getMultiBufferSource(), event.getPackedLight(), player, arm,
                    strikePose(FIST_AWAY, strike, activeAnim, hand));
            return;
        }
        // Bare-handed strikes that aren't part of the boxing chain. Two-handed ones bring both arms in.
        boolean boxing = activeAnim != null && activeAnim.isBoxing();
        boolean bareStrike = stack.isEmpty() && player.getMainHandItem().isEmpty() && !boxing && !player.isInvisible()
                && (weaponAnimation || activeAnim == PlayerAnim.PUNCH || BOTH_ARMS.contains(activeAnim));
        if (bareStrike && (mainHand || BOTH_ARMS.contains(activeAnim))) {
            event.setCanceled(true);
            PoseTiming.Frame hand = PoseTiming.frame(v, partial);
            float w = hand.arms;
            float[] fp = hand.key.fp();
            pose.pushPose();
            pose.translate(i * (0.56F + fp[0] * w), -0.52F + fp[1] * w, -0.72F + fp[2] * w);
            pose.mulPose(Axis.YP.rotationDegrees(i * fp[4] * w));
            pose.mulPose(Axis.ZP.rotationDegrees(i * fp[5] * w));
            pose.mulPose(Axis.XP.rotationDegrees(fp[3] * w));
            renderGripArm(pose, event.getMultiBufferSource(), event.getPackedLight(), player, arm, i);
            pose.popPose();
            return;
        }
        // Bare hands box: both fists come up into a guard and throw jab, cross, hook, uppercut.
        if (stack.isEmpty() && player.getMainHandItem().isEmpty() && !player.isUsingItem() && !player.isInvisible()
                && !interacting && (boxing || !bareStrike)
                && (mainHand || boxing || MoveState.of(player).boxing(partial) > 0.01F || player.getAttackAnim(partial) > 0F)) {
            event.setCanceled(true);
            float dip = mainHand ? event.getEquipProgress() : 0F;
            renderFist(pose, event.getMultiBufferSource(), event.getPackedLight(), player, arm, mainHand, partial, dip);
            if (mainHand) BladeTrail.renderHand(event.getMultiBufferSource());
            return;
        }
        // Double daggers: the second blade moves on its own track.
        if (!mainHand && activeAnim != null && activeAnim.isTwin() && !stack.isEmpty() && !player.isInvisible()) {
            PoseTiming.Frame hand = PoseTiming.frame(v, partial);
            if (hand.offHand != null) {
                event.setCanceled(true);
                pose.pushPose();
                pose.translate(i * 0.56F, -0.52F, -0.72F);
                strikeTransform(pose, hand.offHand, hand.arms, i);
                renderGripArm(pose, event.getMultiBufferSource(), event.getPackedLight(), player, arm, i);
                mc.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, stack,
                        i > 0 ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                        i < 0, pose, event.getMultiBufferSource(), event.getPackedLight());
                if (AnimatedPlayerModel.isBlade(stack)) BladeTrail.recordHand(pose, player, stack, i < 0, true);
                pose.popPose();
                return;
            }
        }
        if (!mainHand) return;
        // Vanilla keeps: using items (bows, shields, food), maps.
        if ((stack.isEmpty() && !weaponAnimation) || player.isUsingItem() || player.isInvisible()
                || stack.getItem() instanceof net.minecraft.world.item.MapItem) {
            BladeTrail.renderHand(event.getMultiBufferSource());   // let any tail or motes finish
            return;
        }
        PlayerPoses.Key[] keys = null;
        PoseTiming.Frame hand = null;
        float t = 0F;
        float swing = event.getSwingProgress();
        if (v != null) {
            keys = PlayerPoses.keys(PlayerAnim.byId(v.rgb));
            hand = PoseTiming.frame(v, partial);
            t = hand.poseTime;
        } else if (swing > 0F) {
            // Each item family swings its own way (see PlayerPoses.forHeld).
            boolean logChop = Minecraft.getInstance().gameMode != null && Minecraft.getInstance().gameMode.isDestroying()
                    && Minecraft.getInstance().hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                    && Minecraft.getInstance().level != null
                    && Minecraft.getInstance().level.getBlockState(hit.getBlockPos()).is(net.minecraft.tags.BlockTags.LOGS);
            keys = PlayerPoses.forHeld(stack, MoveState.of(player).combo, logChop, player.isSprinting());
            t = swing;
        }
        event.setCanceled(true);
        pose.pushPose();
        if (keys == null) {
            // At rest: vanilla's held-item spot (with the equip dip when you switch items).
            float sq = Mth.sqrt(swing);
            pose.translate(i * -0.4F * Mth.sin(sq * Mth.PI), 0.2F * Mth.sin(sq * Mth.TWO_PI), -0.2F * Mth.sin(swing * Mth.PI));
            pose.translate(i * 0.56F, -0.52F + event.getEquipProgress() * -0.6F, -0.72F);
            float f = Mth.sin(swing * swing * Mth.PI), f1 = Mth.sin(sq * Mth.PI);
            pose.mulPose(Axis.YP.rotationDegrees(i * (45F + f * -20F)));
            pose.mulPose(Axis.ZP.rotationDegrees(i * f1 * -20F));
            pose.mulPose(Axis.XP.rotationDegrees(f1 * -80F));
            pose.mulPose(Axis.YP.rotationDegrees(i * -45F));
        } else {
            // Our swing. The cooldown dip (equip progress) is ignored so spam-slashing never sinks the blade.
            float w = hand != null ? hand.arms : PlayerPoses.weight(t, keys);
            float[] fp = (hand != null ? hand.key : PlayerPoses.sample(keys, t)).fp();
            pose.translate(i * 0.56F, -0.52F, -0.72F);
            strikeTransform(pose, fp, w, i);
        }
        renderGripArm(pose, event.getMultiBufferSource(), event.getPackedLight(), player, arm, i);
        mc.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, stack,
                i > 0 ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                i < 0, pose, event.getMultiBufferSource(), event.getPackedLight());
        boolean slashing = keys != null && (v == null || MeleeAttackClient.swingsWeapon(v));
        if (WhipRope.isWhip(stack)) WhipRope.recordHand(pose, player, stack, i < 0, slashing ? t : -1F, partial);
        else if (slashing && AnimatedPlayerModel.isBlade(stack)) BladeTrail.recordHand(pose, player, stack, i < 0, false);
        pose.popPose();
        if (WhipRope.isWhip(stack)) WhipRope.renderHand(event.getMultiBufferSource(), player);
        BladeTrail.renderHand(event.getMultiBufferSource());
    }

    /** Moves a held item from its resting spot by a pose's first-person offsets {x, y, z, pitch, yaw, roll}. */
    private static void strikeTransform(PoseStack pose, float[] fp, float w, float i) {
        pose.translate(i * fp[0] * w, fp[1] * w, fp[2] * w);
        pose.mulPose(Axis.YP.rotationDegrees(i * fp[4] * w));
        pose.mulPose(Axis.ZP.rotationDegrees(i * fp[5] * w));
        pose.mulPose(Axis.XP.rotationDegrees(fp[3] * w));
    }

    /**
     * Your arm, holding the item: vanilla's empty-hand arm, moved so the fist sits on the item's
     * grip (worked out from both vanilla transforms), and carried by the same pose as the item.
     */
    private static void renderGripArm(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                                      AbstractClientPlayer player, HumanoidArm arm, float i) {
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return;
        pose.pushPose();
        pose.translate(i * GRIP_X, GRIP_Y, GRIP_Z);
        pose.mulPose(Axis.YP.rotationDegrees(i * 45F));
        pose.translate(i * -1F, 3.6F, 3.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(i * 120F));
        pose.mulPose(Axis.XP.rotationDegrees(200F));
        pose.mulPose(Axis.YP.rotationDegrees(i * -135F));
        pose.translate(i * 5.6F, 0F, 0F);
        com.projectzero.client.GauntletLayer.renderCustomFirstPerson(pose, buffers, light, player, arm, () -> {
            if (arm == HumanoidArm.RIGHT) renderer.renderRightHand(pose, buffers, light, player);
            else renderer.renderLeftHand(pose, buffers, light, player);
        });
        pose.popPose();
    }

    /**
     * One bare fist in first person. At rest it sits where vanilla's empty arm does; while you've been
     * punching both fists come up into a guard: the main fist is the lead (it throws the jab and the
     * hook), the other is the rear fist at the chin (cross and uppercut). The idle fist tucks in while
     * its partner punches.
     */
    private static void renderFist(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                                   LocalPlayer player, HumanoidArm arm, boolean main, float pt, float dip) {
        MoveState st = MoveState.of(player);
        float g = st.boxing(pt);
        ClientSkillVisuals.Visual v = ClientSkillVisuals.find(player.getId(), ClientSkillVisuals.Kind.ANIM);
        PlayerAnim anim = v == null ? null : PlayerAnim.byId(v.rgb);
        float[] q;
        if (anim == PlayerAnim.ART_BOX) {
            // Right, left, right, left, and a rising right: each fist drives in as its key comes up and leaves with it.
            PoseTiming.Frame hand = PoseTiming.frame(v, pt);
            PlayerPoses.Key[] keys = PlayerPoses.keys(anim);
            q = lerp6(FIST_REST, main ? LEAD_GUARD : REAR_GUARD, Math.max(g, hand.arms));
            for (int n = main ? 1 : 2; n <= 5; n += 2) {
                float at = hand.poseTime, k = at < keys[n].t() ? (at - keys[n - 1].t()) / (keys[n].t() - keys[n - 1].t())
                        : 1F - (at - keys[n].t()) / (keys[n + 1].t() - keys[n].t());
                if (k > 0F) q = lerp6(q, FIST_HIT[n == 5 ? 3 : main ? 0 : 1], smooth(k) * hand.arms);
            }
        } else if (anim != null && anim.isBoxing()) {
            PoseTiming.Frame hand = PoseTiming.frame(v, pt);
            int punch = switch (anim) { case BOX_CROSS -> 1; case BOX_HOOK, BOX_BACKFIST -> 2; case BOX_UPPERCUT -> 3; default -> 0; };
            float[] guard = lerp6(FIST_REST, main ? LEAD_GUARD : REAR_GUARD, Math.max(g, hand.arms));
            q = (punch % 2 == 0) == main ? strikePose(guard, punch, anim, hand)
                    : lerp6(guard, main ? LEAD_TUCK : REAR_TUCK, hand.arms);
        } else {
            q = fistPose(main, g, player.getAttackAnim(pt), st.combo % PlayerPoses.FIST_COMBO.length);
        }
        q[1] -= dip * 0.6F * (1F - g);
        drawFist(pose, buffers, light, player, arm, q);
    }

    /** One arm with its fist at {@code q} (see FIST_REST for the layout). */
    private static void drawFist(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                                 LocalPlayer player, HumanoidArm arm, float[] q) {
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return;
        float f = arm == HumanoidArm.RIGHT ? 1F : -1F;
        pose.pushPose();
        // Put the fist itself at q, then aim the forearm back toward the elbow: the arm's long axis
        // starts pointing up, tips forward by the pitch and turns in by the yaw; roll twists the fist.
        pose.translate(f * q[0], q[1], q[2]);
        pose.mulPose(Axis.YP.rotationDegrees(f * q[3]));
        pose.mulPose(Axis.XP.rotationDegrees(-q[4]));
        pose.mulPose(Axis.YP.rotationDegrees(f * q[5]));
        // The arm mesh hangs from the shoulder pivot (5 px out, 2 down) and is 12 px long: move its
        // hand end onto the origin.
        pose.translate(f * 6F / 16F, -12F / 16F, 0F);
        com.projectzero.client.GauntletLayer.renderCustomFirstPerson(pose, buffers, light, player, arm, () -> {
            if (arm == HumanoidArm.RIGHT) renderer.renderRightHand(pose, buffers, light, player);
            else renderer.renderLeftHand(pose, buffers, light, player);
        });
        pose.popPose();
    }

    // Fist poses for the right hand (the left mirrors x, yaw and roll): {x, y, z, yaw in, pitch forward, roll}.
    // Worked out by projecting the arm mesh through the hand camera (70 degree FOV) frame by frame.
    private static final float[] FIST_REST = {0.56F, -0.42F, -0.80F, -6F, 42F, 0F};
    /** Main fist leads: further out, forearm tipped forward. Off fist is the rear hand, upright by the chin. */
    private static final float[] LEAD_GUARD = {0.20F, -0.20F, -0.80F, 14F, 35F, 0F};
    private static final float[] REAR_GUARD = {0.24F, -0.22F, -0.64F, 14F, 22F, 0F};
    /** Where the idle fist pulls to while its partner throws (the shoulder turns it in). */
    private static final float[] LEAD_TUCK = {0.23F, -0.22F, -0.70F, 18F, 32F, 0F};
    private static final float[] REAR_TUCK = {0.22F, -0.24F, -0.58F, 16F, 18F, 0F};
    /** Load-up before each punch (null: straight from the guard) and where it lands. Jab, cross, hook, uppercut. */
    private static final float[][] FIST_WIND = {null, null,
            {0.46F, -0.14F, -0.78F, -10F, 78F, -20F},        // hook: elbow swings out wide
            {0.20F, -0.42F, -0.66F, 18F, 30F, 0F},           // uppercut: dip low
            {0.36F, -0.40F, -0.56F, 25F, 45F, -20F}};        // forearm ram: tucked against the chest
    private static final float[][] FIST_HIT = {
            {0.07F, -0.11F, -0.98F, 6F, 73F, -25F},          // jab: at the crosshair, fist turns over, shoulder end out of view
            {0.05F, -0.10F, -1.00F, 8F, 74F, 25F},           // cross: rear hand across the middle
            {0.03F, -0.10F, -0.78F, 62F, 86F, -70F},         // hook: forearm flat, sweeping across
            {0.06F, 0.02F, -0.86F, 12F, 28F, 20F},           // uppercut: rises upright under the chin line
            {0.02F, -0.24F, -0.74F, 66F, 84F, -60F}};        // forearm ram: the whole forearm across the view
    private static final int FOREARM_RAM = 4;
    /** Below the screen: where the off hand waits while the other holds a weapon. */
    private static final float[] FIST_AWAY = {0.50F, -0.95F, -0.62F, -6F, 42F, 0F};
    /** Bare-handed moves thrown with both arms at once. */
    private static final java.util.Set<PlayerAnim> BOTH_ARMS = java.util.EnumSet.of(PlayerAnim.PUSH, PlayerAnim.SLAM,
            PlayerAnim.JUMP_ATTACK, PlayerAnim.PLUNGE_ATTACK, PlayerAnim.BOX_CHARGE, PlayerAnim.BOX_TWIN_PALM);

    /**
     * The striking fist on the attack's own beats ({@link PoseTiming}): {@code from} its resting place, loaded
     * through the wind-up, driven into the hit as the third-person arm lands, held, then eased back.
     */
    private static float[] strikePose(float[] from, int punch, PlayerAnim anim, PoseTiming.Frame hand) {
        PlayerPoses.Key[] keys = PlayerPoses.keys(anim);
        int load = keys.length > 3 ? 1 : 0;
        float t0 = keys[load].t(), t1 = keys[load + 1].t();
        float k = Mth.clamp((hand.poseTime - t0) / (t1 - t0), 0F, 1F);
        float[] q = lerp6(FIST_WIND[punch] == null ? from : FIST_WIND[punch], FIST_HIT[punch], k);
        if (punch == 2) q[2] -= 0.16F * Mth.sin(k * Mth.PI);   // the hook travels on an arc
        return lerp6(from, q, hand.arms);
    }

    /**
     * Where one fist is this frame. A punch snaps out (wind 0-12%, drive 12-32% easing out), holds
     * on the hit (to 45%), then glides back to the guard. The fist not throwing tucks in.
     */
    private static float[] fistPose(boolean main, float g, float swing, int punch) {
        float[] q = lerp6(FIST_REST, main ? LEAD_GUARD : REAR_GUARD, g);
        if (swing <= 0F) return q;
        boolean throwing = (punch % 2 == 0) == main;
        if (!throwing) {
            float k = swing < 0.45F ? smooth(swing / 0.25F) : 1F - smooth((swing - 0.45F) / 0.55F);
            return lerp6(q, main ? LEAD_TUCK : REAR_TUCK, k * Math.max(g, 0.5F));
        }
        float[] wind = FIST_WIND[punch] == null ? q : FIST_WIND[punch];
        float[] hit = FIST_HIT[punch];
        if (swing < 0.12F) return lerp6(q, wind, smooth(swing / 0.12F));
        if (swing < 0.32F) {
            float k = (swing - 0.12F) / 0.20F;
            k = 1F - (1F - k) * (1F - k) * (1F - k);
            float[] r = lerp6(wind, hit, k);
            if (punch == 2) r[2] -= 0.16F * Mth.sin(k * Mth.PI);   // the hook travels on an arc
            return r;
        }
        if (swing < 0.45F) return hit.clone();
        return lerp6(hit, q, smooth((swing - 0.45F) / 0.55F));
    }

    private static float[] lerp6(float[] a, float[] b, float t) {
        float[] r = new float[6];
        for (int n = 0; n < 6; n++) r[n] = a[n] + (b[n] - a[n]) * t;
        return r;
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    /** Vanilla's empty-arm spot relative to the held-item spot, plus the shift that puts the fist on the grip. */
    private static final float GRIP_X = 0.64F - 0.56F - 0.125F, GRIP_Y = -0.60F + 0.52F - 0.126F, GRIP_Z = 0.325F;

    /** First-person body motion for one hand (i = +1 right, -1 left). Small: Minecraft already bobs the view. */
    private static void locomotion(PoseStack pose, LocalPlayer p, float pt, float i, boolean main) {
        MoveState st = MoveState.of(p);
        float sprint = st.sprint(pt), air = st.air(pt), crouch = st.crouch(pt), turn = st.turn(pt);
        float land = st.land(pt) * st.landPower;
        float walk = Mth.lerp(pt, p.walkDistO, p.walkDist);
        float speed = Mth.clamp(Mth.lerp(pt, p.oBob, p.bob) * 10F, 0F, 1F) * (1F - air);
        float phase = walk * Mth.PI;
        if (air > 0.01F) st.captureJumpPose(phase);
        // Hands swing opposite each other with the stride (like arms pumping), harder when sprinting.
        float swing = Mth.sin(Mth.lerp(air, phase, st.jumpArmPhase())) * i;
        float pump = speed * (0.48F + sprint * 0.82F) + air * 0.18F / (1F + st.airTicks() * 0.08F);
        float tx = -i * sprint * speed * 0.085F;
        float ty = -Math.abs(Mth.cos(phase)) * pump * 0.065F - sprint * speed * 0.09F;
        float tz = swing * pump * 0.085F;
        float rx = swing * pump * 7F - sprint * speed * 10F;
        float rz = i * sprint * speed * 10F;
        // Idle breathing.
        float age = p.tickCount + pt;
        float idle = (1F - speed) * (1F - air);
        ty += Mth.sin(age * 0.075F + (main ? 0F : 1.3F)) * 0.012F * idle;
        // Jump lifts the hands, falling lets them float up a bit more, landing pushes them down.
        ty += air * (0.07F * Math.max(0F, st.rise) + 0.09F * Math.max(0F, -st.rise)) - land * 0.17F;
        rx += air * -6F + land * 9F;
        // Flight: hands float on a slow bob and trail a little with speed.
        float fly = st.fly(pt), flySpeed = st.flySpeed(pt);
        ty += fly * (Mth.sin(age * 0.09F + (main ? 0F : 0.8F)) * 0.012F - flySpeed * 0.04F);
        tz += fly * flySpeed * 0.05F;
        rx -= fly * flySpeed * 6F;
        // Riding a flying sword (§31): hands drift out for balance and rock with the blade.
        if (com.projectzero.client.ClientSkillVisuals.find(p.getId(), com.projectzero.client.ClientSkillVisuals.Kind.SWORD_RIDE) != null) {
            float rock = Mth.sin(age * 0.09F);
            tx += i * 0.05F;
            ty += -0.03F + rock * 0.018F * i;
            rz += i * (6F + rock * 4F);
        }
        // Crouch: hands sink and pull in.
        ty -= crouch * 0.075F;
        tx -= i * crouch * 0.045F;
        // Turning: the hands lag behind the view.
        float lag = Mth.clamp(turn, -30F, 30F);
        tx -= lag * 0.005F;
        float ry = -lag * 0.52F;
        // Your own way of walking (§48).
        float[] style = com.projectzero.client.manners.FirstPersonManners.walk(p, phase, speed * (1F - 0.5F * sprint) * (1F - crouch), i);
        tx += style[0];
        ty += style[1];
        tz += style[2];
        rx += style[3];
        rz += style[4];
        pose.translate(tx, ty, tz);
        pose.mulPose(Axis.XP.rotationDegrees(rx));
        pose.mulPose(Axis.YP.rotationDegrees(ry));
        pose.mulPose(Axis.ZP.rotationDegrees(rz));
    }

    // ---- swipe trail ----

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        MoveState.tickAll();
        for (AbstractClientPlayer p : mc.level.players()) {
            // swingTime is 0 on the first tick of a swing.
            if (p.swinging && p.swingTime == 0 && p.swingingArm == InteractionHand.MAIN_HAND) {
                // Advance the combo for every main-hand swing; blades draw their own trail (BladeTrail).
                // Breaking blocks bare-handed doesn't raise the boxing guard.
                boolean mining = p == mc.player && mc.gameMode != null && mc.gameMode.isDestroying();
                MoveState.of(p).nextSwing(p.tickCount, p.getMainHandItem().isEmpty() && !mining);
            }
        }
    }
}
