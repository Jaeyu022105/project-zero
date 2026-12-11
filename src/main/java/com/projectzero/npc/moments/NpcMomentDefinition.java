package com.projectzero.npc.moments;

import com.projectzero.npc.anim.NpcTemperament;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data-driven Life Moment loaded from {@code data/<ns>/npc_moments/*.json}.
 * Keyframes live in JSON and sync to clients so Claude and the owner can tune poses or add new
 * moments without touching Java.
 */
public record NpcMomentDefinition(
        String id,
        PerchType perch,
        List<String> roles,
        String time,
        String weather,
        String social,
        Map<String, Float> temperamentWeights,
        int minTicks,
        int maxTicks,
        String particle,
        int particleInterval,
        String sound,
        int soundInterval,
        String poseStyle,
        float yOffset,
        int loopTicks,
        List<MomentKeyframe> keyframes,
        List<MomentKeyframe> flourishKeyframes
) {
    /**
     * One full-body jointed keyframe at normalized time {@code t} in {@code [0..1]}.
     * All rotations are in radians; {@code rElbow/lElbow/rKnee/lKnee} are positive bend magnitudes.
     */
    public record MomentKeyframe(
            float t,
            float headX, float headY, float headZ,
            float bodyX, float bodyY, float bodyZ,
            float rArmX, float rArmY, float rArmZ,
            float lArmX, float lArmY, float lArmZ,
            float rLegX, float rLegY, float rLegZ,
            float lLegX, float lLegY, float lLegZ,
            float rElbow, float lElbow, float rKnee, float lKnee
    ) {
        public void write(FriendlyByteBuf buf) {
            buf.writeFloat(t);
            buf.writeFloat(headX); buf.writeFloat(headY); buf.writeFloat(headZ);
            buf.writeFloat(bodyX); buf.writeFloat(bodyY); buf.writeFloat(bodyZ);
            buf.writeFloat(rArmX); buf.writeFloat(rArmY); buf.writeFloat(rArmZ);
            buf.writeFloat(lArmX); buf.writeFloat(lArmY); buf.writeFloat(lArmZ);
            buf.writeFloat(rLegX); buf.writeFloat(rLegY); buf.writeFloat(rLegZ);
            buf.writeFloat(lLegX); buf.writeFloat(lLegY); buf.writeFloat(lLegZ);
            buf.writeFloat(rElbow); buf.writeFloat(lElbow); buf.writeFloat(rKnee); buf.writeFloat(lKnee);
        }

        public static MomentKeyframe read(FriendlyByteBuf buf) {
            return new MomentKeyframe(
                    buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat()
            );
        }
    }

    public boolean allowsRole(String roleTag) {
        if (roles == null || roles.isEmpty()) return true;
        for (String r : roles) {
            if ("any".equalsIgnoreCase(r) || r.equalsIgnoreCase(roleTag)) return true;
        }
        return false;
    }

    public boolean allowsTime(long dayTime) {
        if (time == null || time.isEmpty() || "any".equalsIgnoreCase(time)) return true;
        long tod = Math.floorMod(dayTime, 24000L);
        return switch (time.toLowerCase()) {
            case "dawn" -> tod < 2500L || tod >= 23000L;
            case "day" -> tod >= 1000L && tod < 12000L;
            case "afternoon" -> tod >= 6000L && tod < 11500L;
            case "dusk" -> tod >= 11500L && tod < 14000L;
            case "night" -> tod >= 13000L && tod < 23000L;
            default -> true;
        };
    }

    public boolean allowsWeather(boolean raining, boolean recentlyRained) {
        if (weather == null || weather.isEmpty() || "any".equalsIgnoreCase(weather)) return true;
        return switch (weather.toLowerCase()) {
            case "clear" -> !raining;
            case "rain" -> raining;
            case "after_rain" -> !raining && recentlyRained;
            default -> true;
        };
    }

    public float weightFor(NpcTemperament temperament) {
        if (temperamentWeights == null || temperamentWeights.isEmpty()) return 1.0F;
        return Math.max(0.05F, temperamentWeights.getOrDefault(temperament.id(), 1.0F));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(id, 64);
        buf.writeVarInt(perch.ordinal());
        buf.writeVarInt(roles.size());
        for (String r : roles) buf.writeUtf(r, 32);
        buf.writeUtf(time, 16);
        buf.writeUtf(weather, 16);
        buf.writeUtf(social, 16);
        buf.writeVarInt(temperamentWeights.size());
        for (var e : temperamentWeights.entrySet()) {
            buf.writeUtf(e.getKey(), 24);
            buf.writeFloat(e.getValue());
        }
        buf.writeVarInt(minTicks);
        buf.writeVarInt(maxTicks);
        buf.writeUtf(particle, 48);
        buf.writeVarInt(particleInterval);
        buf.writeUtf(sound, 64);
        buf.writeVarInt(soundInterval);
        buf.writeUtf(poseStyle, 32);
        buf.writeFloat(yOffset);
        buf.writeVarInt(loopTicks);
        buf.writeVarInt(keyframes.size());
        for (MomentKeyframe k : keyframes) k.write(buf);
        buf.writeVarInt(flourishKeyframes.size());
        for (MomentKeyframe k : flourishKeyframes) k.write(buf);
    }

    public static NpcMomentDefinition read(FriendlyByteBuf buf) {
        String id = buf.readUtf(64);
        int perchOrd = buf.readVarInt();
        PerchType[] pts = PerchType.values();
        PerchType perch = perchOrd >= 0 && perchOrd < pts.length ? pts[perchOrd] : PerchType.PATH_OR_ANY;
        int rc = buf.readVarInt();
        List<String> roles = new ArrayList<>(rc);
        for (int i = 0; i < rc; i++) roles.add(buf.readUtf(32));
        String time = buf.readUtf(16);
        String weather = buf.readUtf(16);
        String social = buf.readUtf(16);
        int wc = buf.readVarInt();
        Map<String, Float> weights = new HashMap<>(wc);
        for (int i = 0; i < wc; i++) weights.put(buf.readUtf(24), buf.readFloat());
        int minT = buf.readVarInt();
        int maxT = buf.readVarInt();
        String particle = buf.readUtf(48);
        int pInt = buf.readVarInt();
        String sound = buf.readUtf(64);
        int sInt = buf.readVarInt();
        String poseStyle = buf.readUtf(32);
        float yOff = buf.readFloat();
        int loopT = buf.readVarInt();
        int kc = buf.readVarInt();
        List<MomentKeyframe> kfs = new ArrayList<>(kc);
        for (int i = 0; i < kc; i++) kfs.add(MomentKeyframe.read(buf));
        int fc = buf.readVarInt();
        List<MomentKeyframe> fkfs = new ArrayList<>(fc);
        for (int i = 0; i < fc; i++) fkfs.add(MomentKeyframe.read(buf));
        return new NpcMomentDefinition(id, perch, List.copyOf(roles), time, weather, social,
                Map.copyOf(weights), minT, maxT, particle, pInt, sound, sInt, poseStyle, yOff, loopT,
                List.copyOf(kfs), List.copyOf(fkfs));
    }
}
