package com.projectzero.combat.hit;

import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Geometric melee attack hit volume (DESIGN-DOCUMENT.md §26a).
 *
 * <p>Every shape is tested against target bounding boxes ({@link HitShapes}), not centers.
 * When {@code outerRadius <= 0}, the weapon class's effective reach ({@code WeaponClassRules.effectiveReach})
 * is substituted at runtime, optionally scaled by {@code reachScale}.
 */
public record HitShape(
        Kind kind,
        double innerRadius,
        double outerRadius,
        double reachScale,
        double angleDeg,
        double heightBand,
        double width,
        double offset
) {
    public enum Kind {
        ARC,
        LINE,
        RING,
        DISC;

        public static Kind byName(String raw) {
            if (raw == null) return ARC;
            return switch (raw.trim().toUpperCase()) {
                case "LINE", "THRUST" -> LINE;
                case "RING", "SPIN" -> RING;
                case "DISC", "SLAM" -> DISC;
                case "CONE", "ARC" -> ARC;
                default -> ARC;
            };
        }
    }

    public static final double DEFAULT_HEIGHT_BAND = 1.45;

    public static HitShape arc(double innerRadius, double angleDeg) {
        return new HitShape(Kind.ARC, innerRadius, 0.0, 1.0, angleDeg, DEFAULT_HEIGHT_BAND, 0.0, 0.0);
    }

    public static HitShape arc(double innerRadius, double outerRadius, double angleDeg, double heightBand) {
        return new HitShape(Kind.ARC, innerRadius, outerRadius, 1.0, angleDeg, heightBand, 0.0, 0.0);
    }

    public static HitShape line(double width) {
        return new HitShape(Kind.LINE, 0.0, 0.0, 1.0, 0.0, DEFAULT_HEIGHT_BAND, width, 0.0);
    }

    public static HitShape line(double length, double width, double heightBand) {
        return new HitShape(Kind.LINE, 0.0, length, 1.0, 0.0, heightBand, width, 0.0);
    }

    public static HitShape ring(double radius) {
        return new HitShape(Kind.RING, 0.0, radius, 1.0, 360.0, DEFAULT_HEIGHT_BAND, 0.0, 0.0);
    }

    public static HitShape ringScaled(double reachScale) {
        return new HitShape(Kind.RING, 0.0, 0.0, reachScale, 360.0, DEFAULT_HEIGHT_BAND, 0.0, 0.0);
    }

    public static HitShape disc(double offset, double radius) {
        return new HitShape(Kind.DISC, 0.0, radius, 1.0, 360.0, 1.85, 0.0, offset);
    }

    /** Effective outer reach/radius for this shape given the wielder's weapon reach. */
    public double resolvedRadius(double weaponReach) {
        double base = outerRadius > 0.0 ? outerRadius : weaponReach;
        return Math.max(0.5, base * (reachScale > 0.0 ? reachScale : 1.0));
    }

    public static HitShape fromJson(JsonObject obj) {
        Kind kind = Kind.byName(obj.has("type") ? obj.get("type").getAsString() : "ARC");
        double inner = obj.has("inner") ? obj.get("inner").getAsDouble() : 0.0;
        double outer = obj.has("outer") ? obj.get("outer").getAsDouble()
                : (obj.has("radius") ? obj.get("radius").getAsDouble()
                : (obj.has("length") ? obj.get("length").getAsDouble() : 0.0));
        double reachScale = obj.has("reach_scale") ? obj.get("reach_scale").getAsDouble() : 1.0;
        double angle = obj.has("angle") ? obj.get("angle").getAsDouble() : 110.0;
        double heightBand = obj.has("height") ? obj.get("height").getAsDouble()
                : (kind == Kind.DISC ? 1.85 : DEFAULT_HEIGHT_BAND);
        double width = obj.has("width") ? obj.get("width").getAsDouble() : 0.9;
        double offset = obj.has("offset") ? obj.get("offset").getAsDouble() : 1.8;
        return new HitShape(kind, inner, outer, reachScale, angle, heightBand, width, offset);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(kind.ordinal());
        buf.writeDouble(innerRadius);
        buf.writeDouble(outerRadius);
        buf.writeDouble(reachScale);
        buf.writeDouble(angleDeg);
        buf.writeDouble(heightBand);
        buf.writeDouble(width);
        buf.writeDouble(offset);
    }

    public static HitShape read(FriendlyByteBuf buf) {
        Kind[] kinds = Kind.values();
        int idx = buf.readVarInt();
        Kind kind = idx >= 0 && idx < kinds.length ? kinds[idx] : Kind.ARC;
        return new HitShape(kind, buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble());
    }
}
