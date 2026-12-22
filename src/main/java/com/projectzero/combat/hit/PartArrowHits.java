package com.projectzero.combat.hit;

import com.projectzero.ProjectZero;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Arrows, bolts and tridents hit boss parts that are far from the boss's main hitbox. The game only offers an
 * entity's parts to a projectile once the main hitbox is in its path, so they flew through a head or wing held away
 * from the body. Each tick a boss looks for arrows whose next step crosses such a part and lets them hit it.
 * Spells are not covered.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PartArrowHits {
    private PartArrowHits() {}

    /** Longest step of an arrow in one tick, with room to spare (a full bow shot is 3 blocks). */
    private static final double SEARCH = 8.0;
    /** The margins the game itself uses around an arrow's path and around its target. */
    private static final double PATH_MARGIN = 1.0, TARGET_MARGIN = 0.3;

    private static final Method CAN_HIT = ObfuscationReflectionHelper.findMethod(Projectile.class, "canHitEntity", Entity.class);
    private static final Method HIT = ObfuscationReflectionHelper.findMethod(Projectile.class, "hitTargetOrDeflectSelf", HitResult.class);

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity owner = event.getEntity();
        if (!owner.isMultipartEntity() || owner.level().isClientSide() || !owner.isAlive()) return;
        PartEntity<?>[] parts = owner.getParts();
        if (parts == null || parts.length == 0) return;
        AABB all = parts[0].getBoundingBox();
        for (PartEntity<?> part : parts) all = all.minmax(part.getBoundingBox());
        for (AbstractArrow arrow : owner.level().getEntitiesOfClass(AbstractArrow.class, all.inflate(SEARCH),
                a -> a.isAlive() && a.getOwner() != owner)) {
            strike(owner, parts, arrow);
        }
    }

    private static void strike(LivingEntity owner, PartEntity<?>[] parts, AbstractArrow arrow) {
        Vec3 step = arrow.getDeltaMovement(), from = arrow.position(), to = from.add(step);
        if (Boolean.TRUE.equals(ObfuscationReflectionHelper.getPrivateValue(AbstractArrow.class, arrow, "inGround"))) return;
        // The main hitbox is in the path: the game sees the parts itself.
        if (owner.getBoundingBox().intersects(arrow.getBoundingBox().expandTowards(step).inflate(PATH_MARGIN))) return;

        PartEntity<?> struck = null;
        Vec3 at = null;
        double best = Double.MAX_VALUE;
        for (PartEntity<?> part : parts) {
            AABB box = part.getBoundingBox().inflate(TARGET_MARGIN);
            Optional<Vec3> hit = box.contains(from) ? Optional.of(from) : box.clip(from, to);
            if (hit.isPresent() && hit.get().distanceToSqr(from) < best && canHit(arrow, part)) {
                struck = part;
                at = hit.get();
                best = at.distanceToSqr(from);
            }
        }
        if (struck == null) return;
        Level level = owner.level();
        if (!arrow.isNoPhysics() && level.clip(new ClipContext(from, at, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, arrow)).getType() != HitResult.Type.MISS) return;
        EntityHitResult result = new EntityHitResult(struck, at);
        if (ForgeEventFactory.onProjectileImpact(arrow, result)) return;
        arrow.setPos(at);
        call(HIT, arrow, result);
        arrow.hasImpulse = true;
    }

    private static boolean canHit(AbstractArrow arrow, Entity part) {
        return Boolean.TRUE.equals(call(CAN_HIT, arrow, part));
    }

    private static Object call(Method method, AbstractArrow arrow, Object argument) {
        try {
            return method.invoke(arrow, argument);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Arrow hit on a boss part failed", e);
        }
    }
}
