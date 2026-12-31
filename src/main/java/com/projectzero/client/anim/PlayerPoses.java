package com.projectzero.client.anim;

import com.projectzero.anim.PlayerAnim;
import net.minecraft.util.Mth;

/**
 * Keyframed poses for {@link PlayerAnim}. A key holds the third-person pose (arm rotations in
 * radians, body twist, whole-body lean in degrees) and the first-person item offset at a time
 * 0..1 of the animation. Before the first key the pose is the first key; after the last it holds.
 * {@link #weight} blends with the vanilla pose: in over the first 15%, out over the last 30%.
 * Arm yRot: + swings toward the model's right side. zRot on the right arm: + is outward.
 */
public final class PlayerPoses {
    private PlayerPoses() {}

    /** One frame: arm keys, torso twist/lean, braced torso and leg poses, plus first-person hand offset. */
    public record Key(float t, float rx, float ry, float rz, float lx, float ly, float lz,
                      float body, float lean, float torsoPitch, float rightLeg, float leftLeg, float[] fp) {}

    static Key k(float t, float rx, float ry, float rz, float lx, float ly, float lz, float body, float lean,
                         float... fp) {
        return new Key(t, rx, ry, rz, lx, ly, lz, body, lean, 0F, 0F, 0F, fp);
    }

    /** Adds bracing through the torso and counter-stepping hips/legs to an existing arm key. */
    static Key full(Key key, float torsoPitch, float rightLeg, float leftLeg) {
        return new Key(key.t(), key.rx(), key.ry(), key.rz(), key.lx(), key.ly(), key.lz(), key.body(), key.lean(),
                torsoPitch, rightLeg, leftLeg, key.fp());
    }

    // Wind-up, strike, held end pose (game-feel skill, section 1).
    private static final Key[] SLASH = {
            k(0.25F, -1.7F, 1.3F, 0.3F, -0.4F, 0F, -0.2F, 0.5F, 0F, 0.30F, 0.10F, 0.05F, 10, 50, -30),
            k(0.42F, -1.5F, -1.1F, 0.1F, 0.3F, 0F, -0.3F, -0.6F, 4F, -0.35F, -0.05F, -0.15F, -10, -60, 35),
            k(0.70F, -1.4F, -1.2F, 0.1F, 0.3F, 0F, -0.3F, -0.6F, 3F, -0.35F, -0.05F, -0.15F, -10, -60, 35)};
    private static final Key[] SLAM = {
            full(k(0.20F, -3.0F, 0F, 0F, -3.0F, 0F, 0F, 0F, -8F, 0F, 0.35F, 0.12F, 52, 0, 0), -0.32F, -0.48F, 0.25F),
            full(k(0.44F, -0.55F, 0F, 0F, -0.55F, 0F, 0F, 0F, 15F, 0F, -0.28F, -0.25F, -78, 0, 0), 0.28F, 0.55F, 0.65F),
            full(k(0.70F, -0.6F, 0F, 0F, -0.6F, 0F, 0F, 0F, 11F, 0F, -0.25F, -0.20F, -70, 0, 0), 0.12F, 0.25F, 0.28F)};
    private static final Key[] PUNCH = {
            k(0.28F, 0.7F, 0F, 0.25F, -0.6F, 0F, -0.1F, 0.5F, -2F, 0.05F, -0.05F, 0.15F, 0, 0, 0),
            k(0.42F, -1.65F, -0.1F, 0F, 0.5F, 0F, -0.1F, -0.45F, 6F, -0.10F, 0.05F, -0.45F, -10, 0, 0),
            k(0.70F, -1.6F, -0.1F, 0F, 0.5F, 0F, -0.1F, -0.45F, 5F, -0.10F, 0.05F, -0.45F, -10, 0, 0)};
    private static final Key[] THROW = {
            k(0.30F, -2.8F, 0.2F, 0.3F, -0.8F, 0F, -0.2F, 0.35F, -4F, 0.05F, 0.30F, 0.15F, 40, 0, 0),
            k(0.45F, -1.1F, -0.3F, 0F, 0.2F, 0F, -0.2F, -0.35F, 6F, -0.05F, 0F, -0.40F, -30, 0, 0),
            k(0.70F, -1.0F, -0.3F, 0F, 0.2F, 0F, -0.2F, -0.35F, 5F, -0.05F, 0F, -0.40F, -30, 0, 0)};
    /** Koi feed: the hand dips into the paper twist, swings low past the hip and opens over the water. */
    private static final Key[] SCATTER_FEED = {
            k(0.25F, -0.7F, -0.5F, 0.1F, -0.9F, 0.4F, 0F, 0.12F, 6F, -0.05F, 0.05F, 0F, 20, 10, 0),
            k(0.45F, 0.5F, 0.1F, 0.25F, -0.7F, 0.3F, 0F, 0.40F, 4F, 0.05F, -0.10F, 0.15F, 35, 0, -15),
            k(0.68F, -1.5F, -0.25F, 0.2F, -0.4F, 0.2F, 0F, -0.30F, 9F, -0.05F, 0.10F, -0.35F, -45, 0, 25),
            k(0.85F, -1.4F, 0.15F, 0.3F, -0.3F, 0.1F, 0F, -0.25F, 7F, 0F, 0.05F, -0.30F, -40, 0, 45)};
    private static final Key[] GUARD = {
            k(0.20F, -1.3F, -0.6F, 0F, -1.5F, 0.6F, 0F, 0F, 2F, -0.25F, 0.10F, 0F, 0, -40, 20),
            k(0.80F, -1.3F, -0.6F, 0F, -1.5F, 0.6F, 0F, 0F, 2F, -0.25F, 0.10F, 0F, 0, -40, 20)};
    private static final Key[] CAST_UP = {
            k(0.30F, -3.0F, 0F, 0.15F, -0.3F, 0F, -0.4F, 0F, -6F, 0F, 0.35F, 0F, 35, 0, 0),
            k(0.75F, -3.0F, 0F, 0.15F, -0.3F, 0F, -0.4F, 0F, -6F, 0F, 0.35F, 0F, 35, 0, 0)};
    private static final Key[] NOVA = {
            k(0.35F, -2.8F, 0F, 0.5F, -2.8F, 0F, -0.5F, 0F, -4F, 0F, 0.30F, 0F, 30, 0, 0),
            k(0.50F, -1.4F, 0F, 1.5F, -1.4F, 0F, -1.5F, 0F, -10F, 0.10F, 0.10F, -0.20F, -10, 0, -20),
            k(0.75F, -1.4F, 0F, 1.5F, -1.4F, 0F, -1.5F, 0F, -10F, 0.10F, 0.10F, -0.20F, -10, 0, -20)};
    private static final Key[] PUSH = {
            k(0.30F, -1.0F, -0.5F, 0F, -1.0F, 0.5F, 0F, 0F, -3F, -0.10F, 0F, 0.10F, 0, 0, 0),
            k(0.45F, -1.6F, 0.15F, 0F, -1.6F, -0.15F, 0F, 0F, 6F, -0.10F, 0.05F, -0.40F, 0, 0, 0),
            k(0.75F, -1.6F, 0.15F, 0F, -1.6F, -0.15F, 0F, 0F, 6F, -0.10F, 0.05F, -0.40F, 0, 0, 0)};
    private static final Key[] ROAR = {
            k(0.35F, 0.3F, 0F, 0.9F, 0.3F, 0F, -0.9F, 0F, -10F, 0.15F, -0.10F, 0.10F, -20, 0, -25),
            k(0.75F, 0.3F, 0F, 0.9F, 0.3F, 0F, -0.9F, 0F, -10F, 0.15F, -0.10F, 0.10F, -20, 0, -25)};
    private static final Key[] DASH = {
            k(0.20F, 0.9F, 0F, 0.25F, 0.9F, 0F, -0.25F, 0F, 16F, 0F, -0.15F, 0.10F, -20, 0, 0),
            k(0.60F, 0.9F, 0F, 0.25F, 0.9F, 0F, -0.25F, 0F, 16F, 0F, -0.15F, 0.10F, -20, 0, 0)};
    // Each active skill has its own silhouette and first-person follow-through.
    public static final Key[] SKILL_CURSED_EDGE = {
            full(k(0.12F, -2.75F, 1.2F, 0.55F, -0.65F, 0.1F, -0.2F, 0.65F, -13F, 0.3F, 0.18F, 0.04F, 35, 55, -35), -0.16F, -0.28F, 0.16F),
            full(k(0.38F, -0.85F, -1.25F, -0.15F, 0.35F, -0.15F, -0.3F, -0.72F, 17F, -0.42F, -0.04F, -0.28F, -18, -72, 48), 0.14F, 0.25F, -0.2F),
            full(k(0.72F, -0.75F, -1.15F, -0.12F, 0.3F, -0.1F, -0.25F, -0.62F, 12F, -0.38F, -0.02F, -0.24F, -12, -65, 40), 0.06F, 0.12F, -0.1F)};
    public static final Key[] SKILL_COLOSSUS_BREAKER = {
            full(k(0.16F, -3.10F, 0.1F, 0.15F, -2.75F, -0.1F, -0.2F, 0.1F, -14F, 0.08F, 0.35F, 0.08F, 62, 5, -10), -0.38F, -0.55F, 0.3F),
            full(k(0.43F, -0.45F, -0.1F, 0F, -0.35F, 0.1F, 0F, -0.1F, 20F, -0.02F, -0.12F, -0.52F, -68, 0, 5), 0.34F, 0.72F, 0.82F),
            full(k(0.76F, -0.38F, -0.08F, 0F, -0.3F, 0.1F, 0F, -0.08F, 14F, -0.02F, -0.08F, -0.4F, -55, 0, 4), 0.14F, 0.35F, 0.42F)};
    public static final Key[] SKILL_IRON_KNUCKLE = {
            full(k(0.12F, -1.65F, -0.4F, 0.1F, -1.55F, 0.5F, 0F, 0.55F, -11F, 0.1F, 0.15F, 0.02F, 5, -30, 15), -0.22F, -0.32F, 0.18F),
            full(k(0.35F, -1.95F, 0.05F, 0F, -1.25F, 0.4F, 0F, -0.65F, 15F, -0.05F, -0.04F, -0.55F, -18, 5, -5), 0.18F, 0.38F, 0.24F),
            full(k(0.68F, -1.7F, -0.05F, 0F, -1.2F, 0.35F, 0F, -0.5F, 10F, -0.03F, -0.02F, -0.4F, -12, 0, 0), 0.08F, 0.18F, 0.12F)};
    public static final Key[] SKILL_RICOCHET_BOLT = {
            k(0.14F, -2.9F, 0.2F, 0.4F, -0.85F, 0.1F, -0.2F, 0.55F, -8F, 0.16F, 0.25F, 0.12F, 48, 10, -20),
            k(0.4F, -1.0F, -0.3F, 0F, 0.1F, 0F, -0.1F, -0.48F, 11F, -0.12F, -0.02F, -0.72F, -52, 0, 0),
            k(0.7F, -0.85F, -0.25F, 0F, 0.05F, 0F, -0.1F, -0.35F, 7F, -0.08F, -0.02F, -0.48F, -38, 0, 0)};
    public static final Key[] SKILL_RIPOSTE_STANCE = {
            k(0.12F, -1.4F, 0.8F, 0.1F, -1.1F, -0.55F, -0.15F, 0.48F, -7F, 0.08F, 0.1F, 0F, 8, 40, -5),
            k(0.35F, -1.25F, -0.75F, 0F, -1.7F, 0.45F, 0F, -0.35F, 8F, -0.08F, 0.04F, -0.18F, -8, -35, 15),
            k(0.8F, -1.25F, -0.75F, 0F, -1.7F, 0.45F, 0F, -0.35F, 8F, -0.08F, 0.04F, -0.18F, -8, -35, 15)};
    public static final Key[] SKILL_AEGIS_BASTION = {
            k(0.14F, -1.0F, -0.65F, -0.1F, -1.45F, 0.65F, 0.15F, 0.1F, -12F, -0.18F, 0.1F, 0.05F, -12, -42, 20),
            k(0.42F, -1.65F, -0.35F, 0F, -1.85F, 0.35F, 0F, -0.05F, 16F, -0.3F, 0.04F, -0.25F, -45, -20, 10),
            k(0.82F, -1.55F, -0.35F, 0F, -1.75F, 0.35F, 0F, -0.05F, 12F, -0.28F, 0.04F, -0.2F, -38, -20, 10)};
    public static final Key[] SKILL_TEMPEST_CALL = {
            k(0.14F, -2.9F, 0F, 0.5F, -2.3F, 0F, -0.55F, 0F, -13F, 0.1F, 0.3F, 0.08F, 52, 0, -22),
            k(0.43F, 0.35F, 0F, 1.1F, 0.2F, 0F, -1.1F, 0F, 15F, 0.18F, -0.05F, -0.12F, -12, 0, -35),
            k(0.76F, 0.25F, 0F, 0.95F, 0.12F, 0F, -0.95F, 0F, 12F, 0.15F, -0.04F, -0.08F, -8, 0, -30)};
    public static final Key[] SKILL_PACK_HOWL = {
            k(0.12F, 0.25F, 0.15F, 0.75F, 0.25F, -0.15F, -0.75F, 0F, -18F, 0.18F, 0.08F, 0.02F, -20, 0, -25),
            k(0.4F, -0.15F, 0F, 1.0F, -0.15F, 0F, -1.0F, 0F, 18F, 0.25F, 0F, -0.15F, -15, 0, -40),
            k(0.76F, -0.1F, 0F, 0.9F, -0.1F, 0F, -0.9F, 0F, 14F, 0.22F, 0F, -0.12F, -12, 0, -35)};
    public static final Key[] SKILL_SOLAR_CATACLYSM = {
            full(k(0.15F, -3.0F, 0F, 0.65F, -3.0F, 0F, -0.65F, 0F, -18F, 0.28F, 0.28F, 0.05F, 62, 0, -30), -0.28F, -0.42F, 0.42F),
            full(k(0.42F, -1.0F, 0F, 1.35F, -1.0F, 0F, -1.35F, 0F, -14F, 0.42F, 0.02F, -0.18F, -5, 0, -45), 0.18F, 0.3F, 0.35F),
            full(k(0.78F, -0.85F, 0F, 1.2F, -0.85F, 0F, -1.2F, 0F, -11F, 0.38F, 0.02F, -0.16F, -5, 0, -40), 0.08F, 0.15F, 0.18F)};
    public static final Key[] SKILL_SOUL_SHACKLE = {
            k(0.12F, -2.6F, -0.7F, 0.2F, -0.5F, 0.5F, -0.1F, 0.45F, -12F, -0.2F, 0.22F, 0.12F, 40, -30, 10),
            k(0.42F, -0.35F, -0.2F, 0F, -2.2F, 0.4F, 0.1F, -0.45F, 15F, 0.1F, -0.05F, -0.65F, -55, 10, 5),
            k(0.78F, -0.3F, -0.18F, 0F, -2.0F, 0.35F, 0.08F, -0.4F, 12F, 0.08F, -0.04F, -0.5F, -45, 8, 4)};
    public static final Key[] SKILL_SECOND_WIND = {
            k(0.14F, 0.45F, -0.5F, 0.5F, 0.45F, 0.5F, -0.5F, 0F, 18F, 0.16F, -0.02F, 0.08F, -25, 0, -15),
            k(0.4F, -2.35F, -0.2F, 0.25F, -2.35F, 0.2F, -0.25F, 0F, -14F, 0.08F, 0.22F, -0.08F, 45, 0, 0),
            k(0.78F, -2.05F, -0.15F, 0.2F, -2.05F, 0.15F, -0.2F, 0F, -10F, 0.08F, 0.18F, -0.06F, 35, 0, 0)};
    public static final Key[] SKILL_BLOODLUST = {
            k(0.13F, -1.1F, 0.6F, 0.2F, -1.1F, -0.6F, -0.2F, 0.7F, -14F, 0.22F, 0.12F, 0.02F, 8, 28, -10),
            k(0.4F, 0.4F, 0.1F, 0.95F, 0.4F, -0.1F, -0.95F, 0F, 16F, 0.18F, -0.04F, -0.08F, -12, 0, -38),
            k(0.78F, 0.3F, 0.1F, 0.8F, 0.3F, -0.1F, -0.8F, 0F, 12F, 0.15F, -0.04F, -0.06F, -10, 0, -32)};
    public static final Key[] SKILL_DASH = {
            k(0.12F, 0.9F, 0F, 0.35F, 0.8F, 0F, -0.35F, 0F, 20F, -0.02F, -0.2F, 0.15F, -28, 0, -10),
            k(0.38F, -0.1F, 0.15F, 0.45F, -0.1F, -0.15F, -0.45F, 0F, -8F, 0.02F, -0.04F, -0.12F, 12, 0, -8),
            k(0.72F, 0.15F, 0F, 0.25F, 0.15F, 0F, -0.25F, 0F, 7F, 0F, -0.02F, 0.02F, -8, 0, 0)};
    public static final Key[] SKILL_SHADOW_STEP = {
            k(0.14F, -2.0F, 0.7F, 0.3F, -1.0F, -0.4F, -0.2F, 0.7F, -12F, 0.2F, 0.08F, 0.12F, 28, 35, -18),
            k(0.4F, -0.8F, -1.0F, 0.1F, 0.8F, 0.4F, -0.2F, -0.6F, 13F, -0.25F, -0.03F, -0.2F, -12, -50, 25),
            k(0.74F, -0.7F, -0.8F, 0.08F, 0.6F, 0.3F, -0.15F, -0.45F, 9F, -0.2F, -0.02F, -0.15F, -8, -40, 20)};
    public static final Key[] INTERACT_BLOCK = {
            k(0.12F, -0.55F, -0.25F, 0.08F, -0.1F, 0F, -0.05F, 0.1F, -3F, 0.08F, 0F, -0.12F, -20, 0, 8),
            k(0.38F, -1.25F, -0.05F, 0F, -0.35F, 0.1F, -0.05F, -0.08F, 5F, 0.02F, 0.04F, -0.5F, -55, 0, 2),
            k(0.76F, -0.82F, -0.1F, 0F, -0.22F, 0F, -0.05F, -0.03F, 2F, 0.02F, 0.02F, -0.26F, -28, 0, 0)};
    public static final Key[] INTERACT_ENTITY = {
            k(0.12F, -0.65F, 0.45F, 0.12F, -0.45F, -0.2F, -0.08F, 0.35F, -5F, 0.12F, 0F, -0.16F, -24, 18, 12),
            k(0.4F, -1.2F, -0.22F, 0.02F, -0.7F, 0.18F, -0.08F, -0.28F, 7F, 0.04F, 0.02F, -0.45F, -48, -12, 4),
            k(0.76F, -0.95F, -0.15F, 0.02F, -0.5F, 0.08F, -0.05F, -0.16F, 4F, 0.02F, 0.01F, -0.28F, -30, -8, 2)};
    public static final Key[] PLACE_BLOCK = {
            k(0.12F, -1.25F, 0.18F, 0.08F, -0.6F, 0.25F, -0.08F, 0.22F, -6F, 0.12F, 0.16F, 0.08F, 28, 10, -8),
            k(0.4F, -1.65F, -0.12F, 0F, -0.55F, 0.1F, -0.05F, -0.22F, 10F, -0.16F, 0.01F, -0.5F, -40, -8, 8),
            k(0.76F, -1.35F, -0.1F, 0F, -0.38F, 0.05F, -0.04F, -0.14F, 6F, -0.1F, 0.01F, -0.32F, -28, -5, 5)};
    /** A plain sword or axe swing: a diagonal slice instead of the vanilla chop. t = attack progress. */
    public static final Key[] SWING = {
            full(k(0.10F, -2.2F, 0.9F, 0.4F, -0.3F, 0F, -0.1F, 0.35F, -4F, 0.25F, 0.12F, 0F, 10, 45, -30), -0.15F, -0.25F, 0.12F),
            full(k(0.50F, -1.0F, -0.9F, 0.1F, 0.2F, 0F, -0.2F, -0.40F, 5F, -0.35F, 0.04F, -0.15F, -5, -55, 35), 0.12F, 0.24F, -0.2F),
            full(k(0.85F, -0.9F, -0.9F, 0.1F, 0.2F, 0F, -0.2F, -0.40F, 3F, -0.35F, 0.04F, -0.15F, -5, -55, 35), 0.08F, 0.14F, -0.12F)};

    /** Combo step 2: backhand, from low left rising to high right. */
    public static final Key[] SWING_BACK = {
            full(k(0.10F, -1.2F, -1.0F, 0.1F, 0.2F, 0F, -0.2F, -0.40F, -3F, -0.30F, 0.04F, -0.05F, -5, -50, 35), -0.08F, 0.18F, -0.22F),
            full(k(0.50F, -2.0F, 0.9F, 0.5F, -0.3F, 0F, -0.1F, 0.40F, 5F, 0.30F, 0.15F, -0.10F, 15, 50, -35), 0.14F, -0.22F, 0.28F),
            full(k(0.85F, -1.9F, 0.9F, 0.5F, -0.3F, 0F, -0.1F, 0.40F, 3F, 0.30F, 0.15F, -0.10F, 15, 50, -35), 0.08F, -0.12F, 0.18F)};
    /** Combo step 3: overhead chop straight down. */
    public static final Key[] SWING_CHOP = {
            full(k(0.12F, -3.0F, 0.1F, 0.1F, -0.6F, 0F, -0.2F, 0F, -7F, 0F, 0.28F, 0.10F, 50, 0, -10), -0.24F, -0.38F, 0.18F),
            full(k(0.50F, -0.6F, -0.1F, 0F, 0.3F, 0F, -0.2F, 0F, 10F, -0.05F, -0.05F, -0.25F, -40, 0, 5), 0.22F, 0.48F, 0.58F),
            full(k(0.85F, -0.5F, -0.1F, 0F, 0.3F, 0F, -0.2F, 0F, 7F, -0.05F, -0.05F, -0.25F, -40, 0, 5), 0.10F, 0.22F, 0.28F)};
    /** Combo step 4: pull back and thrust. */
    public static final Key[] SWING_THRUST = {
            full(k(0.15F, -1.3F, 0.2F, 0.1F, -0.4F, 0F, -0.2F, 0.45F, -5F, 0.05F, 0.08F, 0.15F, -30, 0, 0), -0.12F, -0.3F, 0.18F),
            full(k(0.45F, -1.6F, -0.05F, 0F, 0.4F, 0F, -0.2F, -0.35F, 8F, -0.10F, 0.12F, -0.40F, -35, 0, 0), 0.15F, 0.35F, -0.28F),
            full(k(0.85F, -1.55F, -0.05F, 0F, 0.4F, 0F, -0.2F, -0.35F, 5F, -0.10F, 0.12F, -0.40F, -35, 0, 0), 0.07F, 0.12F, -0.12F)};
    // ---- bare hands: boxing ----
    /** Loose guard, fists by the chin. Held (t = 0.5) while you've been punching. */
    public static final Key[] BOX_GUARD = {
            k(0.50F, -1.15F, -0.35F, 0F, -1.25F, 0.40F, 0F, 0.15F, 2F, 0, 0, 0, 0, 0, 0)};
    public static final Key[] JAB = {
            full(k(0.12F, -1.1F, -0.3F, 0F, -1.2F, 0.4F, 0F, 0.3F, -1F, -0.08F, 0.04F, 0.08F, -20, -30, 15), 0.04F, 0.2F, -0.25F),
            full(k(0.38F, -1.62F, 0.28F, 0F, -1.2F, 0.4F, 0F, -0.35F, 7F, 0F, -0.08F, -0.18F, -55, 8, 0), 0.08F, -0.45F, 0.35F),
            full(k(0.75F, -1.6F, 0.24F, 0F, -1.2F, 0.4F, 0F, -0.3F, 6F, 0F, -0.08F, -0.18F, -55, 8, 0), 0.06F, -0.4F, 0.3F)};
    public static final Key[] CROSS = {
            full(k(0.12F, -1.2F, -0.4F, 0F, -0.75F, 0.1F, -0.1F, -0.45F, -3F, 0F, 0F, 0F, 0, 0, 0), 0.02F, -0.3F, 0.3F),
            full(k(0.38F, -1.1F, -0.45F, 0F, -1.62F, -0.62F, 0F, 0.75F, 11F, 0F, 0F, 0F, 0, 0, 0), 0.12F, -0.5F, 0.5F),
            full(k(0.75F, -1.1F, -0.45F, 0F, -1.6F, -0.56F, 0F, 0.68F, 9F, 0F, 0F, 0F, 0, 0, 0), 0.1F, -0.45F, 0.45F)};
    public static final Key[] HOOK = {
            full(k(0.15F, -1.1F, 0.95F, 0.1F, -1.2F, 0.4F, 0F, 0.75F, 0F, 0F, 0F, 0F, 0, 0, 0), 0.08F, 0.3F, -0.3F),
            full(k(0.42F, -1.5F, -0.8F, 0F, -1.2F, 0.4F, 0F, -0.8F, 7F, 0F, 0F, 0F, 0, 0, 0), 0.1F, -0.35F, 0.4F),
            full(k(0.75F, -1.45F, -0.95F, 0F, -1.2F, 0.4F, 0F, -0.95F, 6F, 0F, 0F, 0F, 0, 0, 0), 0.1F, -0.35F, 0.38F)};
    public static final Key[] UPPERCUT = {
            full(k(0.18F, -1.15F, -0.4F, 0F, 0.1F, 0.15F, -0.1F, -0.55F, 10F, 0F, 0F, 0F, 0, 0, 0), 0.25F, -0.45F, 0.3F),
            full(k(0.45F, -1F, -0.45F, 0F, -2.45F, 0.15F, 0F, 0.55F, -9F, 0F, 0F, 0F, 0, 0, 0), -0.18F, -0.2F, 0.35F),
            full(k(0.78F, -1F, -0.45F, 0F, -2.6F, 0.15F, 0F, 0.6F, -8F, 0F, 0F, 0F, 0, 0, 0), -0.16F, -0.2F, 0.32F)};
    /** Jab, cross, hook, uppercut. Bare fists and worn gauntlets only (movesets/fist.json, gauntlet.json). */
    public static final Key[][] FIST_COMBO = {JAB, CROSS, HOOK, UPPERCUT};

    // ---- tools and other items: each family swings its own way ----
    /** Pickaxe: up over the shoulder, a short hard pick down. */
    public static final Key[] PICK = {
            k(0.15F, -2.70F, 0.20F, 0.2F, -0.40F, 0F, -0.1F, 0.15F, -2F, 0.05F, 0.20F, 0.10F, 45, 10, -5),
            k(0.45F, -0.90F, -0.10F, 0F, -0.20F, 0F, -0.1F, -0.10F, 6F, 0F, -0.02F, -0.15F, -45, 0, 5),
            k(0.75F, -0.95F, -0.10F, 0F, -0.20F, 0F, -0.1F, -0.10F, 5F, 0F, -0.02F, -0.15F, -45, 0, 5)};
    /** Axe: a heavy two-step, big wind-up chop then a rising backhand. */
    public static final Key[] AXE_CHOP = {
            full(k(0.16F, -2.85F, 0.55F, 0.35F, -1.45F, 0.25F, -0.35F, 0.35F, -8F, 0.22F, 0.24F, -0.02F, 42, 30, -28), -0.2F, -0.35F, 0.18F),
            full(k(0.46F, -0.62F, -0.82F, 0.08F, -0.40F, -0.25F, -0.10F, -0.55F, 13F, -0.24F, -0.04F, -0.18F, -52, -42, 28), 0.18F, 0.34F, 0.45F),
            full(k(0.78F, -0.55F, -0.78F, 0.08F, -0.34F, -0.20F, -0.10F, -0.50F, 9F, -0.22F, -0.02F, -0.16F, -48, -40, 25), 0.08F, 0.16F, 0.22F)};
    /** Overhead log chop, with the off hand bracing the haft through the strike. */
    public static final Key[] AXE_LOG_CHOP = {
            full(k(0.16F, -3.05F, 0.05F, 0.12F, -2.05F, 0.12F, -0.15F, 0F, -9F, 0.04F, 0.30F, -0.08F, 58, 4, -8), -0.3F, -0.42F, 0.28F),
            full(k(0.46F, -0.42F, -0.10F, 0F, -0.86F, -0.08F, 0F, 0F, 17F, -0.02F, -0.02F, -0.26F, -48, -4, 4), 0.3F, 0.55F, 0.68F),
            full(k(0.80F, -0.38F, -0.10F, 0F, -0.72F, -0.05F, 0F, 0F, 12F, -0.02F, -0.02F, -0.23F, -42, -4, 4), 0.12F, 0.25F, 0.35F)};
    /** Sprinting axe attack: a broad horizontal sweep with the torso carrying through. */
    public static final Key[] AXE_SPRINT = {
            full(k(0.14F, -1.90F, 1.12F, 0.30F, -0.95F, 0.48F, -0.20F, 0.58F, -8F, 0.24F, 0.14F, 0.04F, 8, 48, -25), -0.1F, -0.25F, 0.14F),
            full(k(0.44F, -1.18F, -1.10F, 0.04F, -0.35F, -0.45F, -0.08F, -0.78F, 14F, -0.34F, -0.04F, -0.16F, -5, -62, 38), 0.14F, 0.25F, -0.22F),
            full(k(0.80F, -1.05F, -1.02F, 0.04F, -0.30F, -0.40F, -0.08F, -0.70F, 10F, -0.30F, -0.02F, -0.14F, -5, -58, 34), 0.06F, 0.1F, -0.08F)};
    /** Bare-hand block/entity interaction: reach with an open hand, then ease it back. */
    public static final Key[] INTERACT = {
            k(0.12F, -0.78F, -0.18F, 0.12F, -0.25F, 0.10F, -0.05F, 0.08F, -2F, 0.08F, -0.01F, -0.12F, -32, -4, 14),
            k(0.42F, -1.15F, -0.06F, 0.02F, -0.42F, 0.02F, -0.04F, -0.08F, 3F, 0.03F, 0.02F, -0.48F, -48, 0, 4),
            k(0.78F, -1.02F, -0.05F, 0.02F, -0.34F, 0.02F, -0.04F, -0.06F, 2F, 0.01F, 0.01F, -0.30F, -26, 0, 2)};
    public static final Key[][] AXE = {AXE_CHOP, SWING_BACK};
    /**
     * Shovel: both hands on the shaft (off hand reaching across), lean in and drive it down and
     * forward with bent knees, then lever the scoop up. Low and two-handed, never above the chest.
     */
    public static final Key[] SHOVEL = {
            k(0.18F, -0.35F, -0.20F, 0.05F, -0.85F, 0.55F, 0F, 0.20F, 3F, 0F, -0.10F, 0.05F, -20, 0, 0),
            k(0.42F, -0.85F, -0.25F, 0F, -0.70F, 0.55F, 0F, -0.10F, 12F, 0F, -0.05F, -0.30F, -35, 0, 0),
            k(0.64F, -1.15F, -0.20F, 0F, -0.95F, 0.50F, 0F, 0F, 5F, 0F, 0.12F, -0.20F, 15, 0, 0),
            k(0.86F, -1.10F, -0.20F, 0F, -0.90F, 0.50F, 0F, 0F, 4F, 0F, 0.12F, -0.20F, 15, 0, 0)};
    /** Hoe: reach out and rake back toward you. */
    public static final Key[] HOE = {
            k(0.20F, -1.55F, 0.30F, 0F, -0.30F, 0F, -0.1F, 0.20F, 5F, 0.05F, 0.05F, -0.35F, -10, 15, 0),
            k(0.55F, -0.80F, -0.10F, 0F, -0.30F, 0F, -0.1F, -0.10F, 1F, 0F, -0.08F, 0.05F, -35, -5, 0),
            k(0.80F, -0.80F, -0.10F, 0F, -0.30F, 0F, -0.1F, -0.10F, 1F, 0F, -0.08F, 0.05F, -35, -5, 0)};
    /** Trident: a straight spear thrust. */
    public static final Key[] STAB = {
            k(0.18F, -1.40F, 0.30F, 0.1F, -0.60F, 0.2F, 0F, 0.45F, -3F, 0.05F, 0.05F, 0.20F, -70, 0, 0),
            k(0.42F, -1.62F, -0.05F, 0F, -0.30F, 0.2F, 0F, -0.30F, 8F, -0.08F, 0.08F, -0.50F, -80, 0, 0),
            k(0.78F, -1.60F, -0.05F, 0F, -0.30F, 0.2F, 0F, -0.30F, 7F, -0.08F, 0.08F, -0.50F, -80, 0, 0)};
    /** Blocks and other placeables: a short push forward to set it down. */
    public static final Key[] PLACE = {
            k(0.15F, -0.90F, 0F, 0F, -0.10F, 0F, -0.1F, 0F, 0F, 0F, 0F, 0.05F, 5, 0, 0),
            k(0.40F, -1.35F, -0.10F, 0F, -0.10F, 0F, -0.1F, -0.05F, 3F, -0.05F, 0F, -0.20F, -15, -10, 0),
            k(0.70F, -1.30F, -0.10F, 0F, -0.10F, 0F, -0.1F, -0.05F, 2F, -0.05F, 0F, -0.20F, -15, -10, 0)};
    /** Fishing rod: lift back, flick out. */
    public static final Key[] FLICK = {
            k(0.20F, -2.40F, 0F, 0.1F, -0.30F, 0F, -0.1F, 0.10F, -3F, 0F, 0.22F, 0.10F, 40, 0, 0),
            k(0.42F, -1.30F, 0F, 0F, -0.30F, 0F, -0.1F, -0.10F, 4F, 0F, 0.02F, -0.15F, -25, 0, 0),
            k(0.75F, -1.25F, 0F, 0F, -0.30F, 0F, -0.1F, -0.10F, 3F, 0F, 0.02F, -0.15F, -25, 0, 0)};
    /** Anything else: a light wrist tap. */
    public static final Key[] TAP = {
            k(0.15F, -0.80F, 0.15F, 0F, -0.10F, 0F, -0.1F, 0.05F, 0F, 0.02F, 0.05F, 0.05F, 10, 0, 0),
            k(0.40F, -1.25F, -0.15F, 0F, -0.10F, 0F, -0.1F, -0.05F, 2F, -0.04F, -0.02F, -0.12F, -20, -5, 0),
            k(0.70F, -1.20F, -0.15F, 0F, -0.10F, 0F, -0.1F, -0.05F, 2F, -0.04F, -0.02F, -0.12F, -20, -5, 0)};

    // Individual placement silhouettes for the new Skywood blocks and sapling.
    public static final Key[] PLACE_SKYWOOD_STRIPPED_LOG = placement(-0.32F, 0.18F, -3F, 8F);
    public static final Key[] PLACE_SKYWOOD_WOOD = placement(-0.20F, 0.25F, -2F, 14F);
    public static final Key[] PLACE_SKYWOOD_STRIPPED_WOOD = placement(-0.10F, 0.14F, -4F, 20F);
    public static final Key[] PLACE_SKYWOOD_SLAB = placement(0.15F, 0.10F, -1F, 28F);
    public static final Key[] PLACE_SKYWOOD_STAIRS = placement(0.25F, 0.22F, 2F, 35F);
    public static final Key[] PLACE_SKYWOOD_FENCE = placement(-0.18F, 0.30F, -2F, 44F);
    public static final Key[] PLACE_SKYWOOD_FENCE_GATE = placement(-0.28F, 0.35F, -5F, 52F);
    public static final Key[] PLACE_SKYWOOD_DOOR = placement(0.34F, 0.38F, 4F, 60F);
    public static final Key[] PLACE_SKYWOOD_TRAPDOOR = placement(0.18F, 0.12F, 1F, 68F);
    public static final Key[] PLACE_SKYWOOD_BUTTON = placement(-0.40F, 0.08F, -6F, 76F);
    public static final Key[] PLACE_SKYWOOD_PRESSURE_PLATE = placement(0.42F, 0.09F, 6F, 84F);
    public static final Key[] PLACE_SKYWOOD_SAPLING = placement(0.05F, 0.04F, 0F, 92F);
    public static final Key[] PLACE_BAOBAB_STRIPPED_LOG = placement(0.22F, 0.20F, -4F, 101F);
    public static final Key[] PLACE_BAOBAB_WOOD = placement(0.12F, 0.28F, -2F, 109F);
    public static final Key[] PLACE_BAOBAB_STRIPPED_WOOD = placement(0.32F, 0.16F, -5F, 117F);
    public static final Key[] PLACE_BAOBAB_SLAB = placement(-0.12F, 0.11F, -2F, 125F);
    public static final Key[] PLACE_BAOBAB_STAIRS = placement(-0.22F, 0.25F, 2F, 133F);
    public static final Key[] PLACE_BAOBAB_FENCE = placement(0.18F, 0.33F, -3F, 141F);
    public static final Key[] PLACE_BAOBAB_FENCE_GATE = placement(0.28F, 0.40F, -6F, 149F);
    public static final Key[] PLACE_BAOBAB_DOOR = placement(-0.34F, 0.42F, 5F, 157F);
    public static final Key[] PLACE_BAOBAB_TRAPDOOR = placement(-0.18F, 0.14F, 2F, 165F);
    public static final Key[] PLACE_BAOBAB_BUTTON = placement(0.40F, 0.06F, -7F, 173F);
    public static final Key[] PLACE_BAOBAB_PRESSURE_PLATE = placement(-0.42F, 0.07F, 7F, 181F);
    public static final Key[] PLACE_BAOBAB_SAPLING = placement(-0.05F, 0.05F, 0F, 189F);
    public static final Key[] USE_BOND_CRYSTAL = placement(-0.31F, 0.26F, -4F, 204F);
    public static final Key[] USE_LEATHER_SATCHEL = placement(0.08F, 0.13F, -2F, 196F);
    public static final Key[] USE_HUNTERS_PACK = placement(-0.12F, 0.19F, -3F, 208F);
    public static final Key[] USE_RANK_PACK = placement(-0.24F, 0.30F, -5F, 222F);
    public static final Key[] USE_STILLWATER_DRAUGHT = placement(-0.18F, 0.12F, -2F, 170F);
    // Guardian tokens (§28c): the scale is pressed to the ground, the shell raised high, the fang thrown out ahead.
    public static final Key[] USE_SHELL_SCALE = {
            k(0.18F, -1.5F, -0.2F, 0F, -1.5F, 0.2F, 0F, 0F, -4F, 0F, 0.04F, 0.06F, 10, 0, 0),
            full(k(0.55F, -0.55F, -0.25F, 0F, -0.55F, 0.25F, 0F, 0F, 24F, 0F, 0.26F, -0.08F, 0, 0, 0), 0.7F, 0.7F, 0.9F),
            full(k(0.85F, -0.6F, -0.22F, 0F, -0.6F, 0.22F, 0F, 0F, 22F, 0F, 0.24F, -0.08F, 0, 0, 0), 0.7F, 0.7F, 0.85F)};
    public static final Key[] USE_WHALE_SONG = {
            k(0.20F, -1.2F, 0.1F, 0.1F, -0.3F, 0F, -0.15F, 0.1F, -2F, 0.02F, 0.03F, 0.05F, 12, 6, 0),
            full(k(0.45F, -2.7F, -0.12F, 0.1F, -0.5F, 0.2F, -0.4F, -0.1F, -12F, 0F, -0.04F, 0F, -30, 0, 0), 0.15F, 0.35F, 0F),
            full(k(0.88F, -2.75F, 0.12F, 0.18F, -0.6F, 0.2F, -0.5F, 0.12F, -13F, 0F, -0.04F, 0F, -34, 6, 0), 0.12F, 0.4F, 0F)};
    public static final Key[] USE_CLOUD_FANG = {
            k(0.20F, -2.2F, 0.6F, 0.2F, -0.9F, -0.2F, -0.1F, 0.4F, -8F, 0.1F, 0.08F, 0.14F, 26, 20, 0),
            full(k(0.36F, -1.5F, -0.25F, 0F, 0.4F, 0F, -0.3F, -0.35F, 12F, -0.06F, 0.06F, -0.26F, -16, -10, 0), 0F, 0.3F, 0.4F),
            full(k(0.72F, -1.45F, -0.2F, 0F, 0.35F, 0F, -0.25F, -0.3F, 10F, -0.05F, 0.05F, -0.22F, -12, -8, 0), 0F, 0.3F, 0.35F)};
    /** The Crag Horn: lifted to the mouth with both hands, chest out, blown down the slope. */
    public static final Key[] USE_CRAG_HORN = {
            full(k(0.16F, -1.3F, -0.5F, 0.1F, -1.2F, 0.5F, -0.1F, 0F, -6F, 0F, 0.02F, 0.06F, 8, 0, 0), 1.1F, 1.1F, 0F),
            full(k(0.40F, -1.75F, -0.62F, 0.1F, -1.6F, 0.6F, -0.1F, 0F, -12F, 0F, 0F, 0.08F, 4, 0, 0), 1.0F, 1.0F, 0.1F),
            full(k(0.85F, -1.7F, -0.58F, 0.1F, -1.55F, 0.56F, -0.1F, 0F, 6F, 0F, 0.04F, -0.1F, -6, 0, 0), 0.9F, 0.9F, 0.2F)};
    public static final Key[] USE_CLIFFROOT_TONIC = placement(-0.09F, 0.31F, -6F, 211F);
    public static final Key[] HOLD_WING_BLADE = placement(0.29F, 0.09F, 1F, 163F);
    public static final Key[] HOLD_LEGION_CORE = placement(0.03F, 0.41F, 7F, 149F);
    /** The Graveborn Edge falls like a verdict: three slow, heavy cuts, each from a different height. */
    public static final Key[][] GRAVEBORN = {AXE[0], SWING_BACK, SLAM};
    /** The Unclaimed Blade answers quicker: wide turns, a thrust to end it. */
    public static final Key[][] UNCLAIMED = {SWING, SWING_BACK, AXE[0], SWING_THRUST};
    public static final Key[] USE_BRIAR_HEARTWOOD = placement(0.14F, 0.22F, 3F, 185F);
    // Furniture: a chair is swung down by its back, the armchair heaved low with a lean, the table
    // tipped onto its legs with both arms wide, the desk set down with a deep knee bend.
    public static final Key[] PLACE_WOODEN_CHAIR = placement(0.26F, 0.18F, 3F, 38F);
    public static final Key[] PLACE_CUSHIONED_ARMCHAIR = placement(-0.36F, 0.34F, 8F, 18F);
    public static final Key[] PLACE_DINING_TABLE = placement(0.38F, 0.46F, 6F, 56F);
    public static final Key[] PLACE_WRITING_DESK = placement(-0.14F, 0.40F, 9F, 30F);
    public static final Key[] USE_REGIONAL_MAP = {
            k(0.12F, -1.35F, -0.22F, 0.06F, -0.38F, 0F, -0.12F, 0.08F, -2F, 0.14F, 0.10F, 0.02F, -18, 5, 0),
            k(0.38F, -1.72F, -0.08F, 0.02F, -0.54F, 0F, -0.08F, -0.06F, 3F, 0.18F, 0.08F, -0.12F, -45, 0, 0),
            k(0.76F, -1.55F, -0.10F, 0.02F, -0.46F, 0F, -0.08F, -0.04F, 2F, 0.16F, 0.08F, -0.10F, -38, 0, 0)};
    public static final Key[] OPEN_BACKPACK = {
            k(0.16F, -1.05F, -0.38F, 0.2F, -0.55F, 0.3F, -0.15F, 0.2F, -4F, 0.05F, 0.12F, 0.05F, -8, 8, 0),
            k(0.44F, -1.42F, -0.22F, 0.04F, -0.72F, 0.22F, -0.08F, -0.12F, 5F, 0.02F, 0.04F, -0.28F, -30, 0, 8),
            k(0.78F, -1.15F, -0.12F, 0.02F, -0.46F, 0.12F, -0.04F, -0.06F, 2F, 0.01F, 0.02F, -0.16F, -18, 0, 4)};

    private static Key[] placement(float rx, float rz, float lean, float firstPersonTurn) {
        return new Key[] {
                k(0.16F, rx - 0.25F, 0.12F, rz, -0.35F, 0F, -0.12F, 0.12F, -lean * 0.3F,
                        0.02F, 0.12F, 0.06F, firstPersonTurn * 0.5F, 0, -8),
                k(0.43F, rx + 0.42F, -0.10F, rz * 0.4F, 0.22F, 0F, -0.08F, -0.18F, lean,
                        -0.12F, 0.02F, -0.22F, -firstPersonTurn, 4, 12),
                k(0.76F, rx + 0.38F, -0.08F, rz * 0.35F, 0.20F, 0F, -0.08F, -0.16F, lean * 0.8F,
                        -0.10F, 0.02F, -0.20F, -firstPersonTurn * 0.8F, 3, 9)
        };
    }

    /** The swing for whatever is in the main hand, at this step of the chain. */
    public static Key[] forHeld(net.minecraft.world.item.ItemStack stack, int combo) {
        return forHeld(stack, combo, false, false);
    }

    /** Chooses the context-specific axe swing when logging or sprinting. */
    public static Key[] forHeld(net.minecraft.world.item.ItemStack stack, int combo, boolean choppingLog, boolean sprinting) {
        net.minecraft.world.item.Item item = stack.getItem();
        if (stack.isEmpty()) return FIST_COMBO[combo % FIST_COMBO.length];
        if (item instanceof com.projectzero.magic.CatalystItem) return MAGIC_WAND_FLICK;
        if (item == com.projectzero.registry.ModItems.WYVERN_BONE_SPEAR.get()) return STAB;
        if (item == com.projectzero.registry.ModItems.WYVERN_BONE_GREATSWORD.get()) return AXE[combo % AXE.length];
        if (item == com.projectzero.registry.ModItems.WYVERN_SADDLE.get()
                || item == com.projectzero.registry.ModMaterials.WYVERN_HIDE.get()
                || item == com.projectzero.registry.ModMaterials.WYVERN_BONE.get()) return PUSH;
        if (item == com.projectzero.registry.ModItems.GUILD_HALL_CHARTER.get()) return USE_REGIONAL_MAP;
        if (item == com.projectzero.registry.ModItems.GUILD_CHEST.get()
                || item == com.projectzero.registry.ModItems.MURAL_TABLET.get()) return PLACE_BLOCK;
        if (item == com.projectzero.shrine.ShrineContent.GRAVEBORN_EDGE.get()) return GRAVEBORN[combo % GRAVEBORN.length];
        if (item == com.projectzero.shrine.ShrineContent.UNCLAIMED_BLADE_ITEM.get()) return UNCLAIMED[combo % UNCLAIMED.length];
        if (item == com.projectzero.shrine.ShrineContent.SHELL_SCALE.get()) return USE_SHELL_SCALE;
        if (item == com.projectzero.shrine.ShrineContent.WHALE_SONG.get()) return USE_WHALE_SONG;
        if (item == com.projectzero.shrine.ShrineContent.CLOUD_FANG.get()) return USE_CLOUD_FANG;
        if (item == com.projectzero.shrine.ShrineContent.CRAG_HORN.get()) return USE_CRAG_HORN;
        if (item == com.projectzero.shrine.ShrineContent.CLIFFROOT_TONIC.get()) return USE_CLIFFROOT_TONIC;
        if (item == com.projectzero.shrine.ShrineContent.AURIETH_WING_BLADE.get()) return HOLD_WING_BLADE;
        if (item == com.projectzero.shrine.ShrineContent.LEGION_CORE.get()) return HOLD_LEGION_CORE;
        if (item instanceof net.minecraft.world.item.SwordItem) return COMBO[combo % COMBO.length];
        if (item instanceof net.minecraft.world.item.AxeItem) return choppingLog ? AXE_LOG_CHOP
                : sprinting ? AXE_SPRINT : AXE[combo % AXE.length];
        if (item instanceof net.minecraft.world.item.PickaxeItem) return PICK;
        if (item instanceof net.minecraft.world.item.ShovelItem) return SHOVEL;
        if (item instanceof net.minecraft.world.item.HoeItem) return HOE;
        if (item instanceof net.minecraft.world.item.TridentItem) return STAB;
        if (item instanceof net.minecraft.world.item.MaceItem) return SLAM;
        if (item instanceof net.minecraft.world.item.FishingRodItem) return FLICK;
        if (item instanceof com.projectzero.koi.KoiFeedItem) return SCATTER_FEED;
        if (item instanceof net.minecraft.world.item.SnowballItem || item instanceof net.minecraft.world.item.EggItem
                || item instanceof net.minecraft.world.item.EnderpearlItem || item instanceof net.minecraft.world.item.ThrowablePotionItem
                || item instanceof net.minecraft.world.item.ExperienceBottleItem) return THROW;
        if (item == com.projectzero.registry.ModNature.STRIPPED_SKYWOOD_LOG.get().asItem()) return PLACE_SKYWOOD_STRIPPED_LOG;
        if (item == com.projectzero.registry.ModNature.SKYWOOD_WOOD.get().asItem()) return PLACE_SKYWOOD_WOOD;
        if (item == com.projectzero.registry.ModNature.STRIPPED_SKYWOOD_WOOD.get().asItem()) return PLACE_SKYWOOD_STRIPPED_WOOD;
        if (item == com.projectzero.registry.ModNature.SKYWOOD_SLAB.get().asItem()) return PLACE_SKYWOOD_SLAB;
        if (item == com.projectzero.registry.ModNature.SKYWOOD_STAIRS.get().asItem()) return PLACE_SKYWOOD_STAIRS;
        if (item == com.projectzero.registry.ModNature.SKYWOOD_FENCE.get().asItem()) return PLACE_SKYWOOD_FENCE;
        if (item == com.projectzero.registry.ModNature.SKYWOOD_FENCE_GATE.get().asItem()) return PLACE_SKYWOOD_FENCE_GATE;
        if (item == com.projectzero.registry.ModNature.SKYWOOD_DOOR.get().asItem()) return PLACE_SKYWOOD_DOOR;
        if (item == com.projectzero.registry.ModNature.SKYWOOD_TRAPDOOR.get().asItem()) return PLACE_SKYWOOD_TRAPDOOR;
        if (item == com.projectzero.registry.ModNature.SKYWOOD_BUTTON.get().asItem()) return PLACE_SKYWOOD_BUTTON;
        if (item == com.projectzero.registry.ModNature.SKYWOOD_PRESSURE_PLATE.get().asItem()) return PLACE_SKYWOOD_PRESSURE_PLATE;
        if (item == com.projectzero.registry.ModNature.SKYWOOD_SAPLING.get().asItem()) return PLACE_SKYWOOD_SAPLING;
        if (item == com.projectzero.registry.ModNature.STRIPPED_BAOBAB_LOG.get().asItem()) return PLACE_BAOBAB_STRIPPED_LOG;
        if (item == com.projectzero.registry.ModNature.BAOBAB_WOOD.get().asItem()) return PLACE_BAOBAB_WOOD;
        if (item == com.projectzero.registry.ModNature.STRIPPED_BAOBAB_WOOD.get().asItem()) return PLACE_BAOBAB_STRIPPED_WOOD;
        if (item == com.projectzero.registry.ModNature.BAOBAB_SLAB.get().asItem()) return PLACE_BAOBAB_SLAB;
        if (item == com.projectzero.registry.ModNature.BAOBAB_STAIRS.get().asItem()) return PLACE_BAOBAB_STAIRS;
        if (item == com.projectzero.registry.ModNature.BAOBAB_FENCE.get().asItem()) return PLACE_BAOBAB_FENCE;
        if (item == com.projectzero.registry.ModNature.BAOBAB_FENCE_GATE.get().asItem()) return PLACE_BAOBAB_FENCE_GATE;
        if (item == com.projectzero.registry.ModNature.BAOBAB_DOOR.get().asItem()) return PLACE_BAOBAB_DOOR;
        if (item == com.projectzero.registry.ModNature.BAOBAB_TRAPDOOR.get().asItem()) return PLACE_BAOBAB_TRAPDOOR;
        if (item == com.projectzero.registry.ModNature.BAOBAB_BUTTON.get().asItem()) return PLACE_BAOBAB_BUTTON;
        if (item == com.projectzero.registry.ModNature.BAOBAB_PRESSURE_PLATE.get().asItem()) return PLACE_BAOBAB_PRESSURE_PLATE;
        if (item == com.projectzero.registry.ModNature.BAOBAB_SAPLING.get().asItem()) return PLACE_BAOBAB_SAPLING;
        if (item == com.projectzero.registry.ModItems.BOND_CRYSTAL.get()) return USE_BOND_CRYSTAL;
        if (item == com.projectzero.registry.ModItems.LEATHER_SATCHEL.get()) return USE_LEATHER_SATCHEL;
        if (item == com.projectzero.registry.ModItems.HUNTERS_PACK.get()) return USE_HUNTERS_PACK;
        if (item == com.projectzero.registry.ModItems.RANK_PACK.get()) return USE_RANK_PACK;
        if (item == com.projectzero.registry.ModItems.STILLWATER_DRAUGHT.get()) return USE_STILLWATER_DRAUGHT;
        if (item == com.projectzero.registry.ModMaterials.BRIAR_HEARTWOOD.get()) return USE_BRIAR_HEARTWOOD;
        if (item == com.projectzero.registry.ModItems.REGIONAL_MAP.get()) return USE_REGIONAL_MAP;
        if (item == com.projectzero.registry.ModFurniture.WOODEN_CHAIR.get().asItem()) return PLACE_WOODEN_CHAIR;
        if (item == com.projectzero.registry.ModFurniture.CUSHIONED_ARMCHAIR.get().asItem()) return PLACE_CUSHIONED_ARMCHAIR;
        if (item == com.projectzero.registry.ModFurniture.DINING_TABLE.get().asItem()) return PLACE_DINING_TABLE;
        if (item == com.projectzero.registry.ModFurniture.WRITING_DESK.get().asItem()) return PLACE_WRITING_DESK;
        if (item instanceof net.minecraft.world.item.BlockItem) return PLACE;
        return TAP;
    }

    /** The blade combo, in order. Spamming walks through it; a pause resets to the first slash. */
    public static final Key[][] COMBO = {SWING, SWING_BACK, SWING_CHOP, SWING_THRUST};

    /**
     * Joint bends per key, as {main elbow, off elbow, knees} in radians (elbow + = forearm forward,
     * knee + = shin back). Wind-ups coil the arm; strikes snap it straight; casts stay loose.
     */
    // ---- Magic (MAGIC-COMBAT-PLAN §9c): wand flick chain, staff charge and thrust, wards. ----
    // Wand snap: wrist cocks back and the elbow coils, flick forward, arm held out, return low.
    public static final Key[] MAGIC_WAND_OPEN = {
            k(0.30F, -1.15F, 0.55F, 0.2F, -0.45F, -0.2F, -0.1F, 0.25F, -3F, 0.08F, 0.04F, 0.08F, 14, 22, 0),
            k(0.80F, -1.15F, 0.55F, 0.2F, -0.45F, -0.2F, -0.1F, 0.25F, -3F, 0.08F, 0.04F, 0.08F, 14, 22, 0)};
    public static final Key[] MAGIC_WAND_FLICK = {
            k(0.12F, -1.15F, 0.55F, 0.2F, -0.45F, -0.2F, -0.1F, 0.25F, -3F, 0.08F, 0.04F, 0.08F, 14, 22, 0),
            k(0.30F, -1.68F, -0.12F, 0F, -0.3F, -0.1F, -0.1F, -0.18F, 4F, -0.05F, 0.02F, -0.16F, -9, -8, 0),
            k(0.62F, -1.52F, -0.08F, 0.05F, -0.3F, -0.1F, -0.1F, -0.12F, 3F, -0.03F, 0.01F, -0.1F, -5, -5, 0)};
    // Chain hit 2: a backhand flick across the body.
    public static final Key[] MAGIC_WAND_BACKHAND = {
            k(0.12F, -1.3F, -0.75F, -0.15F, -0.35F, 0.1F, -0.1F, -0.3F, -2F, -0.06F, 0.04F, 0.06F, -8, -25, 10),
            k(0.30F, -1.6F, 0.45F, 0.15F, -0.3F, 0.0F, -0.1F, 0.25F, 4F, 0.06F, 0.02F, -0.14F, 8, 18, -6),
            k(0.62F, -1.5F, 0.4F, 0.12F, -0.3F, 0.0F, -0.1F, 0.2F, 3F, 0.04F, 0.01F, -0.1F, 5, 12, -4)};
    // Chain hit 3: a two-handed push that throws the split shot.
    public static final Key[] MAGIC_WAND_PUSH = {
            full(k(0.16F, -0.9F, 0.25F, 0.1F, -0.9F, -0.25F, -0.1F, 0F, -5F, 0F, 0.08F, 0.12F, 20, 0, 0), -0.08F, 0.15F, -0.05F),
            full(k(0.36F, -1.7F, -0.18F, 0F, -1.7F, 0.18F, 0F, 0F, 7F, 0F, 0.02F, -0.22F, -12, 0, 0), 0.1F, -0.1F, 0.28F),
            full(k(0.66F, -1.6F, -0.15F, 0F, -1.6F, 0.15F, 0F, 0F, 5F, 0F, 0.01F, -0.16F, -8, 0, 0), 0.06F, -0.05F, 0.18F)};
    // Wand charge: arm out pointing, off-hand open beside it, weight settling as the circle grows.
    public static final Key[] MAGIC_WAND_CHARGE = {
            full(k(0.006F, -1.55F, -0.05F, 0.02F, -0.85F, 0.35F, -0.2F, 0.08F, -2F, 0F, 0.02F, -0.12F, -4, -2, 0), 0.04F, 0.12F, -0.06F),
            full(k(0.70F, -1.55F, -0.05F, 0.02F, -0.95F, 0.38F, -0.22F, 0.08F, -3F, 0F, 0.02F, -0.12F, -4, -2, 0), 0.06F, 0.16F, -0.08F)};
    // Staff charged cast: back foot steps back, staff swings forward, off-hand rises palm-out by the head.
    public static final Key[] MAGIC_STAFF_OPEN = {
            full(k(0.35F, -1.05F, 0.3F, 0.05F, -1.55F, 0.35F, -0.1F, 0.2F, -4F, 0.05F, 0.1F, 0.05F, 10, 10, 0), -0.05F, 0.28F, -0.18F),
            full(k(0.80F, -1.05F, 0.3F, 0.05F, -1.55F, 0.35F, -0.1F, 0.2F, -4F, 0.05F, 0.1F, 0.05F, 10, 10, 0), -0.05F, 0.28F, -0.18F)};
    public static final Key[] MAGIC_STAFF_CHARGE = {
            full(k(0.006F, -1.35F, 0.15F, 0.03F, -1.75F, 0.45F, -0.12F, 0.18F, -5F, 0.03F, 0.08F, -0.02F, 6, 6, 0), -0.1F, 0.32F, -0.22F),
            full(k(0.70F, -1.38F, 0.15F, 0.03F, -1.8F, 0.48F, -0.12F, 0.18F, -6F, 0.03F, 0.08F, -0.02F, 6, 6, 0), -0.12F, 0.36F, -0.26F)};
    // Release: a forward lunge of the staff, recoil, held thrust while the head smokes.
    public static final Key[] MAGIC_STAFF_THRUST = {
            full(k(0.10F, -1.35F, 0.15F, 0.03F, -1.75F, 0.45F, -0.12F, 0.18F, -5F, 0.03F, 0.08F, -0.02F, 6, 6, 0), -0.1F, 0.32F, -0.22F),
            full(k(0.26F, -1.72F, -0.05F, 0F, -1.55F, 0.2F, 0F, -0.1F, 9F, -0.02F, 0F, -0.32F, -14, 0, 0), 0.14F, -0.3F, 0.4F),
            full(k(0.66F, -1.62F, -0.04F, 0F, -1.5F, 0.18F, 0F, -0.08F, 6F, -0.01F, 0F, -0.24F, -10, 0, 0), 0.08F, -0.18F, 0.26F)};
    // Backlash: the circle cracks and the caster stumbles back, arms flung.
    public static final Key[] MAGIC_BACKLASH = {
            full(k(0.18F, -0.5F, 0.2F, 0.65F, -0.5F, -0.2F, -0.65F, 0F, -12F, 0.05F, 0.12F, 0.2F, 25, 0, -15), -0.18F, 0.25F, -0.12F),
            full(k(0.70F, -0.35F, 0.1F, 0.45F, -0.35F, -0.1F, -0.45F, 0F, -6F, 0.03F, 0.06F, 0.1F, 12, 0, -8), -0.08F, 0.12F, -0.05F)};
    // Generic slot snap: the off-hand pushes the spell out while the catalyst stays ready.
    public static final Key[] MAGIC_SNAP = {
            k(0.14F, -0.7F, 0.25F, 0.1F, -0.9F, 0.45F, -0.1F, 0.25F, -3F, 0.05F, 0.03F, 0.08F, 8, 10, 0),
            k(0.32F, -0.75F, 0.2F, 0.1F, -1.7F, 0.1F, 0F, -0.3F, 5F, -0.05F, 0F, -0.12F, -6, -6, 0),
            k(0.66F, -0.7F, 0.2F, 0.1F, -1.6F, 0.1F, 0F, -0.25F, 4F, -0.04F, 0F, -0.1F, -4, -4, 0)};
    // Blink: body tucks and leans into the streak.
    public static final Key[] MAGIC_BLINK = {
            full(k(0.15F, 0.6F, 0F, 0.3F, 0.6F, 0F, -0.3F, 0F, 14F, 0F, -0.1F, 0.08F, -18, 0, 0), 0.15F, -0.2F, 0.25F),
            full(k(0.65F, 0.2F, 0F, 0.2F, 0.2F, 0F, -0.2F, 0F, 6F, 0F, -0.04F, 0.02F, -8, 0, 0), 0.06F, -0.08F, 0.1F)};
    // Repulse: both palms shove outward, wide.
    public static final Key[] MAGIC_REPULSE = {
            k(0.16F, -0.8F, 0.4F, 0.15F, -0.8F, -0.4F, -0.15F, 0F, -5F, 0F, 0.08F, 0.12F, 18, 0, 0),
            k(0.32F, -1.5F, -0.35F, -0.3F, -1.5F, 0.35F, 0.3F, 0F, 8F, 0F, 0F, -0.25F, -10, 0, 0),
            k(0.66F, -1.45F, -0.35F, -0.3F, -1.45F, 0.35F, 0.3F, 0F, 6F, 0F, 0F, -0.2F, -8, 0, 0)};
    // Ward: off-hand palm pushed out, catalyst held low; impacts jolt it (client adds the jolt).
    public static final Key[] MAGIC_WARD = {
            full(k(0.003F, -0.55F, 0.25F, 0.1F, -1.55F, 0.28F, -0.05F, -0.15F, -2F, -0.05F, -0.04F, 0.1F, 0, -15, 10), 0.02F, 0.1F, -0.08F),
            full(k(0.70F, -0.55F, 0.25F, 0.1F, -1.55F, 0.28F, -0.05F, -0.15F, -2F, -0.05F, -0.04F, 0.1F, 0, -15, 10), 0.02F, 0.1F, -0.08F)};
    // Perfect Ward: a sharp palm snap.
    public static final Key[] MAGIC_WARD_PERFECT = {
            k(0.12F, -0.55F, 0.25F, 0.1F, -1.75F, 0.0F, 0F, -0.3F, 5F, -0.1F, -0.02F, -0.1F, -6, -20, 10),
            k(0.60F, -0.55F, 0.25F, 0.1F, -1.6F, 0.15F, 0F, -0.22F, 3F, -0.07F, -0.02F, -0.05F, -3, -15, 8)};
    // Ward Break: the shell bursts and the caster is knocked off balance.
    public static final Key[] MAGIC_WARD_BREAK = {
            full(k(0.15F, -0.3F, 0.2F, 0.4F, -0.6F, -0.3F, -0.55F, 0.2F, -14F, 0.02F, 0.15F, 0.2F, 25, 10, -20), -0.2F, 0.3F, -0.15F),
            full(k(0.70F, -0.25F, 0.15F, 0.3F, -0.45F, -0.2F, -0.4F, 0.1F, -8F, 0.01F, 0.08F, 0.1F, 12, 5, -10), -0.1F, 0.15F, -0.06F)};

    // ---- Souls melee overhaul (§26a). Generated by tools/anim/souls_poses.py. ----
    public static final Key[] HEAVY_SLASH_1 = {
            full(k(0.12F, -2.6F, 0.7F, 0.5F, -3.41F, -1.01F, 0.46F, 0.75F, -5F, 0.25F, 0.25F, 0.1F, 40, 35, -35), -0.12F, 0.3F, -0.3F),
            full(k(0.34F, -2.85F, 0.8F, 0.55F, -3.32F, -0.8F, 0.51F, 0.95F, -8F, 0.3F, 0.35F, 0.15F, 50, 45, -40), -0.18F, 0.38F, -0.42F),
            full(k(0.46F, -0.25F, -0.6F, 0.15F, -0.98F, 0.25F, 1.09F, -0.75F, 14F, -0.25F, -0.3F, -0.1F, -45, -55, 40), 0.32F, 0.45F, -0.58F),
            full(k(0.62F, 0.3F, -0.85F, 0.1F, -0.92F, 0.48F, 1.19F, -1.05F, 13F, -0.3F, -0.4F, -0.05F, -60, -65, 40), 0.3F, 0.42F, -0.52F),
            full(k(0.88F, -0.25F, -0.45F, 0.1F, -0.76F, 0.23F, 0.96F, -0.45F, 5F, -0.15F, -0.2F, 0F, -30, -35, 25), 0.12F, 0.2F, -0.25F)};
    public static final Key[] HEAVY_SLASH_2 = {
            full(k(0.12F, 0.3F, -0.9F, 0.1F, 0.82F, -1.54F, 0F, -1.1F, 9F, -0.3F, -0.4F, 0F, -55, -60, 40), 0.25F, 0.4F, -0.48F),
            full(k(0.32F, 0.45F, -1F, 0.1F, 0.85F, -1.52F, 0.01F, -1.25F, 11F, -0.35F, -0.45F, 0F, -60, -65, 40), 0.3F, 0.45F, -0.52F),
            full(k(0.46F, -1.55F, 0.7F, 0.45F, 1.45F, -1.71F, 0.63F, 0.7F, -3F, 0.3F, 0.2F, 0.05F, 30, 55, -40), -0.08F, -0.35F, 0.35F),
            full(k(0.62F, -2.3F, 0.85F, 0.5F, -1.61F, 1.5F, 0.99F, 0.95F, -5F, 0.32F, 0.3F, 0.1F, 45, 60, -40), -0.12F, -0.4F, 0.4F),
            full(k(0.88F, -1.9F, 0.45F, 0.3F, -1.36F, 1.39F, 0.66F, 0.4F, 0F, 0.15F, 0.15F, 0.05F, 20, 25, -15), 0F, -0.15F, 0.15F)};
    public static final Key[] HEAVY_SPIN = {
            full(k(0.12F, 0.25F, 1.15F, 0.45F, -0.85F, 0.86F, -0.57F, 1.05F, 5F, 0.35F, -0.2F, 0.05F, -20, 70, -20), 0.12F, 0.45F, -0.4F),
            full(k(0.3F, 0.3F, 1.25F, 0.5F, -0.85F, 0.66F, -0.55F, 1.2F, 7F, 0.4F, -0.2F, 0.05F, -20, 80, -20), 0.15F, 0.5F, -0.45F),
            full(k(0.4F, -0.45F, 0.2F, 0.95F, -1.31F, 1.08F, -0.03F, 0.1F, 10F, 0F, -0.15F, -0.15F, 0, -10, -10), 0.18F, 0.3F, -0.3F),
            full(k(0.6F, -0.45F, 0.15F, 0.95F, -1.31F, 1.08F, -0.03F, 0.05F, 10F, -0.3F, -0.15F, -0.1F, 0, -70, 10), 0.18F, 0.3F, -0.3F),
            full(k(0.86F, 0.15F, -0.5F, 0.15F, -0.77F, 1.36F, -0.09F, -0.5F, 6F, -0.15F, -0.25F, 0F, -30, -40, 20), 0.12F, 0.25F, -0.25F)};
    public static final Key[] HEAVY_CHARGE = {
            full(k(0.06F, -2.7F, 0.3F, 0.3F, -3.58F, -0.58F, -0.83F, 0.4F, -8F, 0.15F, 0.35F, 0.2F, 50, 15, -15), -0.15F, 0.45F, -0.45F),
            full(k(0.2F, -3.05F, 0.3F, 0.3F, -3.66F, -0.96F, -1.02F, 0.45F, -11F, 0.15F, 0.45F, 0.25F, 65, 15, -15), -0.22F, 0.55F, -0.5F),
            full(k(1F, -3.05F, 0.3F, 0.3F, -3.68F, -0.96F, -1.02F, 0.45F, -11F, 0.15F, 0.45F, 0.25F, 65, 15, -15), -0.22F, 0.55F, -0.5F)};
    public static final Key[] HEAVY_SLAM = {
            full(k(0.1F, -2.95F, 0.25F, 0.3F, 1.12F, -0.9F, 0.61F, 0.4F, -9F, 0.15F, 0.45F, 0.2F, 60, 10, -10), -0.2F, 0.5F, -0.45F),
            full(k(0.36F, -3.1F, 0.1F, 0.2F, 1.2F, -0.89F, 0.66F, 0.2F, -12F, 0.1F, 0.5F, 0.25F, 70, 5, -5), -0.25F, 0.55F, -0.55F),
            full(k(0.46F, -0.05F, -0.1F, 0.05F, 1F, -1.78F, -0.06F, -0.1F, 24F, 0F, -0.45F, -0.1F, -80, 0, 0), 0.55F, 0.65F, -0.7F),
            full(k(0.7F, 0.05F, -0.1F, 0.05F, 1F, -1.78F, -0.06F, -0.1F, 22F, 0F, -0.45F, -0.1F, -78, 0, 0), 0.5F, 0.62F, -0.68F),
            full(k(0.92F, -0.35F, -0.1F, 0.05F, 1.14F, -2.02F, 0F, 0F, 8F, 0F, -0.2F, 0F, -35, 0, 0), 0.18F, 0.25F, -0.3F)};
    public static final Key[] FLAT_BLADE_GUARD = {
            full(k(0.25F, -0.7F, -1.25F, 0.15F, -2.06F, 1.29F, 0F, -0.2F, -3F, -0.1F, 0.1F, 0.05F, 15, -75, 75), -0.05F, 0.35F, -0.25F),
            full(k(1F, -0.7F, -1.25F, 0.15F, -2.06F, 1.29F, 0F, -0.2F, -3F, -0.1F, 0.1F, 0.05F, 15, -75, 75), -0.05F, 0.35F, -0.25F)};
    public static final Key[] LIGHT_THRUST = {
            full(k(0.15F, 0.55F, 0.25F, 0.15F, -0.6F, -0.3F, -0.1F, 0.55F, -3F, 0.05F, -0.05F, 0.3F, 0, 0, 0), 0F, 0.3F, -0.15F),
            full(k(0.4F, -0.3F, -0.05F, 0F, 0.35F, 0.1F, -0.15F, -0.5F, 14F, 0F, 0F, -0.4F, 0, 0, 0), 0.12F, 0.45F, -0.65F),
            full(k(0.7F, -0.25F, -0.05F, 0F, 0.3F, 0.1F, -0.15F, -0.45F, 12F, 0F, 0F, -0.38F, 0, 0, 0), 0.1F, 0.42F, -0.6F)};
    public static final Key[] JUMP_ATTACK = {
            full(k(0.12F, -2.85F, 0.4F, 0.3F, -4.01F, -0.91F, 0.5F, 0.35F, -8F, 0.1F, 0.4F, 0.2F, 55, 20, -20), -0.2F, -0.7F, 0.15F),
            full(k(0.4F, 0.1F, -0.2F, 0.05F, -1.64F, 1.35F, -1.02F, -0.25F, 16F, 0F, -0.35F, -0.1F, -70, -15, 10), 0.35F, -0.3F, 0.35F),
            full(k(0.72F, 0.15F, -0.2F, 0.05F, -1.64F, 1.36F, -1.02F, -0.25F, 14F, 0F, -0.35F, -0.1F, -65, -15, 10), 0.32F, 0.35F, -0.4F)};
    public static final Key[] PLUNGE_ATTACK = {
            full(k(0.1F, -2.6F, 0.05F, 0.2F, -2.99F, -0.76F, -0.6F, 0F, -6F, 0F, 0.45F, 0.2F, 70, 0, 0), -0.15F, -0.55F, -0.25F),
            full(k(0.3F, 0.3F, -0.05F, 0.1F, -2.04F, 1.41F, -1.32F, 0F, 40F, 0F, -0.4F, -0.1F, -85, 0, 0), 0.4F, -0.65F, -0.35F),
            full(k(0.55F, 0.4F, -0.05F, 0.1F, -2.05F, 1.5F, -1.32F, 0F, 28F, 0F, -0.45F, -0.1F, -88, 0, 0), 0.55F, 0.75F, -0.85F),
            full(k(0.88F, -0.2F, -0.05F, 0.1F, -1.93F, 1.05F, -1.16F, 0F, 10F, 0F, -0.2F, 0F, -40, 0, 0), 0.25F, 0.35F, -0.45F)};
    public static final Key[] WHIP_LASH = {
            full(k(0.18F, -2.95F, 0.5F, 0.35F, -0.5F, -0.2F, -0.2F, 0.5F, -7F, 0.15F, 0.4F, 0.15F, 55, 25, -25), -0.12F, 0.3F, -0.25F),
            full(k(0.4F, -0.35F, -0.2F, 0.05F, 0.3F, 0.1F, -0.2F, -0.45F, 11F, 0F, -0.2F, -0.2F, -45, -20, 15), 0.18F, 0.35F, -0.45F),
            full(k(0.72F, -0.25F, -0.2F, 0.05F, 0.25F, 0.1F, -0.2F, -0.4F, 9F, 0F, -0.2F, -0.18F, -40, -20, 15), 0.15F, 0.3F, -0.4F)};
    public static final Key[] SCYTHE_REAP = {
            full(k(0.15F, -0.3F, 1.2F, 0.55F, -1.39F, 1.2F, -0.57F, 0.95F, 4F, 0.35F, -0.1F, 0.05F, -10, 70, -25), 0.12F, 0.45F, -0.35F),
            full(k(0.38F, -0.35F, 1.3F, 0.6F, -1.37F, 1.19F, -0.58F, 1.1F, 6F, 0.4F, -0.1F, 0.05F, -10, 80, -25), 0.15F, 0.5F, -0.4F),
            full(k(0.5F, -0.4F, -1.15F, 0.1F, 0.22F, 1.04F, 0F, -1F, 14F, -0.35F, -0.2F, -0.05F, -15, -75, 25), 0.25F, 0.3F, -0.6F),
            full(k(0.82F, -0.25F, -1F, 0.1F, -0.16F, 1.05F, 0F, -0.85F, 9F, -0.3F, -0.18F, 0F, -15, -65, 20), 0.18F, 0.25F, -0.45F)};
    public static final Key[] DAGGER_FLURRY = {
            full(k(0.1F, 0.45F, 0.3F, 0.15F, -1.2F, 0.45F, 0F, 0.4F, 0F, 0.05F, -0.05F, 0.25F, 0, 0, 0), 0F, 0.2F, -0.15F),
            full(k(0.3F, -0.3F, -0.1F, 0F, -1.25F, 0.5F, 0F, -0.35F, 8F, 0F, 0F, -0.35F, 0, 0, 0), 0F, 0.3F, -0.4F),
            full(k(0.48F, 0.4F, 0.25F, 0.15F, -1.2F, 0.45F, 0F, 0.3F, 3F, 0.05F, -0.05F, 0.2F, 0, 0, 0), 0F, 0.25F, -0.25F),
            full(k(0.66F, -0.35F, -0.2F, 0F, -1.25F, 0.5F, 0F, -0.45F, 10F, 0F, 0F, -0.4F, 0, 0, 0), 0F, 0.35F, -0.45F),
            full(k(0.86F, -0.25F, -0.15F, 0F, -1.2F, 0.45F, 0F, -0.35F, 7F, 0F, 0F, -0.35F, 0, 0, 0), 0F, 0.3F, -0.4F)};
    public static final Key[] SPEAR_SWEEP = {
            full(k(0.15F, -0.45F, 1.1F, 0.4F, 0.67F, -1.32F, 0.6F, 0.9F, 2F, 0.35F, -0.05F, 0.05F, 0, 65, -15), 0.05F, 0.4F, -0.3F),
            full(k(0.4F, -0.5F, 1.2F, 0.45F, 0.7F, -1.33F, 0.61F, 1.05F, 4F, 0.4F, -0.05F, 0.05F, 0, 75, -15), 0.08F, 0.45F, -0.35F),
            full(k(0.52F, -0.55F, -1.05F, 0.1F, 0.61F, -1.64F, 0.03F, -0.95F, 10F, -0.35F, -0.1F, -0.05F, 0, -70, 15), 0.12F, 0.3F, -0.5F),
            full(k(0.82F, -0.4F, -0.9F, 0.1F, 0.61F, -1.65F, 0.03F, -0.8F, 6F, -0.3F, -0.08F, 0F, 0, -60, 12), 0.08F, 0.25F, -0.35F)};
    public static final Key[] DODGE_ROLL = {
            full(k(0.06F, -1F, 0.1F, 0.35F, -1F, -0.1F, -0.35F, 0F, 0F, 0F, -0.4F, 0.1F, -20, 0, 0), 0.55F, -1.25F, -1.05F),
            full(k(0.8F, -1F, 0.1F, 0.35F, -1F, -0.1F, -0.35F, 0F, 0F, 0F, -0.4F, 0.1F, -20, 0, 0), 0.55F, -1.25F, -1.05F),
            full(k(0.96F, -0.4F, 0.1F, 0.25F, -0.4F, -0.1F, -0.25F, 0F, 4F, 0F, -0.15F, 0F, -10, 0, 0), 0.25F, -0.45F, 0.25F)};
    public static final Key[] BACKSTEP = {
            full(k(0.12F, -0.6F, 0.1F, 0.1F, -1.05F, 0.3F, -0.1F, 0.15F, -12F, 0F, 0.1F, 0.15F, 10, 0, 0), -0.15F, 0.45F, -0.35F),
            full(k(0.7F, -0.55F, 0.1F, 0.1F, -1F, 0.3F, -0.1F, 0.1F, -8F, 0F, 0.05F, 0.1F, 5, 0, 0), -0.1F, 0.3F, -0.25F)};

    // ---- Legendary classes and the Sword Cultivator line (§31). ----
    /** Edgesage iai: crouched with the hand on the hilt at the off hip for the long tell, then one flat draw. */
    public static final Key[] SKILL_SEVERING_DRAW = {
            full(k(0.12F, -0.55F, 0.95F, 0.25F, -0.35F, -0.45F, -0.1F, 0.55F, -10F, 0.28F, 0.05F, 0.2F, 25, 60, -20), -0.22F, -0.42F, 0.38F),
            full(k(0.34F, -0.6F, 1.05F, 0.3F, -0.35F, -0.5F, -0.1F, 0.65F, -13F, 0.32F, 0.02F, 0.24F, 28, 66, -22), -0.26F, -0.48F, 0.42F),
            full(k(0.44F, -1.55F, -1.35F, 0.1F, 0.25F, 0.2F, -0.35F, -0.8F, 16F, -0.45F, 0.02F, -0.3F, -15, -80, 30), 0.12F, -0.3F, 0.5F),
            full(k(0.76F, -1.45F, -1.3F, 0.1F, 0.25F, 0.2F, -0.3F, -0.72F, 12F, -0.4F, 0.02F, -0.26F, -12, -75, 28), 0.06F, -0.18F, 0.32F)};
    /** Edgesaint: a forehand, a backhand and a leaping overhead cut, one crescent each. */
    public static final Key[] SKILL_HEAVEN_PARTING_ARC = {
            full(k(0.1F, -2.2F, 1.1F, 0.45F, -0.6F, -0.2F, -0.15F, 0.7F, -8F, 0.3F, 0.2F, 0.06F, 35, 50, -30), -0.1F, -0.3F, 0.2F),
            full(k(0.24F, -1.35F, -1.2F, 0.05F, 0.2F, 0.1F, -0.3F, -0.7F, 12F, -0.42F, 0F, -0.25F, -15, -70, 35), 0.1F, 0.25F, -0.2F),
            full(k(0.42F, -1.4F, 1.25F, -0.15F, -0.3F, -0.1F, -0.2F, 0.75F, 10F, 0.42F, 0F, -0.2F, -12, 70, -30), 0.1F, -0.25F, 0.25F),
            full(k(0.58F, -3.05F, 0.1F, 0.1F, -2.8F, -0.1F, -0.1F, 0.05F, -14F, 0.05F, 0.35F, 0.1F, 60, 5, -8), -0.3F, -0.45F, 0.3F),
            full(k(0.72F, -0.7F, 0F, 0F, -0.65F, 0F, 0F, 0F, 16F, 0F, -0.28F, -0.25F, -72, 0, 0), 0.26F, 0.5F, 0.55F),
            full(k(0.9F, -0.75F, 0F, 0F, -0.7F, 0F, 0F, 0F, 12F, 0F, -0.24F, -0.2F, -66, 0, 0), 0.12F, 0.25F, 0.28F)};
    /** Hallowed: hands meet at the chest in prayer, then open wide and up as the sanctum rises. */
    public static final Key[] SKILL_SANCTUM_HYMN = {
            k(0.16F, -1.25F, -0.55F, 0.05F, -1.25F, 0.55F, -0.05F, 0F, 6F, 0.05F, 0.12F, -0.15F, -10, -30, 0),
            k(0.36F, -1.3F, -0.6F, 0.05F, -1.3F, 0.6F, -0.05F, 0F, 8F, 0.05F, 0.14F, -0.16F, -12, -32, 0),
            k(0.56F, -2.6F, 0F, 0.75F, -2.6F, 0F, -0.75F, 0F, -12F, 0.05F, 0.28F, 0.02F, 50, 0, -25),
            k(0.82F, -2.45F, 0F, 0.7F, -2.45F, 0F, -0.7F, 0F, -9F, 0.05F, 0.24F, 0.02F, 42, 0, -22)};
    /** Living Saint: both arms reach to the sky for the ten lights, then sweep down and out over the allies. */
    public static final Key[] SKILL_VOW_OF_TEN_LIGHTS = {
            full(k(0.14F, -0.4F, 0F, 0.2F, -0.4F, 0F, -0.2F, 0F, 14F, 0.02F, -0.05F, -0.2F, -20, 0, -10), 0.18F, 0.1F, -0.1F),
            full(k(0.4F, -3.05F, 0F, 0.3F, -3.05F, 0F, -0.3F, 0F, -18F, 0.02F, 0.35F, 0.1F, 65, 0, -12), -0.3F, 0F, 0F),
            full(k(0.62F, -1.1F, 0F, 1.3F, -1.1F, 0F, -1.3F, 0F, 6F, 0.02F, 0.05F, -0.2F, -5, 0, -45), 0.06F, 0F, 0F),
            full(k(0.84F, -1.0F, 0F, 1.2F, -1.0F, 0F, -1.2F, 0F, 4F, 0.02F, 0.04F, -0.18F, -5, 0, -40), 0.03F, 0F, 0F)};
    /** Heavenscorn: the palm draws back to the shoulder, then drives down and forward onto the print. */
    public static final Key[] SKILL_HEAVEN_SCORNING_PALM = {
            full(k(0.14F, -1.1F, 0.55F, 0.45F, -0.9F, -0.3F, -0.2F, 0.7F, -12F, 0.25F, 0.22F, 0.15F, 30, 40, -20), -0.2F, -0.35F, 0.3F),
            full(k(0.4F, -1.2F, 0.6F, 0.5F, -0.95F, -0.3F, -0.2F, 0.78F, -14F, 0.28F, 0.24F, 0.18F, 34, 44, -22), -0.24F, -0.4F, 0.34F),
            full(k(0.52F, -1.15F, -0.1F, 0F, 0.35F, 0.15F, -0.35F, -0.5F, 22F, -0.08F, -0.1F, -0.4F, -35, -10, 0), 0.34F, -0.55F, 0.6F),
            full(k(0.82F, -1.05F, -0.1F, 0F, 0.3F, 0.15F, -0.3F, -0.42F, 17F, -0.06F, -0.08F, -0.34F, -30, -8, 0), 0.24F, -0.4F, 0.45F)};
    /** Heavenscorn Tyrant: hunched, fists at the chest gathering the blood qi, then flung wide with the head back. */
    public static final Key[] SKILL_BLOOD_DEMON_ASCENSION = {
            full(k(0.16F, -1.0F, -0.7F, 0.2F, -1.0F, 0.7F, -0.2F, 0F, 20F, 0.12F, -0.1F, -0.2F, -15, 0, -15), 0.3F, -0.25F, 0.25F),
            full(k(0.38F, -1.05F, -0.75F, 0.2F, -1.05F, 0.75F, -0.2F, 0F, 24F, 0.14F, -0.12F, -0.22F, -18, 0, -16), 0.36F, -0.3F, 0.3F),
            full(k(0.54F, -0.25F, 0.2F, 1.4F, -0.25F, -0.2F, -1.4F, 0F, -16F, 0.2F, 0.05F, -0.05F, -5, 0, -50), -0.28F, -0.3F, 0.3F),
            full(k(0.82F, -0.2F, 0.15F, 1.25F, -0.2F, -0.15F, -1.25F, 0F, -12F, 0.18F, 0.04F, -0.04F, -5, 0, -44), -0.2F, -0.22F, 0.22F)};
    /** Sword Flight: two fingers raised to call the sword, then a crouch and spring onto it. */
    public static final Key[] SKILL_SWORD_FLIGHT = {
            full(k(0.2F, -2.1F, -0.3F, 0.1F, -0.4F, 0F, -0.15F, 0.2F, -6F, -0.05F, 0.25F, 0.05F, 40, -15, 5), 0F, 0F, 0F),
            full(k(0.45F, -0.5F, 0F, 0.45F, -0.5F, 0F, -0.45F, 0.3F, 16F, 0.02F, -0.05F, -0.15F, -15, 0, -20), 0.3F, -0.35F, 0.25F),
            full(k(0.7F, -0.3F, 0F, 0.75F, -0.3F, 0F, -0.75F, 0.45F, 4F, 0.02F, 0F, -0.1F, -8, 0, -28), 0.08F, -0.3F, 0.3F)};
    /** Myriad Sword Array: the sword hand circles up from the hip and points; the blades rise with it. */
    public static final Key[] SKILL_MYRIAD_SWORD_ARRAY = {
            full(k(0.14F, -0.3F, 0.8F, 0.4F, -0.4F, 0F, -0.15F, 0.45F, 8F, 0.15F, -0.1F, -0.05F, -20, 40, -20), 0.05F, -0.2F, 0.15F),
            full(k(0.38F, -2.85F, -0.2F, 0.5F, -0.5F, 0F, -0.3F, -0.1F, -12F, -0.02F, 0.32F, 0.05F, 60, -10, -20), -0.15F, -0.2F, 0.15F),
            full(k(0.58F, -1.65F, -0.15F, 0.05F, -0.4F, 0F, -0.3F, -0.25F, 4F, -0.05F, 0.12F, -0.12F, 5, -10, 0), 0F, -0.25F, 0.2F),
            full(k(0.82F, -1.6F, -0.15F, 0.05F, -0.35F, 0F, -0.25F, -0.2F, 3F, -0.05F, 0.1F, -0.1F, 4, -8, 0), 0F, -0.2F, 0.16F)};
    /** Riding a flying sword (held while the ride lasts, not a PlayerAnim): side-on, knees soft, arms out. */
    public static final Key[] SWORD_RIDE_STANCE = {
            full(k(0.5F, -0.35F, 0.1F, 0.75F, -0.25F, -0.1F, -0.65F, 0.55F, 5F, 0F, 0F, 0F, 0, 0, 0), 0.1F, -0.32F, 0.32F)};

    // ---- Per-weapon movesets (owner playtest 2026-12-14). Generated by tools/anim/weapon_poses.py. ----
    public static final Key[] SWORD_CUT_DIAG = {
            full(k(0.1F, -2.45F, 0.85F, 0.55F, -0.95F, -0.35F, -0.15F, 0.85F, -5F, 0.25F, 0.25F, 0.1F, 40, 35, -35), -0.1F, 0.3F, -0.2F),
            full(k(0.28F, -2.7F, 0.95F, 0.6F, -0.95F, -0.35F, -0.15F, 1F, -8F, 0.3F, 0.35F, 0.15F, 50, 45, -40), -0.15F, 0.35F, -0.3F),
            full(k(0.38F, -0.3F, -0.7F, 0.15F, 0.55F, 0.25F, -0.35F, -0.85F, 13F, -0.25F, -0.3F, -0.1F, -45, -55, 40), 0.28F, 0.4F, -0.6F),
            full(k(0.54F, 0.25F, -0.95F, 0.1F, 0.55F, 0.25F, -0.35F, -1.1F, 14F, -0.3F, -0.4F, -0.05F, -60, -65, 40), 0.3F, 0.42F, -0.62F),
            full(k(0.86F, -0.35F, -0.45F, 0.1F, -0.95F, -0.35F, -0.15F, -0.4F, 4F, -0.15F, -0.2F, 0F, -30, -35, 25), 0.1F, 0.18F, -0.2F)};
    public static final Key[] SWORD_CUT_RISE = {
            full(k(0.1F, 0.3F, -0.95F, 0.1F, -0.95F, -0.35F, -0.15F, -1.1F, 10F, -0.3F, -0.4F, 0F, -55, -60, 40), 0.22F, 0.38F, -0.45F),
            full(k(0.26F, 0.45F, -1.05F, 0.1F, -0.95F, -0.35F, -0.15F, -1.25F, 12F, -0.35F, -0.45F, 0F, -60, -65, 40), 0.28F, 0.42F, -0.5F),
            full(k(0.36F, -1.65F, 0.75F, 0.45F, 0.55F, 0.25F, -0.35F, 0.75F, -3F, 0.3F, 0.2F, 0.05F, 30, 55, -40), -0.08F, -0.4F, 0.35F),
            full(k(0.52F, -2.45F, 0.95F, 0.55F, 0.55F, 0.25F, -0.35F, 1.05F, -6F, 0.32F, 0.3F, 0.1F, 45, 60, -40), -0.14F, -0.45F, 0.42F),
            full(k(0.86F, -1.85F, 0.45F, 0.3F, -0.95F, -0.35F, -0.15F, 0.4F, 0F, 0.15F, 0.15F, 0.05F, 20, 25, -15), 0F, -0.15F, 0.15F)};
    public static final Key[] SWORD_LUNGE = {
            full(k(0.12F, 1.1F, -0.7F, 0.14F, -0.8F, -0.3F, -0.15F, 0.7F, -6F, 0.05F, -0.05F, 0.35F, 0, 0, 0), -0.05F, 0.45F, -0.15F),
            full(k(0.3F, 1.24F, -0.8F, 0.1F, -0.85F, -0.3F, -0.15F, 0.8F, -8F, 0.05F, -0.05F, 0.4F, 0, 0, 0), -0.08F, 0.5F, -0.18F),
            full(k(0.4F, -1.42F, 0.35F, -0.41F, 0.55F, 0.25F, -0.35F, -0.55F, 20F, 0F, 0.05F, -0.5F, -50, 0, 0), 0.15F, 0.75F, -0.9F),
            full(k(0.62F, -1.44F, 0.45F, -0.11F, 0.55F, 0.25F, -0.35F, -0.5F, 18F, 0F, 0.05F, -0.48F, -48, 0, 0), 0.12F, 0.7F, -0.85F),
            full(k(0.88F, -0.56F, 0.24F, 0.14F, -0.95F, -0.35F, -0.15F, -0.15F, 5F, 0F, 0F, -0.2F, -15, 0, 0), 0.04F, 0.25F, -0.3F)};
    public static final Key[] SWORD_OVERHEAD = {
            full(k(0.12F, -2.95F, 0.15F, 0.15F, -0.4F, 0F, -0.4F, 0.15F, -10F, 0.1F, 0.45F, 0.2F, 65, 10, -10), -0.22F, 0.25F, -0.25F),
            full(k(0.36F, -3.15F, 0.15F, 0.15F, -0.3F, 0F, -0.45F, 0.2F, -13F, 0.1F, 0.5F, 0.25F, 70, 5, -5), -0.28F, 0.3F, -0.3F),
            full(k(0.46F, -0.1F, -0.15F, 0.05F, 0.55F, 0.25F, -0.35F, -0.2F, 24F, 0F, -0.45F, -0.1F, -80, 0, 0), 0.5F, 0.6F, -0.7F),
            full(k(0.68F, 0.05F, -0.15F, 0.05F, 0.55F, 0.25F, -0.35F, -0.2F, 22F, 0F, -0.45F, -0.1F, -78, 0, 0), 0.48F, 0.58F, -0.66F),
            full(k(0.92F, -0.4F, -0.1F, 0.05F, -0.95F, -0.35F, -0.15F, 0F, 6F, 0F, -0.2F, 0F, -35, 0, 0), 0.15F, 0.2F, -0.25F)};
    public static final Key[] SWORD_LEAP_CLEAVE = {
            full(k(0.1F, 0.7F, 0.55F, 0.35F, -0.6F, -0.2F, -0.3F, 0.8F, 12F, 0.1F, -0.1F, 0.3F, -10, 30, 0), 0.25F, 0.6F, -0.35F),
            full(k(0.26F, 0.8F, 0.6F, 0.35F, -0.6F, -0.2F, -0.3F, 0.9F, 15F, 0.1F, -0.1F, 0.35F, -10, 30, 0), 0.3F, 0.65F, -0.4F),
            full(k(0.4F, -3.05F, 0.2F, 0.2F, -2.4F, 0F, 0.4F, 0.1F, -12F, 0.1F, 0.5F, 0.25F, 70, 5, -5), -0.25F, -0.8F, 0.25F),
            full(k(0.54F, -0.05F, -0.1F, 0.05F, 0.55F, 0.25F, -0.35F, -0.15F, 28F, 0F, -0.45F, -0.1F, -82, 0, 0), 0.6F, 0.75F, -0.8F),
            full(k(0.74F, 0.05F, -0.1F, 0.05F, 0.55F, 0.25F, -0.35F, -0.15F, 26F, 0F, -0.45F, -0.1F, -80, 0, 0), 0.55F, 0.72F, -0.78F),
            full(k(0.94F, -0.4F, -0.1F, 0.05F, -0.95F, -0.35F, -0.15F, 0F, 6F, 0F, -0.2F, 0F, -35, 0, 0), 0.15F, 0.2F, -0.25F)};
    public static final Key[] BLADE_CUT_FLAT = {
            full(k(0.1F, 0.11F, 0.72F, -0.03F, -0.95F, -0.35F, -0.15F, 0.95F, 2F, 0.35F, -0.05F, 0.05F, 0, 70, -15), 0.05F, 0.35F, -0.25F),
            full(k(0.22F, 0.1F, 0.57F, -0.05F, -0.95F, -0.35F, -0.15F, 1.1F, 3F, 0.4F, -0.05F, 0.05F, 0, 80, -15), 0.06F, 0.38F, -0.28F),
            full(k(0.32F, -0.38F, 0.06F, 0.48F, 0.55F, 0.25F, -0.35F, -1F, 10F, -0.35F, -0.1F, -0.05F, 0, -70, 15), 0.1F, 0.3F, -0.5F),
            full(k(0.5F, -0.31F, -0.52F, 0.52F, 0.55F, 0.25F, -0.35F, -1.2F, 11F, -0.4F, -0.1F, -0.05F, 0, -80, 15), 0.12F, 0.3F, -0.52F),
            full(k(0.86F, -0.5F, -0.6F, 0.1F, -0.95F, -0.35F, -0.15F, -0.4F, 4F, -0.2F, -0.05F, 0F, 0, -40, 10), 0.04F, 0.15F, -0.2F)};
    public static final Key[] BLADE_CUT_BACK = {
            full(k(0.1F, -0.34F, -0.62F, 0.52F, -0.95F, -0.35F, -0.15F, -1.1F, 6F, -0.4F, -0.1F, -0.05F, 0, -80, 15), 0.08F, 0.2F, -0.4F),
            full(k(0.22F, -0.35F, -0.54F, 0.55F, -0.95F, -0.35F, -0.15F, -1.2F, 7F, -0.4F, -0.1F, -0.05F, 0, -85, 15), 0.08F, 0.22F, -0.42F),
            full(k(0.32F, -0.19F, -0.03F, -0.28F, 0.55F, 0.25F, -0.35F, 1F, 8F, 0.35F, -0.05F, 0.05F, 0, 70, -15), 0.08F, -0.45F, 0.3F),
            full(k(0.5F, -0.01F, 0.44F, -0.2F, 0.55F, 0.25F, -0.35F, 1.25F, 9F, 0.4F, -0.05F, 0.05F, 0, 85, -15), 0.1F, -0.48F, 0.32F),
            full(k(0.86F, -0.55F, 0.5F, 0.3F, -0.95F, -0.35F, -0.15F, 0.4F, 3F, 0.2F, -0.05F, 0F, 0, 40, -10), 0.03F, -0.15F, 0.12F)};
    public static final Key[] BLADE_SPIN_CUT = {
            full(k(0.1F, 0.3F, 0.67F, 0.15F, -0.4F, -1.1F, -0.5F, 1F, 6F, 0.35F, -0.15F, 0.05F, -10, 70, -20), 0.1F, 0.45F, -0.35F),
            full(k(0.24F, 0.24F, 0.52F, 0.07F, -0.4F, -1.2F, -0.55F, 1.15F, 8F, 0.4F, -0.15F, 0.05F, -10, 80, -20), 0.12F, 0.5F, -0.4F),
            full(k(0.36F, 0.15F, 1.2F, 0F, -1.1F, -0.2F, -1.2F, 0.1F, 8F, 0F, -0.1F, -0.15F, 0, -10, -10), 0.12F, 0.3F, -0.3F),
            full(k(0.6F, 0.15F, 1.25F, 0F, -1.1F, -0.2F, -1.2F, 0.05F, 8F, -0.3F, -0.15F, -0.1F, 0, -70, 10), 0.12F, 0.3F, -0.3F),
            full(k(0.88F, -0.4F, -0.5F, 0.15F, -0.95F, -0.35F, -0.15F, -0.4F, 5F, -0.15F, -0.2F, 0F, -20, -40, 20), 0.08F, 0.2F, -0.25F)};
    public static final Key[] BLADE_CROSS_CUT = {
            full(k(0.1F, -2.5F, 0.85F, 0.55F, -0.95F, -0.35F, -0.15F, 0.85F, -5F, 0.25F, 0.25F, 0.1F, 40, 35, -35), -0.1F, 0.3F, -0.25F),
            full(k(0.28F, -0.25F, -0.75F, 0.15F, 0.55F, 0.25F, -0.35F, -0.85F, 12F, -0.25F, -0.3F, -0.1F, -45, -55, 40), 0.25F, 0.4F, -0.55F),
            full(k(0.4F, -2.55F, -0.85F, -0.25F, -0.95F, -0.35F, -0.15F, -0.9F, -4F, -0.25F, 0.25F, 0.1F, 40, -35, 35), -0.1F, 0.35F, -0.5F),
            full(k(0.54F, -0.2F, 0.8F, 0.45F, 0.55F, 0.25F, -0.35F, 0.85F, 14F, 0.25F, -0.3F, -0.1F, -45, 55, -40), 0.28F, -0.5F, 0.4F),
            full(k(0.7F, 0.15F, 1F, 0.5F, 0.55F, 0.25F, -0.35F, 1.05F, 13F, 0.3F, -0.4F, -0.05F, -60, 65, -40), 0.26F, -0.5F, 0.4F),
            full(k(0.92F, -0.4F, 0.3F, 0.2F, -0.95F, -0.35F, -0.15F, 0.3F, 4F, 0.15F, -0.2F, 0F, -30, 30, -20), 0.08F, -0.15F, 0.12F)};
    public static final Key[] BLADE_DASH_CUT = {
            full(k(0.1F, 1.05F, 1.41F, 0.01F, -0.7F, -0.4F, -0.3F, 1F, 16F, 0.3F, -0.1F, 0.3F, -10, 50, -10), 0.3F, 0.75F, -0.3F),
            full(k(0.3F, 1.09F, 1.31F, 0.02F, -0.7F, -0.4F, -0.3F, 1.1F, 18F, 0.3F, -0.1F, 0.35F, -10, 55, -10), 0.34F, 0.8F, -0.35F),
            full(k(0.4F, -0.55F, 0.22F, 0.55F, 0.7F, 0.4F, -0.4F, -1.15F, 24F, -0.4F, -0.1F, -0.05F, 0, -80, 15), 0.3F, 0.9F, -1F),
            full(k(0.66F, -0.59F, -0.52F, 0.88F, 0.7F, 0.4F, -0.4F, -1.3F, 20F, -0.4F, -0.1F, -0.05F, 0, -85, 15), 0.26F, 0.85F, -0.95F),
            full(k(0.92F, -0.5F, -0.7F, 0.1F, -0.95F, -0.35F, -0.15F, -0.5F, 6F, -0.2F, -0.05F, 0F, 0, -40, 10), 0.08F, 0.25F, -0.3F)};
    public static final Key[] KATANA_DRAW = {
            full(k(0.1F, 0.9F, -1.74F, 0.57F, 0.2F, -0.55F, 0.2F, -0.55F, 10F, -0.25F, -0.35F, 0.3F, -80, -60, 40), 0.18F, 0.55F, -0.25F),
            full(k(0.28F, 0.98F, -1.6F, 0.59F, 0.2F, -0.55F, 0.2F, -0.65F, 13F, -0.25F, -0.35F, 0.3F, -80, -65, 40), 0.22F, 0.6F, -0.3F),
            full(k(0.36F, -0.22F, 0.05F, -0.25F, 0.35F, -0.3F, -0.1F, 0.95F, 16F, 0.4F, -0.05F, 0.05F, 0, 80, -15), 0.2F, 0.7F, -0.8F),
            full(k(0.58F, 0.09F, 0.52F, -0.13F, 0.35F, -0.3F, -0.1F, 1.15F, 15F, 0.4F, -0.05F, 0.05F, 0, 85, -15), 0.18F, 0.68F, -0.78F),
            full(k(0.88F, -0.3F, -0.1F, 0.09F, -1.1F, -0.1F, 0F, 0.15F, 3F, 0.05F, 0.1F, 0F, 10, 10, -5), 0.03F, 0.2F, -0.2F)};
    public static final Key[] KATANA_KESA = {
            full(k(0.1F, -2.7F, 0.65F, 0.4F, -3.53F, -1.07F, 0.63F, 0.7F, -5F, 0.25F, 0.25F, 0.1F, 40, 35, -35), -0.12F, 0.3F, -0.3F),
            full(k(0.26F, -2.9F, 0.75F, 0.45F, -3.34F, -0.82F, 0.53F, 0.85F, -7F, 0.3F, 0.35F, 0.15F, 50, 45, -40), -0.16F, 0.35F, -0.4F),
            full(k(0.36F, -0.2F, -0.55F, 0.15F, -1.1F, 0.13F, 1.38F, -0.7F, 14F, -0.25F, -0.3F, -0.1F, -45, -55, 40), 0.3F, 0.45F, -0.6F),
            full(k(0.56F, 0.25F, -0.8F, 0.1F, -1.06F, 0.29F, 1.44F, -0.95F, 14F, -0.3F, -0.4F, -0.05F, -60, -65, 40), 0.3F, 0.45F, -0.58F),
            full(k(0.88F, -1.1F, -0.2F, 0.1F, -0.78F, 0.56F, 1.5F, -0.25F, 4F, -0.05F, 0F, 0F, 0, -10, 5), 0.08F, 0.15F, -0.2F)};
    public static final Key[] KATANA_RISE = {
            full(k(0.1F, 0.3F, -0.85F, 0.1F, -0.59F, 0.9F, 0.6F, -1F, 10F, -0.3F, -0.4F, 0F, -55, -60, 40), 0.24F, 0.4F, -0.5F),
            full(k(0.26F, 0.4F, -0.95F, 0.1F, -0.65F, 0.96F, 0.61F, -1.15F, 12F, -0.35F, -0.45F, 0F, -60, -65, 40), 0.28F, 0.45F, -0.55F),
            full(k(0.36F, -1.6F, 0.7F, 0.45F, -1.07F, 1.29F, 0.9F, 0.7F, -2F, 0.3F, 0.2F, 0.05F, 30, 55, -40), -0.06F, -0.5F, 0.4F),
            full(k(0.54F, -2.4F, 0.85F, 0.5F, -1.72F, 1.62F, 0.84F, 0.95F, -5F, 0.32F, 0.3F, 0.1F, 45, 60, -40), -0.12F, -0.52F, 0.45F),
            full(k(0.88F, -1.2F, 0.15F, 0.15F, -1.19F, 1.1F, 0.49F, 0.1F, 2F, 0.05F, 0.05F, 0F, 10, 10, -5), 0.02F, -0.1F, 0.1F)};
    public static final Key[] KATANA_OVERHEAD = {
            full(k(0.12F, -3F, 0.05F, 0.1F, -3.38F, -0.7F, -0.6F, 0.05F, -9F, 0F, 0.45F, 0.2F, 70, 0, 0), -0.2F, 0.3F, -0.3F),
            full(k(0.34F, -3.15F, 0.05F, 0.1F, -3.49F, -0.76F, -0.69F, 0.05F, -12F, 0F, 0.5F, 0.25F, 75, 0, 0), -0.25F, 0.35F, -0.35F),
            full(k(0.44F, -0.25F, -0.05F, 0.05F, -2.22F, 0.68F, -1.65F, -0.05F, 20F, 0F, -0.4F, -0.1F, -75, 0, 0), 0.42F, 0.65F, -0.65F),
            full(k(0.66F, -0.15F, -0.05F, 0.05F, -2.24F, 0.71F, -1.68F, -0.05F, 18F, 0F, -0.4F, -0.1F, -72, 0, 0), 0.4F, 0.62F, -0.62F),
            full(k(0.92F, -1.1F, 0F, 0.05F, -2.19F, 0.35F, -1.03F, 0F, 4F, 0F, 0F, 0F, 0, 0, 0), 0.08F, 0.2F, -0.2F)};
    public static final Key[] KATANA_FLASH = {
            full(k(0.1F, 0.81F, -1.4F, 0.82F, 0.2F, -0.55F, 0.2F, -0.7F, 20F, -0.25F, -0.35F, 0.3F, -80, -65, 40), 0.35F, 0.85F, -0.3F),
            full(k(0.3F, 0.89F, -1.25F, 0.76F, 0.2F, -0.55F, 0.2F, -0.8F, 24F, -0.25F, -0.35F, 0.3F, -80, -70, 40), 0.4F, 0.9F, -0.35F),
            full(k(0.38F, 0.26F, 0.41F, 0F, 0.6F, 0.3F, -0.5F, 1.25F, 26F, 0.4F, -0.1F, 0.1F, -10, 90, -15), 0.3F, 0.95F, -1.05F),
            full(k(0.66F, 0.29F, 0.38F, 0.05F, 0.6F, 0.3F, -0.5F, 1.3F, 22F, 0.4F, -0.1F, 0.1F, -10, 92, -15), 0.26F, 0.9F, -1F),
            full(k(0.8F, 0.7F, 0.24F, -0.22F, 0.2F, -0.4F, 0.15F, 0.2F, 8F, 0.1F, -0.3F, 0.1F, -70, 30, 10), 0.1F, 0.35F, -0.4F),
            full(k(0.96F, 0.86F, -2.1F, 0.46F, 0.2F, -0.55F, 0.2F, -0.3F, 3F, -0.25F, -0.35F, 0.3F, -80, -60, 40), 0.05F, 0.1F, -0.1F)};
    public static final Key[] RAPIER_LUNGE = {
            full(k(0.1F, -0.54F, -0.68F, 0.39F, -2.35F, -0.4F, -0.55F, 0.85F, -2F, 0.05F, -0.05F, 0.25F, -10, 0, 0), 0F, 0.4F, -0.2F),
            full(k(0.24F, -0.31F, -0.71F, 0.45F, -2.35F, -0.4F, -0.55F, 0.9F, -4F, 0.05F, -0.05F, 0.3F, -5, 0, 0), -0.03F, 0.45F, -0.22F),
            full(k(0.34F, -1.51F, -0.49F, 0.11F, 0.45F, 0.3F, -0.5F, 0.55F, 22F, 0F, 0.05F, -0.55F, -50, 0, 0), 0.12F, -0.95F, 0.85F),
            full(k(0.58F, -1.48F, -0.5F, 0.1F, 0.45F, 0.3F, -0.5F, 0.55F, 20F, 0F, 0.05F, -0.52F, -48, 0, 0), 0.1F, -0.9F, 0.8F),
            full(k(0.88F, -0.5F, -0.57F, 0.58F, -2.35F, -0.4F, -0.55F, 0.85F, 0F, 0.05F, -0.05F, 0.15F, -10, 0, 0), 0F, 0.3F, -0.15F)};
    public static final Key[] RAPIER_DOUBLE = {
            full(k(0.08F, -0.57F, -0.65F, 0.39F, -2.35F, -0.4F, -0.55F, 0.85F, 0F, 0.05F, -0.05F, 0.25F, -10, 0, 0), 0F, 0.3F, -0.2F),
            full(k(0.22F, -1.33F, -0.65F, 0.15F, -2.35F, -0.4F, -0.55F, 0.7F, 12F, 0F, 0.05F, -0.45F, -45, 0, 0), 0F, -0.3F, 0.3F),
            full(k(0.4F, -0.54F, -0.61F, 0.42F, -2.35F, -0.4F, -0.55F, 0.85F, 2F, 0.05F, -0.05F, 0.25F, -10, 0, 0), 0F, 0.25F, -0.2F),
            full(k(0.56F, -1.16F, -0.69F, 0.06F, -2.35F, -0.4F, -0.55F, 0.7F, 15F, 0F, -0.05F, -0.5F, -55, 0, 0), 0.08F, -0.4F, 0.4F),
            full(k(0.88F, -0.59F, -0.65F, 0.38F, -2.35F, -0.4F, -0.55F, 0.85F, 1F, 0.05F, -0.05F, 0.15F, -10, 0, 0), 0F, 0.25F, -0.15F)};
    public static final Key[] RAPIER_FLICK = {
            full(k(0.1F, -1F, 0.16F, -0.21F, -2.35F, -0.4F, -0.55F, 0.7F, 0F, 0.3F, 0.2F, 0.05F, 30, 55, -40), 0F, 0.3F, -0.2F),
            full(k(0.24F, -0.99F, 0.24F, -0.26F, -2.35F, -0.4F, -0.55F, 0.8F, -2F, 0.32F, 0.25F, 0.05F, 35, 60, -40), 0F, 0.32F, -0.2F),
            full(k(0.32F, -0.75F, -0.73F, 0.5F, -2.35F, -0.4F, -0.55F, 0.3F, 9F, -0.25F, -0.3F, -0.1F, -45, -55, 40), 0.1F, -0.3F, 0.25F),
            full(k(0.52F, -0.61F, -0.95F, 0.34F, -2.35F, -0.4F, -0.55F, 0.2F, 9F, -0.3F, -0.35F, -0.05F, -55, -60, 40), 0.1F, -0.3F, 0.25F),
            full(k(0.88F, -0.59F, -0.65F, 0.38F, -2.35F, -0.4F, -0.55F, 0.85F, 1F, 0.05F, -0.05F, 0.15F, -10, 0, 0), 0F, 0.25F, -0.15F)};
    public static final Key[] RAPIER_RISING = {
            full(k(0.12F, -0.12F, -0.78F, 0.17F, -0.6F, -0.3F, -0.3F, 0.8F, 14F, 0.05F, -0.15F, 0.3F, -20, 0, 0), 0.3F, 0.75F, -0.45F),
            full(k(0.32F, -0.41F, -0.81F, 0.21F, -0.6F, -0.3F, -0.3F, 0.85F, 16F, 0.05F, -0.15F, 0.35F, -20, 0, 0), 0.34F, 0.8F, -0.5F),
            full(k(0.42F, -1.65F, -0.18F, 0.25F, -2.35F, -0.4F, -0.55F, 0.4F, 8F, 0F, 0.1F, -0.5F, -25, 0, 0), -0.1F, -0.7F, 0.6F),
            full(k(0.66F, -1.69F, -0.21F, 0.2F, -2.35F, -0.4F, -0.55F, 0.4F, 6F, 0F, 0.1F, -0.48F, -22, 0, 0), -0.12F, -0.65F, 0.55F),
            full(k(0.9F, -0.59F, -0.65F, 0.38F, -2.35F, -0.4F, -0.55F, 0.85F, 1F, 0.05F, -0.05F, 0.15F, -10, 0, 0), 0F, 0.25F, -0.15F)};
    public static final Key[] RAPIER_FLECHE = {
            full(k(0.1F, -0.57F, -0.65F, 0.43F, -2.35F, -0.4F, -0.55F, 0.9F, 4F, 0.05F, -0.05F, 0.25F, -10, 0, 0), 0F, 0.45F, -0.25F),
            full(k(0.28F, -0.69F, -0.7F, 0.35F, -2.35F, -0.4F, -0.55F, 0.95F, 8F, 0.05F, -0.05F, 0.3F, -5, 0, 0), 0.08F, 0.55F, -0.3F),
            full(k(0.38F, -1.61F, -0.18F, 0.3F, 0.7F, 0.4F, -0.3F, 0.4F, 30F, 0F, 0.05F, -0.58F, -50, 0, 0), 0.2F, 0.6F, -0.95F),
            full(k(0.62F, -1.61F, -0.34F, 0.09F, 0.7F, 0.4F, -0.3F, 0.4F, 28F, 0F, 0.05F, -0.58F, -50, 0, 0), 0.18F, -0.95F, 0.65F),
            full(k(0.9F, -0.6F, -0.64F, 0.39F, -2.35F, -0.4F, -0.55F, 0.85F, 2F, 0.05F, -0.05F, 0.15F, -10, 0, 0), 0F, 0.25F, -0.15F)};
    public static final Key[] SPEAR_THRUST = {
            full(k(0.12F, 0.98F, -0.74F, 0.1F, 0.7F, -1.11F, 0.6F, 0.75F, -4F, 0.05F, -0.05F, 0.35F, 0, 0, 0), 0F, 0.4F, -0.15F),
            full(k(0.3F, 1.15F, -0.85F, 0.11F, 0.76F, -1.11F, 0.63F, 0.85F, -6F, 0.05F, -0.05F, 0.4F, 0, 0, 0), -0.03F, 0.45F, -0.18F),
            full(k(0.4F, -0.19F, 0.35F, 0F, 0.68F, -1.59F, 0.18F, -0.35F, 18F, 0F, 0F, -0.55F, 0, 0, 0), 0.12F, 0.65F, -0.85F),
            full(k(0.62F, -0.11F, 0.3F, 0F, 0.68F, -1.59F, 0.18F, -0.3F, 16F, 0F, 0F, -0.52F, 0, 0, 0), 0.1F, 0.6F, -0.8F),
            full(k(0.9F, 0.5F, -0.26F, 0.24F, 0.77F, -1.72F, 0.27F, 0.4F, 3F, 0.03F, -0.03F, 0.15F, 0, 0, 0), 0.02F, 0.25F, -0.25F)};
    public static final Key[] SPEAR_OVERHEAD = {
            full(k(0.12F, -2.9F, 0.2F, 0.2F, -3.58F, -0.68F, -0.56F, 0.25F, -9F, 0.1F, 0.45F, 0.2F, 65, 10, -10), -0.2F, 0.35F, -0.35F),
            full(k(0.34F, -3.1F, 0.2F, 0.2F, -3.7F, -0.74F, -0.64F, 0.3F, -12F, 0.1F, 0.5F, 0.25F, 70, 5, -5), -0.26F, 0.4F, -0.4F),
            full(k(0.44F, -0.1F, -0.1F, 0.05F, -2.24F, 0.83F, -1.68F, -0.1F, 22F, 0F, -0.45F, -0.1F, -80, 0, 0), 0.5F, 0.62F, -0.7F),
            full(k(0.66F, 0F, -0.1F, 0.05F, -2.25F, 0.85F, -1.71F, -0.1F, 20F, 0F, -0.45F, -0.1F, -78, 0, 0), 0.48F, 0.6F, -0.68F),
            full(k(0.92F, 0.2F, 0.1F, 0.1F, -2.47F, 1.02F, -1.53F, 0.3F, 4F, 0.03F, -0.03F, 0.15F, 0, 0, 0), 0.05F, 0.2F, -0.25F)};
    public static final Key[] SPEAR_DRIVE = {
            full(k(0.12F, 0.99F, -0.85F, 0.24F, 0.74F, -1.27F, 0.6F, 0.9F, 6F, 0.05F, -0.05F, 0.4F, 0, 0, 0), 0.12F, 0.65F, -0.25F),
            full(k(0.34F, 1.05F, -0.88F, 0.31F, 0.76F, -1.29F, 0.61F, 0.95F, 8F, 0.05F, -0.05F, 0.45F, 0, 0, 0), 0.15F, 0.7F, -0.3F),
            full(k(0.44F, -0.36F, 0.29F, -0.15F, 0.79F, -1.76F, 0.06F, -0.4F, 28F, 0F, 0F, -0.6F, 0, 0, 0), 0.18F, 0.9F, -1.1F),
            full(k(0.68F, -0.31F, 0.35F, 0F, 0.79F, -1.74F, 0.07F, -0.35F, 25F, 0F, 0F, -0.58F, 0, 0, 0), 0.16F, 0.85F, -1.05F),
            full(k(0.92F, 0.48F, -0.29F, 0.19F, 0.86F, -1.77F, 0.15F, 0.4F, 4F, 0.03F, -0.03F, 0.15F, 0, 0, 0), 0.04F, 0.25F, -0.3F)};
    public static final Key[] SPEAR_SKEWER = {
            full(k(0.1F, 0.6F, 0.25F, 0.15F, 0.74F, -1.56F, 0.58F, 0.7F, 14F, 0.05F, -0.05F, 0.35F, 0, 0, 0), 0.3F, 0.75F, -0.35F),
            full(k(0.28F, 0.65F, 0.25F, 0.15F, 0.74F, -1.56F, 0.58F, 0.75F, 16F, 0.05F, -0.05F, 0.4F, 0, 0, 0), 0.34F, 0.8F, -0.4F),
            full(k(0.42F, -2.7F, 0.1F, 0.15F, 1.23F, -1.15F, 0.9F, 0.1F, -8F, 0F, 0.45F, 0.2F, 70, 0, 0), -0.15F, -0.8F, 0.2F),
            full(k(0.56F, 0.35F, -0.05F, 0.1F, 0.65F, -1.52F, 0.27F, 0F, 34F, 0F, -0.45F, -0.1F, -88, 0, 0), 0.55F, 0.8F, -0.85F),
            full(k(0.78F, 0.4F, -0.05F, 0.1F, 0.65F, -1.52F, 0.27F, 0F, 30F, 0F, -0.45F, -0.1F, -86, 0, 0), 0.52F, 0.78F, -0.82F),
            full(k(0.94F, 0.2F, 0.1F, 0.1F, 0.76F, -1.84F, 0.37F, 0.3F, 5F, 0.03F, -0.03F, 0.15F, 0, 0, 0), 0.06F, 0.25F, -0.3F)};
    public static final Key[] DAGGER_SLASH = {
            full(k(0.08F, -0.56F, -1.06F, 0.9F, -1.2F, 0.4F, 0.1F, -0.8F, 10F, -0.35F, -0.05F, 0F, 0, -75, 15), 0.15F, 0.45F, -0.3F),
            full(k(0.2F, -0.46F, -0.95F, 0.9F, -1.25F, 0.45F, 0.1F, -0.9F, 12F, -0.35F, -0.05F, 0F, 0, -80, 15), 0.18F, 0.48F, -0.32F),
            full(k(0.28F, -0.15F, 0.1F, -0.2F, -0.6F, -0.4F, -0.2F, 0.9F, 12F, 0.35F, -0.05F, 0F, 0, 75, -15), 0.15F, 0.3F, -0.5F),
            full(k(0.48F, 0.04F, 0.62F, -0.15F, -0.6F, -0.4F, -0.2F, 1.05F, 11F, 0.4F, -0.05F, 0F, 0, 85, -15), 0.14F, 0.3F, -0.5F),
            full(k(0.86F, 0.72F, -0.25F, 0.25F, -1.1F, 0.4F, 0F, 0.3F, 6F, 0.05F, -0.05F, 0.2F, 0, 0, 0), 0.08F, 0.25F, -0.25F)};
    public static final Key[] DAGGER_STAB_LOW = {
            full(k(0.1F, 1.17F, -0.51F, 0.24F, -1.1F, 0.4F, 0F, 0.55F, 16F, 0.05F, -0.15F, 0.3F, -20, 0, 0), 0.3F, 0.65F, -0.35F),
            full(k(0.26F, 1.36F, -0.54F, 0.31F, -1.1F, 0.4F, 0F, 0.6F, 18F, 0.05F, -0.15F, 0.35F, -20, 0, 0), 0.34F, 0.7F, -0.4F),
            full(k(0.36F, -0.26F, 0.24F, -0.22F, 0.4F, 0.2F, -0.3F, -0.45F, 20F, 0F, 0.05F, -0.45F, 20, 0, 0), 0.25F, 0.75F, -0.85F),
            full(k(0.58F, -0.45F, 0.26F, -0.15F, 0.4F, 0.2F, -0.3F, -0.4F, 18F, 0F, 0.05F, -0.42F, 20, 0, 0), 0.22F, 0.72F, -0.8F),
            full(k(0.88F, 0.72F, -0.25F, 0.25F, -1.1F, 0.4F, 0F, 0.3F, 6F, 0.05F, -0.05F, 0.2F, 0, 0, 0), 0.08F, 0.25F, -0.25F)};
    public static final Key[] DAGGER_SPIN = {
            full(k(0.1F, -0.04F, 0.68F, -0.25F, -0.6F, -1F, -0.5F, 1F, 14F, 0.35F, -0.1F, 0F, 0, 70, -15), 0.25F, 0.65F, -0.4F),
            full(k(0.26F, 0.03F, 0.57F, -0.2F, -0.6F, -1.1F, -0.55F, 1.1F, 16F, 0.4F, -0.1F, 0F, 0, 80, -15), 0.28F, 0.7F, -0.45F),
            full(k(0.36F, 0.09F, 1.21F, -0.05F, -1.15F, -0.2F, -1.25F, 0.1F, 14F, 0F, -0.1F, -0.15F, 0, -10, -10), 0.25F, 0.55F, -0.55F),
            full(k(0.62F, 0.09F, 1.25F, -0.05F, -1.15F, -0.2F, -1.25F, 0.05F, 14F, -0.3F, -0.15F, -0.1F, 0, -70, 10), 0.25F, 0.55F, -0.55F),
            full(k(0.9F, 0.72F, -0.25F, 0.25F, -1.1F, 0.4F, 0F, 0.3F, 6F, 0.05F, -0.05F, 0.2F, 0, 0, 0), 0.08F, 0.25F, -0.25F)};
    public static final Key[] DAGGER_POUNCE = {
            full(k(0.1F, 0.7F, 0.3F, 0.15F, -0.7F, 0.3F, 0.1F, 0.4F, 26F, 0.05F, -0.15F, 0.3F, -20, 0, 0), 0.45F, 0.9F, -0.5F),
            full(k(0.28F, 0.8F, 0.3F, 0.15F, -0.75F, 0.3F, 0.1F, 0.45F, 30F, 0.05F, -0.15F, 0.35F, -20, 0, 0), 0.5F, 0.95F, -0.55F),
            full(k(0.42F, -2.8F, 0.2F, 0.25F, -1.4F, -0.3F, -0.4F, 0.1F, -4F, 0F, 0.45F, 0.2F, 70, 0, 0), -0.1F, -0.9F, 0.1F),
            full(k(0.56F, 0.35F, -0.05F, 0.1F, 0.3F, 0.2F, -0.3F, 0F, 32F, 0F, -0.45F, -0.1F, -88, 0, 0), 0.55F, 0.85F, -0.85F),
            full(k(0.78F, 0.4F, -0.05F, 0.1F, 0.3F, 0.2F, -0.3F, 0F, 28F, 0F, -0.45F, -0.1F, -86, 0, 0), 0.5F, 0.8F, -0.82F),
            full(k(0.94F, 0.3F, 0.2F, 0.15F, -1.1F, 0.4F, 0F, 0.3F, 6F, 0.05F, -0.05F, 0.2F, 0, 0, 0), 0.08F, 0.25F, -0.25F)};
    // ---- Mace and shield (DESIGN §32b, owner reference 2026-12-21). Generated by tools/anim/weapon_poses.py. ----
    public static final Key[] MACE_CHOP = {
            full(k(0.1F, -1.96F, -0.27F, -0.2F, -1.35F, 0.55F, 0.05F, 0.35F, -5F, 0.1F, 0.35F, 0.1F, 55, 10, -10), -0.1F, 0.3F, -0.2F),
            full(k(0.28F, -2.03F, -1.06F, 0.49F, -1.35F, 0.55F, 0.05F, 0.45F, -8F, 0.1F, 0.45F, 0.15F, 65, 10, -10), -0.15F, 0.35F, -0.3F),
            full(k(0.38F, 0.06F, 0.25F, 0.03F, -1.35F, 0.55F, 0.05F, -0.25F, 16F, 0F, -0.35F, -0.1F, -75, 0, 0), 0.3F, 0.45F, -0.6F),
            full(k(0.56F, 0.38F, 0.29F, 0.05F, -1.35F, 0.55F, 0.05F, -0.3F, 15F, 0F, -0.4F, -0.05F, -78, 0, 0), 0.28F, 0.42F, -0.58F),
            full(k(0.86F, -0.31F, 0.05F, 0.08F, -1.35F, 0.55F, 0.05F, 0F, 4F, 0F, -0.1F, 0F, -30, 0, 0), 0.08F, 0.15F, -0.2F)};
    public static final Key[] MACE_BACKHAND = {
            full(k(0.1F, 0.3F, -0.95F, 0.1F, -1.35F, 0.55F, 0.05F, -1F, 10F, -0.3F, -0.4F, 0F, -55, -60, 40), 0.22F, 0.38F, -0.45F),
            full(k(0.26F, 0.45F, -1.05F, 0.1F, -1.35F, 0.55F, 0.05F, -1.15F, 12F, -0.35F, -0.45F, 0F, -60, -65, 40), 0.28F, 0.42F, -0.5F),
            full(k(0.36F, -1.65F, 0.75F, 0.45F, -1.35F, 0.55F, 0.05F, 0.75F, -3F, 0.3F, 0.2F, 0.05F, 30, 55, -40), -0.08F, -0.4F, 0.35F),
            full(k(0.52F, -2.4F, 0.95F, 0.55F, -1.35F, 0.55F, 0.05F, 1F, -6F, 0.32F, 0.3F, 0.1F, 45, 60, -40), -0.14F, -0.45F, 0.42F),
            full(k(0.86F, -1.2F, 0.35F, 0.25F, -1.35F, 0.55F, 0.05F, 0.35F, 0F, 0.15F, 0.15F, 0.05F, 20, 25, -15), 0F, -0.15F, 0.15F)};
    public static final Key[] MACE_CRESCENT = {
            full(k(0.1F, 0.05F, 0.52F, -0.1F, -1.35F, 0.55F, 0.05F, 1.15F, 3F, 0.4F, -0.05F, 0.05F, 0, 75, -15), 0.08F, 0.4F, -0.3F),
            full(k(0.26F, -0.09F, 0.39F, -0.25F, -1.35F, 0.55F, 0.05F, 1.3F, 4F, 0.45F, -0.05F, 0.05F, 0, 85, -15), 0.1F, 0.45F, -0.32F),
            full(k(0.36F, -0.36F, 0.16F, 0.45F, 0.55F, 0.25F, -0.35F, -1.1F, 12F, -0.4F, -0.1F, -0.05F, 0, -75, 15), 0.12F, 0.3F, -0.55F),
            full(k(0.54F, -0.3F, -0.39F, 0.56F, 0.55F, 0.25F, -0.35F, -1.35F, 12F, -0.45F, -0.1F, -0.05F, 0, -85, 15), 0.14F, 0.3F, -0.58F),
            full(k(0.88F, -0.55F, -0.55F, 0.1F, -1.35F, 0.55F, 0.05F, -0.4F, 4F, -0.2F, -0.05F, 0F, 0, -40, 10), 0.04F, 0.15F, -0.2F)};
    public static final Key[] MACE_LEAP_SLAM = {
            full(k(0.1F, 0.7F, 0.55F, 0.35F, -1.35F, 0.55F, 0.05F, 0.7F, 14F, 0.1F, -0.1F, 0.3F, -10, 30, 0), 0.28F, 0.65F, -0.35F),
            full(k(0.24F, 0.8F, 0.6F, 0.35F, -1.35F, 0.55F, 0.05F, 0.8F, 17F, 0.1F, -0.1F, 0.35F, -10, 30, 0), 0.32F, 0.7F, -0.4F),
            full(k(0.4F, -2.3F, -0.96F, 1F, 0.55F, 0.25F, -0.35F, 0.1F, -12F, 0.1F, 0.5F, 0.25F, 72, 5, -5), -0.25F, -0.85F, 0.25F),
            full(k(0.54F, 0.21F, 0.15F, 0.04F, 0.55F, 0.25F, -0.35F, -0.15F, 30F, 0F, -0.48F, -0.1F, -84, 0, 0), 0.62F, 0.8F, -0.85F),
            full(k(0.76F, 0.27F, 0.15F, 0.03F, 0.55F, 0.25F, -0.35F, -0.15F, 28F, 0F, -0.48F, -0.1F, -82, 0, 0), 0.58F, 0.76F, -0.82F),
            full(k(0.94F, -0.08F, -0.01F, -0.01F, -1.35F, 0.55F, 0.05F, 0F, 6F, 0F, -0.2F, 0F, -35, 0, 0), 0.15F, 0.2F, -0.25F)};
    public static final Key[] MACE_SHIELD_BASH = {
            full(k(0.1F, 0.35F, 0.25F, 0.2F, -0.85F, 0.95F, 0.15F, -0.55F, -4F, 0.1F, -0.15F, 0.3F, 0, 0, 0), -0.05F, -0.2F, 0.3F),
            full(k(0.24F, 0.4F, 0.25F, 0.2F, -0.8F, 1.05F, 0.15F, -0.65F, -6F, 0.1F, -0.15F, 0.32F, 0, 0, 0), -0.08F, -0.25F, 0.35F),
            full(k(0.34F, 0.45F, 0.2F, 0.2F, -1.55F, -0.05F, -0.05F, 0.55F, 15F, 0.1F, -0.15F, 0.3F, 0, 0, 0), 0.22F, 0.3F, -0.75F),
            full(k(0.58F, 0.45F, 0.2F, 0.2F, -1.5F, -0.05F, -0.05F, 0.5F, 13F, 0.1F, -0.15F, 0.3F, 0, 0, 0), 0.2F, 0.28F, -0.7F),
            full(k(0.88F, 0.3F, 0.2F, 0.15F, -1.35F, 0.55F, 0.05F, 0.1F, 4F, 0.05F, -0.05F, 0.2F, 0, 0, 0), 0.06F, 0.1F, -0.2F)};
    public static final Key[] MACE_PIVOT_SWEEP = {
            full(k(0.08F, 0.34F, 0.67F, 0.14F, -1.35F, 0.55F, 0.05F, 1F, 14F, 0.35F, -0.15F, 0.05F, -10, 70, -20), 0.25F, 0.6F, -0.4F),
            full(k(0.22F, 0.35F, 0.57F, 0.16F, -1.35F, 0.55F, 0.05F, 1.1F, 12F, 0.4F, -0.15F, 0.05F, -10, 80, -20), 0.22F, 0.55F, -0.4F),
            full(k(0.36F, 0.29F, 1.2F, 0.14F, -1.2F, 0.6F, 0.1F, 0.1F, 10F, 0F, -0.1F, -0.15F, 0, -10, -10), 0.15F, 0.35F, -0.35F),
            full(k(0.6F, 0.29F, 1.25F, 0.14F, -1.2F, 0.6F, 0.1F, 0.05F, 10F, -0.3F, -0.15F, -0.1F, 0, -70, 10), 0.15F, 0.35F, -0.35F),
            full(k(0.88F, -0.45F, -0.4F, 0.15F, -1.35F, 0.55F, 0.05F, -0.3F, 5F, -0.15F, -0.2F, 0F, -20, -40, 20), 0.08F, 0.2F, -0.25F)};

    // ---- Boxing charge, gauntlets worn with a weapon, and plain items (§26a). Generated by tools/anim/weapon_poses.py. ----
    public static final Key[] BOX_CHARGE = {
            full(k(0.06F, 0.35F, 0.1F, 0.2F, 0.1F, -0.1F, -0.2F, 0.3F, 4F, 0.05F, -0.05F, 0.25F, 0, 0, 0), 0.15F, 0.45F, -0.45F),
            full(k(0.2F, 0.6F, 0.15F, 0.25F, 0.35F, -0.1F, -0.25F, 0.45F, 7F, 0.05F, -0.08F, 0.32F, 0, 0, 0), 0.2F, 0.55F, -0.5F),
            full(k(1F, 0.6F, 0.15F, 0.25F, 0.35F, -0.1F, -0.25F, 0.45F, 7F, 0.05F, -0.08F, 0.32F, 0, 0, 0), 0.2F, 0.55F, -0.5F)};
    public static final Key[] GAUNTLET_CROSS = {
            full(k(0.1F, -0.5F, -0.55F, 0.1F, 0.2F, -0.15F, -0.2F, -0.6F, -3F, 0.02F, -0.08F, 0.05F, -10, -15, 5), 0.02F, -0.25F, 0.35F),
            full(k(0.28F, -0.35F, -0.6F, 0.1F, 0.45F, -0.15F, -0.25F, -0.75F, -5F, 0.02F, -0.1F, 0.08F, -10, -20, 5), 0F, -0.25F, 0.42F),
            full(k(0.38F, 0.45F, 0.3F, 0.35F, -1.6F, -0.68F, 0F, 0.8F, 14F, 0.18F, -0.2F, 0.2F, -15, 25, -15), 0.12F, 0.6F, -0.65F),
            full(k(0.58F, 0.55F, 0.35F, 0.38F, -1.55F, -0.7F, 0F, 0.9F, 14F, 0.2F, -0.22F, 0.22F, -15, 28, -15), 0.12F, 0.6F, -0.65F),
            full(k(0.88F, -0.2F, 0.3F, 0.25F, -0.95F, -0.35F, -0.15F, 0.35F, 4F, 0.08F, -0.08F, 0.08F, -5, 12, -5), 0.05F, 0.2F, -0.25F)};
    public static final Key[] GAUNTLET_HOOK = {
            full(k(0.1F, -0.6F, 0.1F, 0.2F, -0.9F, -0.85F, -0.25F, -0.7F, 2F, 0.05F, -0.05F, 0.05F, -5, 0, 0), 0.08F, -0.3F, 0.35F),
            full(k(0.28F, -0.5F, 0.1F, 0.2F, -0.95F, -1.05F, -0.3F, -0.9F, 3F, 0.05F, -0.08F, 0.08F, -5, 0, 0), 0.1F, -0.32F, 0.42F),
            full(k(0.38F, 0.1F, 0.65F, 0.45F, -1.5F, 0.65F, 0F, 0.85F, 11F, 0.22F, -0.15F, 0.15F, -10, 35, -15), 0.12F, 0.5F, -0.5F),
            full(k(0.58F, 0.1F, 0.8F, 0.5F, -1.45F, 0.9F, 0F, 1.1F, 11F, 0.26F, -0.16F, 0.16F, -10, 42, -15), 0.12F, 0.5F, -0.52F),
            full(k(0.88F, -0.9F, 0.6F, 0.4F, -0.95F, -0.35F, -0.15F, 0.45F, 2F, 0.15F, 0F, 0.08F, 5, 25, -15), 0.03F, 0.2F, -0.2F)};
    public static final Key[] GAUNTLET_POMMEL = {
            full(k(0.1F, -1F, -0.15F, 0.1F, -2.11F, 1.58F, -0.61F, 0.5F, -5F, 0.05F, 0.12F, 0.18F, 35, 0, 0), -0.05F, 0.35F, -0.25F),
            full(k(0.28F, -0.95F, -0.15F, 0.1F, -1.98F, 1.62F, -0.6F, 0.62F, -8F, 0.05F, 0.15F, 0.25F, 45, 0, 0), -0.08F, 0.42F, -0.3F),
            full(k(0.38F, -1.45F, -0.35F, 0F, -1.79F, 0.75F, -0.49F, -0.35F, 17F, -0.12F, 0.1F, -0.35F, 60, 0, 0), 0.18F, -0.75F, 0.65F),
            full(k(0.58F, -1.42F, -0.35F, 0F, -1.79F, 0.75F, -0.49F, -0.32F, 15F, -0.12F, 0.1F, -0.32F, 58, 0, 0), 0.16F, -0.7F, 0.62F),
            full(k(0.88F, -1.1F, -0.1F, 0.1F, -1.89F, 0.98F, -0.32F, 0.15F, 3F, 0F, 0.05F, -0.05F, 20, 0, 0), 0.04F, -0.2F, 0.2F)};
    public static final Key[] GAUNTLET_SHOULDER = {
            full(k(0.1F, 0.3F, 0.3F, 0.25F, -1F, 0.35F, 0F, 0.3F, 2F, 0.15F, -0.2F, 0.1F, -20, 20, -10), 0.12F, 0.45F, -0.35F),
            full(k(0.28F, 0.45F, 0.35F, 0.3F, -1.05F, 0.4F, 0F, 0.45F, 0F, 0.18F, -0.25F, 0.15F, -25, 25, -10), 0.18F, 0.55F, -0.4F),
            full(k(0.38F, 0.75F, 0.3F, 0.35F, -1.25F, 0.7F, 0F, 1.15F, 24F, 0.25F, -0.35F, 0.25F, -30, 35, -15), 0.15F, 0.9F, -0.85F),
            full(k(0.6F, 0.75F, 0.3F, 0.35F, -1.2F, 0.7F, 0F, 1.2F, 21F, 0.25F, -0.35F, 0.25F, -30, 35, -15), 0.14F, 0.8F, -0.8F),
            full(k(0.88F, 0.4F, 0.4F, 0.35F, -0.8F, 0.3F, 0F, 0.7F, 6F, 0.15F, -0.2F, 0.1F, -15, 25, -10), 0.08F, 0.35F, -0.35F)};
    public static final Key[] ITEM_SWAT = {
            full(k(0.14F, -1.45F, 0.95F, 0.4F, -0.35F, 0F, -0.2F, 0.5F, -3F, 0.22F, 0.1F, 0.05F, 10, 40, -20), -0.04F, 0.25F, -0.2F),
            full(k(0.4F, -1.25F, -0.7F, 0.1F, 0.35F, 0.1F, -0.3F, -0.5F, 8F, -0.25F, -0.05F, -0.15F, -20, -45, 20), 0.1F, -0.4F, 0.35F),
            full(k(0.72F, -1.1F, -0.85F, 0.1F, 0.35F, 0.1F, -0.3F, -0.58F, 6F, -0.28F, -0.08F, -0.12F, -20, -50, 20), 0.08F, -0.35F, 0.3F)};
    public static final Key[] ITEM_BACKSWAT = {
            full(k(0.14F, -1.2F, -0.95F, 0.1F, 0.15F, 0.1F, -0.25F, -0.55F, 3F, -0.25F, 0F, 0F, 0, -45, 20), 0.06F, -0.25F, 0.25F),
            full(k(0.4F, -1.45F, 0.75F, 0.35F, -0.2F, 0F, -0.45F, 0.55F, 6F, 0.22F, 0.05F, -0.12F, 0, 45, -25), 0.05F, 0.35F, -0.4F),
            full(k(0.72F, -1.4F, 0.9F, 0.4F, -0.2F, 0F, -0.45F, 0.62F, 4F, 0.25F, 0.05F, -0.1F, 0, 50, -25), 0.04F, 0.3F, -0.35F)};
    public static final Key[] ITEM_BONK = {
            full(k(0.16F, -2.85F, 0.15F, 0.25F, -0.6F, 0.1F, -0.3F, 0.35F, -8F, 0.08F, 0.35F, 0.12F, 45, 5, -10), -0.15F, 0.35F, -0.25F),
            full(k(0.42F, -0.75F, -0.25F, 0.05F, 0.45F, 0.15F, -0.3F, -0.4F, 16F, -0.05F, -0.2F, -0.2F, -60, -5, 5), 0.28F, -0.55F, 0.5F),
            full(k(0.74F, -0.65F, -0.25F, 0.05F, 0.4F, 0.15F, -0.3F, -0.36F, 13F, -0.05F, -0.22F, -0.18F, -58, -5, 5), 0.24F, -0.5F, 0.45F)};

    private static final java.util.Map<Key[], float[][]> JOINTS = new java.util.IdentityHashMap<>();
    /** Main-hand wrist cock per key (see {@link #sampleWrist}); declared before the static block that fills it. */
    private static final java.util.Map<Key[], float[]> WRISTS = new java.util.IdentityHashMap<>();

    static {
        joints(SWING, 1.0F, 0.6F, 0.15F, 0.15F, 0.6F, 0.2F, 0.2F, 0.6F, 0.2F);
        joints(SWING_BACK, 1.3F, 0.6F, 0.15F, 0.2F, 0.6F, 0.2F, 0.25F, 0.6F, 0.2F);
        joints(SWING_CHOP, 1.2F, 0.7F, 0.1F, 0.1F, 0.6F, 0.45F, 0.15F, 0.6F, 0.4F);
        joints(SWING_THRUST, 1.6F, 0.7F, 0.25F, 0F, 0.6F, 0.3F, 0.05F, 0.6F, 0.3F);
        joints(SLASH, 1.0F, 0.6F, 0.15F, 0.15F, 0.6F, 0.3F, 0.2F, 0.6F, 0.25F);
        joints(SLAM, 1.2F, 1.2F, 0.1F, 0.1F, 0.1F, 0.6F, 0.2F, 0.2F, 0.5F);
        joints(PUNCH, 1.8F, 1.2F, 0.3F, 0F, 1.0F, 0.3F, 0.05F, 1.0F, 0.25F);
        joints(SCATTER_FEED, 0.9F, 0.7F, 0.2F, 0.35F, 0.6F, 0.15F, 0.15F, 0.3F, 0.2F, 0.1F, 0.3F, 0.2F);
        joints(THROW, 1.4F, 0.5F, 0.15F, 0.1F, 0.5F, 0.2F, 0.15F, 0.5F, 0.2F);
        joints(GUARD, 1.1F, 1.3F, 0.2F, 1.1F, 1.3F, 0.2F);
        joints(CAST_UP, 0.2F, 0.5F, 0.1F, 0.2F, 0.5F, 0.1F);
        joints(NOVA, 1.2F, 1.2F, 0.2F, 0.1F, 0.1F, 0.35F, 0.1F, 0.1F, 0.3F);
        joints(PUSH, 1.4F, 1.4F, 0.2F, 0F, 0F, 0.3F, 0.05F, 0.05F, 0.25F);
        joints(ROAR, 0.6F, 0.6F, 0.3F, 0.6F, 0.6F, 0.3F);
        joints(DASH, 0.9F, 0.9F, 0.5F, 0.9F, 0.9F, 0.5F);
        joints(BOX_GUARD, 1.7F, 1.8F, 0.25F);
        joints(JAB, 1.95F, 1.8F, 0.35F, 0.03F, 1.85F, 0.4F, 0.08F, 1.8F, 0.35F);
        joints(CROSS, 1.8F, 2F, 0.4F, 1.9F, 0.02F, 0.55F, 1.9F, 0.08F, 0.5F);
        joints(HOOK, 1.5F, 1.8F, 0.5F, 1.35F, 1.9F, 0.5F, 1.35F, 1.9F, 0.45F);
        joints(UPPERCUT, 1.85F, 1.6F, 1.1F, 1.9F, 0.9F, 0.1F, 1.9F, 0.95F, 0.1F);
        joints(PICK, 1.3F, 0.4F, 0.15F, 0.2F, 0.4F, 0.3F, 0.25F, 0.4F, 0.3F);
        joints(AXE_CHOP, 1.2F, 0.6F, 0.2F, 0.1F, 0.6F, 0.45F, 0.15F, 0.6F, 0.4F);
        joints(AXE_LOG_CHOP, 1.35F, 0.6F, 0.2F, 1.25F, 0.6F, 0.4F, 0.15F, 0.6F, 0.35F);
        joints(AXE_SPRINT, 1.35F, 0.7F, 0.2F, 1.0F, 0.7F, 0.35F, 0.18F, 0.65F, 0.3F);
        joints(INTERACT, 0.35F, 0.25F, 0.05F, 0.3F, 0.25F, 0.05F, 0.1F, 0.2F, 0.05F);
        joints(SHOVEL, 0.6F, 0.7F, 0.35F, 0.5F, 0.6F, 0.7F, 0.6F, 0.7F, 0.25F, 0.6F, 0.7F, 0.2F);
        joints(HOE, 0.2F, 0.3F, 0.2F, 1.0F, 0.3F, 0.15F, 1.0F, 0.3F, 0.15F);
        joints(STAB, 1.6F, 0.6F, 0.3F, 0.05F, 0.6F, 0.35F, 0.1F, 0.6F, 0.35F);
        joints(PLACE, 0.7F, 0.3F, 0.1F, 0.2F, 0.3F, 0.15F, 0.25F, 0.3F, 0.15F);
        joints(FLICK, 1.2F, 0.3F, 0.1F, 0.3F, 0.3F, 0.1F, 0.35F, 0.3F, 0.1F);
        joints(TAP, 0.6F, 0.3F, 0.1F, 0.3F, 0.3F, 0.1F, 0.3F, 0.3F, 0.1F);
        joints(PLACE_WOODEN_CHAIR, 0.75F, 0.35F, 0.2F, 0.3F, 0.3F, 0.35F, 0.3F, 0.3F, 0.3F);
        joints(PLACE_CUSHIONED_ARMCHAIR, 0.9F, 0.8F, 0.3F, 0.45F, 0.6F, 0.6F, 0.4F, 0.55F, 0.5F);
        joints(PLACE_DINING_TABLE, 0.6F, 0.6F, 0.15F, 0.25F, 0.25F, 0.4F, 0.25F, 0.25F, 0.35F);
        joints(PLACE_WRITING_DESK, 0.85F, 0.75F, 0.35F, 0.4F, 0.5F, 0.7F, 0.35F, 0.45F, 0.6F);
        joints(PLACE_SKYWOOD_STRIPPED_LOG, 0.7F, 0.35F, 0.1F, 0.25F, 0.3F, 0.1F, 0.3F, 0.35F, 0.1F);
        joints(PLACE_SKYWOOD_WOOD, 0.7F, 0.35F, 0.1F, 0.25F, 0.3F, 0.1F, 0.3F, 0.35F, 0.1F);
        joints(PLACE_SKYWOOD_STRIPPED_WOOD, 0.7F, 0.35F, 0.1F, 0.25F, 0.3F, 0.1F, 0.3F, 0.35F, 0.1F);
        joints(PLACE_SKYWOOD_SLAB, 0.65F, 0.3F, 0.1F, 0.2F, 0.35F, 0.1F, 0.2F, 0.3F, 0.1F);
        joints(PLACE_SKYWOOD_STAIRS, 0.8F, 0.35F, 0.1F, 0.25F, 0.35F, 0.1F, 0.3F, 0.35F, 0.1F);
        joints(PLACE_SKYWOOD_FENCE, 0.75F, 0.35F, 0.15F, 0.3F, 0.35F, 0.1F, 0.3F, 0.3F, 0.1F);
        joints(PLACE_SKYWOOD_FENCE_GATE, 0.85F, 0.4F, 0.15F, 0.3F, 0.4F, 0.15F, 0.35F, 0.4F, 0.15F);
        joints(PLACE_SKYWOOD_DOOR, 0.8F, 0.45F, 0.15F, 0.25F, 0.4F, 0.15F, 0.3F, 0.4F, 0.15F);
        joints(PLACE_SKYWOOD_TRAPDOOR, 0.6F, 0.3F, 0.1F, 0.2F, 0.3F, 0.1F, 0.2F, 0.3F, 0.1F);
        joints(PLACE_SKYWOOD_BUTTON, 0.5F, 0.25F, 0.1F, 0.15F, 0.25F, 0.1F, 0.2F, 0.25F, 0.1F);
        joints(PLACE_SKYWOOD_PRESSURE_PLATE, 0.55F, 0.25F, 0.1F, 0.15F, 0.25F, 0.1F, 0.2F, 0.25F, 0.1F);
        joints(PLACE_SKYWOOD_SAPLING, 0.45F, 0.25F, 0.1F, 0.2F, 0.25F, 0.1F, 0.2F, 0.25F, 0.1F);
        joints(PLACE_BAOBAB_STRIPPED_LOG, 0.7F, 0.35F, 0.1F, 0.25F, 0.3F, 0.1F, 0.3F, 0.35F, 0.1F);
        joints(PLACE_BAOBAB_WOOD, 0.7F, 0.35F, 0.1F, 0.25F, 0.3F, 0.1F, 0.3F, 0.35F, 0.1F);
        joints(PLACE_BAOBAB_STRIPPED_WOOD, 0.7F, 0.35F, 0.1F, 0.25F, 0.3F, 0.1F, 0.3F, 0.35F, 0.1F);
        joints(PLACE_BAOBAB_SLAB, 0.65F, 0.3F, 0.1F, 0.2F, 0.35F, 0.1F, 0.2F, 0.3F, 0.1F);
        joints(PLACE_BAOBAB_STAIRS, 0.8F, 0.35F, 0.1F, 0.25F, 0.35F, 0.1F, 0.3F, 0.35F, 0.1F);
        joints(PLACE_BAOBAB_FENCE, 0.75F, 0.35F, 0.15F, 0.3F, 0.35F, 0.1F, 0.3F, 0.3F, 0.1F);
        joints(PLACE_BAOBAB_FENCE_GATE, 0.85F, 0.4F, 0.15F, 0.3F, 0.4F, 0.15F, 0.35F, 0.4F, 0.15F);
        joints(PLACE_BAOBAB_DOOR, 0.8F, 0.45F, 0.15F, 0.25F, 0.4F, 0.15F, 0.3F, 0.4F, 0.15F);
        joints(PLACE_BAOBAB_TRAPDOOR, 0.6F, 0.3F, 0.1F, 0.2F, 0.3F, 0.1F, 0.2F, 0.3F, 0.1F);
        joints(PLACE_BAOBAB_BUTTON, 0.5F, 0.25F, 0.1F, 0.15F, 0.25F, 0.1F, 0.2F, 0.25F, 0.1F);
        joints(PLACE_BAOBAB_PRESSURE_PLATE, 0.55F, 0.25F, 0.1F, 0.15F, 0.25F, 0.1F, 0.2F, 0.25F, 0.1F);
        joints(PLACE_BAOBAB_SAPLING, 0.45F, 0.25F, 0.1F, 0.2F, 0.25F, 0.1F, 0.2F, 0.25F, 0.1F);
        joints(USE_BOND_CRYSTAL, 0.72F, 0.34F, 0.08F, 0.22F, 0.32F, 0.08F, 0.31F, 0.3F, 0.08F);
        joints(USE_REGIONAL_MAP, 0.72F, 0.34F, 0.08F, 0.22F, 0.32F, 0.08F, 0.31F, 0.3F, 0.08F);
        joints(OPEN_BACKPACK, 0.9F, 0.6F, 0.12F, 0.55F, 0.6F, 0.12F, 0.15F, 0.4F, 0.08F);
        joints(SKILL_CURSED_EDGE, 1.6F, 0.7F, 0.25F, 0.1F, 0.6F, 0.45F, 0.15F, 0.6F, 0.4F);
        joints(SKILL_COLOSSUS_BREAKER, 1.5F, 1.1F, 0.6F, 0.1F, 0.2F, 0.9F, 0.15F, 0.2F, 0.75F);
        joints(SKILL_IRON_KNUCKLE, 1.8F, 1.6F, 0.35F, 0.05F, 1.6F, 0.45F, 0.1F, 1.6F, 0.4F);
        joints(SKILL_RICOCHET_BOLT, 1.4F, 0.6F, 0.2F, 0.1F, 0.55F, 0.25F, 0.15F, 0.55F, 0.2F);
        joints(SKILL_RIPOSTE_STANCE, 1.35F, 1.05F, 0.25F, 1.1F, 1.2F, 0.25F, 1.15F, 1.1F, 0.2F);
        joints(SKILL_AEGIS_BASTION, 1.15F, 1.4F, 0.4F, 1.35F, 1.1F, 0.45F, 1.3F, 1.1F, 0.4F);
        joints(SKILL_TEMPEST_CALL, 0.4F, 0.55F, 0.2F, 0.2F, 0.5F, 0.2F, 0.2F, 0.5F, 0.2F);
        joints(SKILL_PACK_HOWL, 0.65F, 0.65F, 0.35F, 0.65F, 0.65F, 0.35F, 0.65F, 0.65F, 0.35F);
        joints(SKILL_SOLAR_CATACLYSM, 1.3F, 1.3F, 0.35F, 0.15F, 0.2F, 0.5F, 0.2F, 0.2F, 0.45F);
        joints(SKILL_SOUL_SHACKLE, 1.3F, 1.5F, 0.4F, 0.15F, 1.3F, 0.35F, 0.2F, 1.3F, 0.3F);
        joints(SKILL_SECOND_WIND, 0.8F, 0.8F, 0.55F, 0.8F, 0.8F, 0.55F, 0.8F, 0.8F, 0.5F);
        joints(SKILL_BLOODLUST, 1.0F, 1.0F, 0.35F, 0.75F, 0.75F, 0.35F, 0.75F, 0.75F, 0.35F);
        joints(SKILL_DASH, 1.1F, 0.9F, 0.65F, 1.0F, 0.9F, 0.6F, 1.0F, 0.9F, 0.6F);
        joints(SKILL_SHADOW_STEP, 1.25F, 0.85F, 0.45F, 0.1F, 0.65F, 0.4F, 0.15F, 0.65F, 0.4F);
        joints(INTERACT_BLOCK, 0.5F, 0.3F, 0.1F, 0.3F, 0.25F, 0.08F, 0.2F, 0.2F, 0.08F);
        joints(INTERACT_ENTITY, 0.7F, 0.45F, 0.12F, 0.4F, 0.35F, 0.1F, 0.25F, 0.25F, 0.08F);
        joints(MAGIC_WAND_OPEN, 0.9F, 0.4F, 0.12F, 0.9F, 0.4F, 0.12F);
        joints(MAGIC_WAND_FLICK, 0.9F, 0.4F, 0.12F, 0.08F, 0.35F, 0.15F, 0.15F, 0.35F, 0.12F);
        joints(MAGIC_WAND_BACKHAND, 1.1F, 0.4F, 0.12F, 0.1F, 0.35F, 0.15F, 0.15F, 0.35F, 0.12F);
        joints(MAGIC_WAND_PUSH, 1.3F, 1.3F, 0.25F, 0.05F, 0.05F, 0.3F, 0.1F, 0.1F, 0.25F);
        joints(MAGIC_WAND_CHARGE, 0.15F, 0.6F, 0.25F, 0.15F, 0.6F, 0.3F);
        joints(MAGIC_STAFF_OPEN, 0.7F, 0.5F, 0.3F, 0.7F, 0.5F, 0.3F);
        joints(MAGIC_STAFF_CHARGE, 0.55F, 0.35F, 0.4F, 0.55F, 0.35F, 0.5F);
        joints(MAGIC_STAFF_THRUST, 0.55F, 0.35F, 0.4F, 0.1F, 0.4F, 0.55F, 0.15F, 0.4F, 0.45F);
        joints(MAGIC_BACKLASH, 0.9F, 0.9F, 0.45F, 0.5F, 0.5F, 0.25F);
        joints(MAGIC_SNAP, 0.7F, 0.6F, 0.12F, 0.6F, 0.1F, 0.15F, 0.6F, 0.15F, 0.12F);
        joints(MAGIC_BLINK, 1.2F, 1.2F, 0.6F, 0.6F, 0.6F, 0.3F);
        joints(MAGIC_REPULSE, 1.2F, 1.2F, 0.3F, 0.1F, 0.1F, 0.35F, 0.15F, 0.15F, 0.3F);
        joints(MAGIC_WARD, 0.7F, 0.15F, 0.2F, 0.7F, 0.15F, 0.2F);
        joints(MAGIC_WARD_PERFECT, 0.7F, 0.05F, 0.2F, 0.7F, 0.1F, 0.18F);
        joints(MAGIC_WARD_BREAK, 0.8F, 0.9F, 0.45F, 0.6F, 0.6F, 0.25F);
        joints(PLACE_BLOCK, 0.9F, 0.55F, 0.2F, 0.65F, 0.45F, 0.15F, 0.55F, 0.4F, 0.15F);
        joints(HEAVY_SLASH_1, 0.55F, 0.55F, 0.3F, 0.7F, 0.97F, 0.4F, 0.1F, 0F, 0.72F, 0.05F, 0F, 0.75F, 0.25F, 0F, 0.35F);
        joints(HEAVY_SLASH_2, 0.05F, 0F, 0.68F, 0.05F, 0F, 0.78F, 0.25F, 0F, 0.4F, 0.55F, 0F, 0.42F, 0.6F, 0F, 0.25F);
        joints(HEAVY_SPIN, 0.1F, 0F, 0.65F, 0.1F, 0F, 0.8F, 0.05F, 0F, 0.7F, 0.05F, 0F, 0.75F, 0.15F, 0F, 0.4F);
        joints(HEAVY_CHARGE, 1F, 0.1F, 0.6F, 1.5F, 0.03F, 0.85F, 1.5F, 0.01F, 0.85F);
        joints(HEAVY_SLAM, 1.35F, 0F, 0.7F, 0.8F, 0F, 0.55F, 0.05F, 0F, 1.05F, 0.05F, 0F, 1F, 0.3F, 0F, 0.45F);
        joints(FLAT_BLADE_GUARD, 1.05F, 0.01F, 0.45F, 1.05F, 0.01F, 0.45F);
        joints(LIGHT_THRUST, 1.2F, 0.7F, 0.3F, 0F, 0.4F, 0.65F, 0F, 0.4F, 0.6F);
        joints(JUMP_ATTACK, 0.8F, 0.14F, 1.25F, 0.05F, 0F, 0.8F, 0.05F, 0F, 0.7F);
        joints(PLUNGE_ATTACK, 0.4F, 0F, 1.1F, 0.05F, 0F, 1.3F, 0.05F, 0F, 1.45F, 0.25F, 0F, 0.7F);
        joints(WHIP_LASH, 1.6F, 0.4F, 0.3F, 0F, 0.35F, 0.5F, 0.1F, 0.35F, 0.45F);
        joints(SCYTHE_REAP, 0.3F, 0F, 0.65F, 0.3F, 0F, 0.8F, 0.2F, 1.13F, 0.85F, 0.25F, 0.63F, 0.55F);
        joints(DAGGER_FLURRY, 1.25F, 1.25F, 0.3F, 0F, 1.25F, 0.45F, 1.2F, 1.25F, 0.4F, 0F, 1.25F, 0.5F, 0.1F, 1.2F, 0.45F);
        joints(SPEAR_SWEEP, 0.35F, 0F, 0.5F, 0.35F, 0F, 0.6F, 0.15F, 0F, 0.6F, 0.25F, 0F, 0.45F);
        joints(SWORD_CUT_DIAG, 0.6F, 1F, 0.3F, 0.8F, 1F, 0.4F, 0.05F, 0.5F, 0.7F, 0.05F, 0.5F, 0.75F, 0.3F, 0.9F, 0.3F);
        joints(SWORD_CUT_RISE, 0.05F, 0.9F, 0.6F, 0.05F, 0.9F, 0.7F, 0.25F, 0.5F, 0.4F, 0.55F, 0.5F, 0.45F, 0.6F, 0.9F, 0.25F);
        joints(SWORD_LUNGE, 0.9F, 0.9F, 0.45F, 1F, 0.9F, 0.6F, 0F, 0.5F, 0.9F, 0F, 0.5F, 0.85F, 0.3F, 0.9F, 0.35F);
        joints(SWORD_OVERHEAD, 0.6F, 0.6F, 0.2F, 0.9F, 0.6F, 0.25F, 0.05F, 0.4F, 1F, 0.05F, 0.4F, 0.95F, 0.3F, 0.9F, 0.4F);
        joints(SWORD_LEAP_CLEAVE, 0.4F, 0.9F, 1.2F, 0.4F, 0.9F, 1.4F, 0.7F, 0.5F, 1.3F, 0.05F, 0.4F, 1.4F, 0.05F, 0.4F, 1.35F, 0.3F, 0.9F, 0.45F);
        joints(BLADE_CUT_FLAT, 0F, 1F, 0.4F, 0F, 1F, 0.5F, 0F, 0.5F, 0.55F, 0F, 0.5F, 0.55F, 0.25F, 1F, 0.3F);
        joints(BLADE_CUT_BACK, 0F, 1F, 0.45F, 0F, 1F, 0.5F, 0F, 0.5F, 0.5F, 0F, 0.5F, 0.5F, 0.25F, 1F, 0.3F);
        joints(BLADE_SPIN_CUT, 0F, 0.3F, 0.6F, 0F, 0.3F, 0.75F, 0F, 0.1F, 0.65F, 0F, 0.1F, 0.7F, 0.2F, 1F, 0.4F);
        joints(BLADE_CROSS_CUT, 0.6F, 1F, 0.35F, 0.05F, 0.5F, 0.65F, 0.6F, 1F, 0.5F, 0.05F, 0.5F, 0.7F, 0.05F, 0.5F, 0.7F, 0.3F, 1F, 0.35F);
        joints(BLADE_DASH_CUT, 0.3F, 1F, 1.3F, 0.3F, 1F, 1.45F, 0F, 0.3F, 1.1F, 0F, 0.3F, 1.05F, 0.25F, 1F, 0.4F);
        joints(KATANA_DRAW, 0.5F, 0.8F, 0.8F, 0.55F, 0.8F, 0.95F, 0F, 0.6F, 0.9F, 0F, 0.6F, 0.85F, 0F, 0.9F, 0.3F);
        joints(KATANA_KESA, 0.55F, 0.46F, 0.3F, 0.7F, 0.97F, 0.4F, 0.1F, 0F, 0.75F, 0.05F, 0F, 0.78F, 0.6F, 0F, 0.3F);
        joints(KATANA_RISE, 0.05F, 0F, 0.7F, 0.05F, 0F, 0.8F, 0.25F, 0F, 0.5F, 0.55F, 0F, 0.5F, 0.7F, 0F, 0.3F);
        joints(KATANA_OVERHEAD, 0.6F, 0F, 0.25F, 0.9F, 0F, 0.3F, 0.05F, 0F, 0.95F, 0.05F, 0F, 0.9F, 0.6F, 0F, 0.35F);
        joints(KATANA_FLASH, 0.48F, 0.8F, 1.4F, 0.47F, 0.8F, 1.55F, 0F, 0.3F, 1.2F, 0F, 0.3F, 1.15F, 0.16F, 0.8F, 0.6F, 0.5F, 0.8F, 0.25F);
        joints(RAPIER_LUNGE, 0.4F, 1.4F, 0.55F, 0.55F, 1.4F, 0.65F, 0F, 0.2F, 1F, 0F, 0.2F, 0.95F, 0.43F, 1.4F, 0.45F);
        joints(RAPIER_DOUBLE, 0.4F, 1.4F, 0.5F, 0F, 1.4F, 0.6F, 0.46F, 1.4F, 0.55F, 0F, 1.4F, 0.7F, 0.4F, 1.4F, 0.45F);
        joints(RAPIER_FLICK, 0F, 1.4F, 0.45F, 0F, 1.4F, 0.5F, 0F, 1.4F, 0.55F, 0F, 1.4F, 0.55F, 0.4F, 1.4F, 0.45F);
        joints(RAPIER_RISING, 0.6F, 1F, 1.35F, 0.34F, 1F, 1.5F, 0F, 1.4F, 0.6F, 0F, 1.4F, 0.55F, 0.4F, 1.4F, 0.45F);
        joints(RAPIER_FLECHE, 0.45F, 1.4F, 0.8F, 0.37F, 1.4F, 1F, 0F, 0.2F, 0.7F, 0F, 0.2F, 0.7F, 0.4F, 1.4F, 0.45F);
        wrists(SWORD_LUNGE, 0F, 0F, 1.4F, 1.4F, 0.6F);
        wrists(RAPIER_LUNGE, 0.85F, 0.8F, 1.4F, 1.4F, 0.85F);
        wrists(RAPIER_DOUBLE, 0.85F, 1.4F, 0.85F, 1.4F, 0.85F);
        wrists(RAPIER_FLICK, 0.3F, 0.3F, 0.8F, 0.8F, 0.85F);
        wrists(RAPIER_RISING, 0.9F, 0.9F, 1.35F, 1.35F, 0.85F);
        wrists(RAPIER_FLECHE, 0.85F, 0.8F, 1.4F, 1.4F, 0.85F);
        joints(SPEAR_THRUST, 0.8F, 0F, 0.45F, 0.95F, 0F, 0.55F, 0F, 0F, 0.85F, 0.04F, 0F, 0.8F, 0.8F, 0F, 0.35F);
        joints(SPEAR_OVERHEAD, 0.8F, 0F, 0.35F, 0.9F, 0.02F, 0.45F, 0.05F, 0F, 1F, 0.05F, 0F, 0.95F, 0.8F, 0F, 0.4F);
        joints(SPEAR_DRIVE, 1F, 0F, 1F, 1.09F, 0F, 1.15F, 0F, 0F, 1F, 0F, 0F, 0.95F, 0.8F, 0F, 0.4F);
        joints(SPEAR_SKEWER, 1.3F, 0F, 1.35F, 1.35F, 0F, 1.5F, 0.5F, 0F, 1.3F, 0.05F, 0F, 1.45F, 0.05F, 0F, 1.4F, 0.8F, 0F, 0.45F);
        joints(DAGGER_SLASH, 0.1F, 0.5F, 0.7F, 0.2F, 0.5F, 0.8F, 0F, 0.8F, 0.75F, 0F, 0.8F, 0.7F, 0.73F, 1.2F, 0.5F);
        joints(DAGGER_STAB_LOW, 1.15F, 1.25F, 1.2F, 1.38F, 1.25F, 1.35F, 0.21F, 0.5F, 1.1F, 0F, 0.5F, 1.05F, 0.73F, 1.2F, 0.5F);
        joints(DAGGER_SPIN, 0F, 0.3F, 1.2F, 0F, 0.3F, 1.35F, 0F, 0.1F, 1.2F, 0F, 0.1F, 1.2F, 0.73F, 1.2F, 0.5F);
        joints(DAGGER_POUNCE, 1.3F, 1.2F, 1.6F, 1.35F, 1.2F, 1.75F, 0.7F, 0.6F, 1.4F, 0.05F, 0.5F, 1.5F, 0.05F, 0.5F, 1.45F, 1.1F, 1.2F, 0.5F);
        joints(MACE_CHOP, 0F, 0.9F, 0.3F, 0F, 0.9F, 0.4F, 0F, 0.9F, 0.75F, 0F, 0.9F, 0.7F, 0F, 0.9F, 0.3F);
        joints(MACE_BACKHAND, 0.05F, 0.9F, 0.6F, 0.05F, 0.9F, 0.7F, 0.25F, 0.9F, 0.4F, 0.55F, 0.9F, 0.45F, 0.5F, 0.9F, 0.25F);
        joints(MACE_CRESCENT, 0F, 0.9F, 0.45F, 0F, 0.9F, 0.55F, 0F, 0.5F, 0.6F, 0.04F, 0.5F, 0.6F, 0.3F, 0.9F, 0.3F);
        joints(MACE_LEAP_SLAM, 0.4F, 0.9F, 1.3F, 0.4F, 0.9F, 1.45F, 0F, 0.5F, 1.35F, 0F, 0.4F, 1.45F, 0.01F, 0.4F, 1.4F, 0.27F, 0.9F, 0.45F);
        joints(MACE_SHIELD_BASH, 1.2F, 1.4F, 0.45F, 1.25F, 1.5F, 0.55F, 1.25F, 0.15F, 0.85F, 1.25F, 0.2F, 0.8F, 1.1F, 0.9F, 0.35F);
        joints(MACE_PIVOT_SWEEP, 0F, 0.9F, 1.2F, 0F, 0.9F, 1F, 0F, 1.1F, 0.75F, 0F, 1.1F, 0.75F, 0.25F, 0.9F, 0.4F);
        joints(BOX_CHARGE, 1.85F, 1.8F, 0.7F, 2.05F, 2F, 0.95F, 2.05F, 2F, 0.95F);
        joints(GAUNTLET_CROSS, 0.6F, 2F, 0.4F, 0.6F, 2.1F, 0.5F, 0.35F, 0F, 0.65F, 0.35F, 0.05F, 0.65F, 0.5F, 1.2F, 0.3F);
        joints(GAUNTLET_HOOK, 0.7F, 1.5F, 0.55F, 0.7F, 1.5F, 0.7F, 0.4F, 1.25F, 0.6F, 0.4F, 1.35F, 0.6F, 0.6F, 1.1F, 0.3F);
        joints(GAUNTLET_POMMEL, 1.6F, 0F, 0.45F, 1.8F, 0F, 0.6F, 0.25F, 0F, 0.75F, 0.3F, 0F, 0.72F, 0.9F, 0.01F, 0.35F);
        joints(GAUNTLET_SHOULDER, 0.2F, 1.7F, 0.8F, 0.2F, 1.9F, 1.1F, 0.1F, 1.95F, 0.75F, 0.1F, 1.95F, 0.8F, 0.15F, 1.2F, 0.45F);
        joints(ITEM_SWAT, 1.2F, 0.6F, 0.2F, 0.25F, 0.5F, 0.35F, 0.3F, 0.5F, 0.3F);
        joints(ITEM_BACKSWAT, 1.1F, 0.5F, 0.3F, 0.2F, 0.5F, 0.35F, 0.25F, 0.5F, 0.3F);
        joints(ITEM_BONK, 1.3F, 0.7F, 0.25F, 0.1F, 0.4F, 0.65F, 0.12F, 0.4F, 0.6F);
        wrists(GAUNTLET_POMMEL, -0.5F, -0.6F, -0.95F, -0.95F, -0.2F);
        joints(DODGE_ROLL, 1.6F, 1.6F, 2F, 1.6F, 1.6F, 2F, 0.8F, 0.8F, 0.9F);
        joints(BACKSTEP, 0.9F, 1F, 0.55F, 0.8F, 0.95F, 0.45F);
        joints(SKILL_SEVERING_DRAW, 1.7F, 1.2F, 0.55F, 1.8F, 1.25F, 0.6F, 0.1F, 0.3F, 0.65F, 0.15F, 0.3F, 0.45F);
        joints(SKILL_HEAVEN_PARTING_ARC, 1.3F, 0.6F, 0.25F, 0.1F, 0.6F, 0.3F, 0.15F, 0.6F, 0.35F, 0.1F, 0.2F, 0.6F,
                0.05F, 0.1F, 0.9F, 0.1F, 0.15F, 0.55F);
        joints(SKILL_SANCTUM_HYMN, 1.5F, 1.5F, 0.05F, 1.55F, 1.55F, 0.05F, 0.2F, 0.2F, 0F, 0.25F, 0.25F, 0F);
        joints(SKILL_VOW_OF_TEN_LIGHTS, 0.4F, 0.4F, 0.2F, 0.1F, 0.1F, 0F, 0.3F, 0.3F, 0.05F, 0.3F, 0.3F, 0.05F);
        joints(SKILL_HEAVEN_SCORNING_PALM, 1.9F, 0.9F, 0.5F, 2F, 0.95F, 0.55F, 0.05F, 0.4F, 0.8F, 0.1F, 0.4F, 0.6F);
        joints(SKILL_BLOOD_DEMON_ASCENSION, 2F, 2F, 0.55F, 2.1F, 2.1F, 0.6F, 0.2F, 0.2F, 0.5F, 0.25F, 0.25F, 0.4F);
        joints(SKILL_SWORD_FLIGHT, 0.6F, 0.3F, 0.05F, 0.3F, 0.3F, 0.85F, 0.2F, 0.2F, 0.45F);
        joints(SKILL_MYRIAD_SWORD_ARRAY, 0.9F, 0.4F, 0.3F, 0.15F, 0.6F, 0.25F, 0.05F, 0.5F, 0.3F, 0.05F, 0.45F, 0.25F);
        joints(SWORD_RIDE_STANCE, 0.45F, 0.4F, 0.55F);
    }

    static void joints(Key[] keys, float... v) {
        float[][] rows = new float[keys.length][3];
        for (int i = 0; i < keys.length; i++) System.arraycopy(v, i * 3, rows[i], 0, 3);
        JOINTS.put(keys, rows);
    }

    /**
     * Wrist cock per key, radians: the main hand tips the held item toward the forearm (see
     * AnimatedPlayerModel.translateToHand). Minecraft holds items square to the forearm, so without it a
     * thrust leaves the point at the hip; ~1.4 runs the blade on from a locked-out arm. Generated by
     * tools/anim/weapon_poses.py ("wrist=" on a key).
     */

    static void wrists(Key[] keys, float... v) {
        WRISTS.put(keys, v);
    }

    /** Main-hand wrist cock at time t, eased between keys like {@link #sampleJoints}; 0 for poses without one. */
    public static float sampleWrist(Key[] keys, float t) {
        int i = segment(keys, t);
        return wristBetween(keys, i, eased(keys, i, t));
    }

    /** Wrist cock {@code f} of the way from key i to the next. */
    static float wristBetween(Key[] keys, int i, float f) {
        float[] rows = WRISTS.get(keys);
        if (rows == null) return 0F;
        return i >= rows.length - 1 ? rows[rows.length - 1] : Mth.lerp(f, rows[i], rows[i + 1]);
    }

    /** {main elbow, off elbow, knees} at time t, eased between keys like {@link #sample}. */
    public static float[] sampleJoints(Key[] keys, float t) {
        int i = segment(keys, t);
        return jointsBetween(keys, i, eased(keys, i, t));
    }

    /** Joint bends {@code f} of the way from key i to the next. */
    static float[] jointsBetween(Key[] keys, int i, float f) {
        float[][] rows = JOINTS.get(keys);
        if (rows == null) return new float[3];
        if (i >= rows.length - 1) return rows[rows.length - 1];
        float[] out = new float[3];
        for (int j = 0; j < 3; j++) out[j] = Mth.lerp(f, rows[i][j], rows[i + 1][j]);
        return out;
    }

    /** The key at or before time t (the first one before that, the last one after the end). */
    private static int segment(Key[] keys, float t) {
        int i = 0;
        while (i < keys.length - 1 && t > keys[i + 1].t()) i++;
        return i;
    }

    /** How far from key i to the next, easing out so the strike snaps. */
    private static float eased(Key[] keys, int i, float t) {
        if (i >= keys.length - 1 || t <= keys[i].t()) return 0F;
        float f = 1F - (t - keys[i].t()) / (keys[i + 1].t() - keys[i].t());
        return 1F - f * f * f;
    }

    public static Key[] keys(PlayerAnim anim) {
        return switch (anim) {
            case SLASH -> SLASH; case SLAM -> SLAM; case PUNCH -> PUNCH; case THROW -> THROW; case GUARD -> GUARD;
            case CAST_UP -> CAST_UP; case NOVA -> NOVA; case PUSH -> PUSH; case ROAR -> ROAR; case DASH -> DASH;
            case BOND_CRYSTAL -> USE_BOND_CRYSTAL;
            case INTERACT -> INTERACT;
            case BACKPACK_OPEN -> OPEN_BACKPACK;
            case MAP_CHART -> USE_REGIONAL_MAP;
            case WEAPON_FIST -> JAB;
            case WEAPON_DAGGER -> STAB;
            case WEAPON_SWORD -> SWING;
            case WEAPON_SWORD_BACK -> SWING_BACK;
            case WEAPON_TRIDENT -> STAB;
            case WEAPON_AXE -> AXE[0];
            case WEAPON_MACE -> SLAM;
            case WEAPON_HEAVY -> AXE[0];
            // TODO(claude-art): per-weapon-class guard raise, parry deflect, riposte, shield bash, run-slash, and draw poses.
            case GUARD_RAISE, PARRY_DEFLECT -> GUARD;
            case RIPOSTE -> AXE[0];
            case SHIELD_BASH -> PUSH;
            case RUN_SLASH -> SWING;
            case DRAW_LIGHT, DRAW_MEDIUM, DRAW_HEAVY -> INTERACT;
            case SKILL_CURSED_EDGE -> SKILL_CURSED_EDGE;
            case SKILL_COLOSSUS_BREAKER -> SKILL_COLOSSUS_BREAKER;
            case SKILL_IRON_KNUCKLE -> SKILL_IRON_KNUCKLE;
            case SKILL_RICOCHET_BOLT -> SKILL_RICOCHET_BOLT;
            case SKILL_RIPOSTE_STANCE -> SKILL_RIPOSTE_STANCE;
            case SKILL_AEGIS_BASTION -> SKILL_AEGIS_BASTION;
            case SKILL_TEMPEST_CALL -> SKILL_TEMPEST_CALL;
            case SKILL_PACK_HOWL -> SKILL_PACK_HOWL;
            case SKILL_SOLAR_CATACLYSM -> SKILL_SOLAR_CATACLYSM;
            case SKILL_SOUL_SHACKLE -> SKILL_SOUL_SHACKLE;
            case SKILL_SECOND_WIND -> SKILL_SECOND_WIND;
            case SKILL_BLOODLUST -> SKILL_BLOODLUST;
            case SKILL_DASH -> SKILL_DASH;
            case SKILL_SHADOW_STEP -> SKILL_SHADOW_STEP;
            case INTERACT_BLOCK -> INTERACT_BLOCK;
            case INTERACT_ENTITY -> INTERACT_ENTITY;
            case PLACE_BLOCK -> PLACE_BLOCK;
            case CAST_OPEN_WAND -> MAGIC_WAND_OPEN;
            case CAST_WAND_FLICK -> MAGIC_WAND_FLICK;
            case CAST_WAND_BACKHAND -> MAGIC_WAND_BACKHAND;
            case CAST_WAND_PUSH -> MAGIC_WAND_PUSH;
            case CAST_CHARGE_WAND -> MAGIC_WAND_CHARGE;
            case CAST_OPEN_STAFF -> MAGIC_STAFF_OPEN;
            case CAST_CHARGE_STAFF -> MAGIC_STAFF_CHARGE;
            case CAST_STAFF_THRUST -> MAGIC_STAFF_THRUST;
            case CAST_BACKLASH -> MAGIC_BACKLASH;
            case CAST_SNAP -> MAGIC_SNAP;
            case CAST_BLINK -> MAGIC_BLINK;
            case CAST_REPULSE -> MAGIC_REPULSE;
            case WARD_RAISE -> MAGIC_WARD;
            case WARD_PERFECT -> MAGIC_WARD_PERFECT;
            case WARD_BREAK -> MAGIC_WARD_BREAK;
            // Souls melee overhaul (§26a): whole-body poses from tools/anim/souls_poses.py.
            case DODGE_ROLL -> DODGE_ROLL;
            case BACKSTEP -> BACKSTEP;
            case HEAVY_SLASH_1 -> HEAVY_SLASH_1;
            case HEAVY_SLASH_2 -> HEAVY_SLASH_2;
            case HEAVY_SPIN -> HEAVY_SPIN;
            case HEAVY_CHARGE -> HEAVY_CHARGE;
            case HEAVY_SLAM -> HEAVY_SLAM;
            case JUMP_ATTACK -> JUMP_ATTACK;
            case PLUNGE_ATTACK -> PLUNGE_ATTACK;
            case FLAT_BLADE_GUARD -> FLAT_BLADE_GUARD;
            case LIGHT_THRUST -> LIGHT_THRUST;
            case DAGGER_FLURRY -> DAGGER_FLURRY;
            case WHIP_LASH -> WHIP_LASH;
            case SCYTHE_REAP -> SCYTHE_REAP;
            case SPEAR_SWEEP -> SPEAR_SWEEP;
            case SWORD_CUT_DIAG -> SWORD_CUT_DIAG;
            case SWORD_CUT_RISE -> SWORD_CUT_RISE;
            case SWORD_LUNGE -> SWORD_LUNGE;
            case SWORD_OVERHEAD -> SWORD_OVERHEAD;
            case SWORD_LEAP_CLEAVE -> SWORD_LEAP_CLEAVE;
            case BLADE_CUT_FLAT -> BLADE_CUT_FLAT;
            case BLADE_CUT_BACK -> BLADE_CUT_BACK;
            case BLADE_SPIN_CUT -> BLADE_SPIN_CUT;
            case BLADE_CROSS_CUT -> BLADE_CROSS_CUT;
            case BLADE_DASH_CUT -> BLADE_DASH_CUT;
            case KATANA_DRAW -> KATANA_DRAW;
            case KATANA_KESA -> KATANA_KESA;
            case KATANA_RISE -> KATANA_RISE;
            case KATANA_OVERHEAD -> KATANA_OVERHEAD;
            case KATANA_FLASH -> KATANA_FLASH;
            case RAPIER_LUNGE -> RAPIER_LUNGE;
            case RAPIER_DOUBLE -> RAPIER_DOUBLE;
            case RAPIER_FLICK -> RAPIER_FLICK;
            case RAPIER_RISING -> RAPIER_RISING;
            case RAPIER_FLECHE -> RAPIER_FLECHE;
            case SPEAR_THRUST -> SPEAR_THRUST;
            case SPEAR_OVERHEAD -> SPEAR_OVERHEAD;
            case SPEAR_DRIVE -> SPEAR_DRIVE;
            case SPEAR_SKEWER -> SPEAR_SKEWER;
            case DAGGER_SLASH -> DAGGER_SLASH;
            case DAGGER_STAB_LOW -> DAGGER_STAB_LOW;
            case DAGGER_SPIN -> DAGGER_SPIN;
            case DAGGER_POUNCE -> DAGGER_POUNCE;
            case MACE_CHOP -> MACE_CHOP;
            case MACE_BACKHAND -> MACE_BACKHAND;
            case MACE_CRESCENT -> MACE_CRESCENT;
            case MACE_LEAP_SLAM -> MACE_LEAP_SLAM;
            case MACE_SHIELD_BASH -> MACE_SHIELD_BASH;
            case MACE_PIVOT_SWEEP -> MACE_PIVOT_SWEEP;
            case BOX_CROSS -> CROSS;
            case BOX_HOOK -> HOOK;
            case BOX_UPPERCUT -> UPPERCUT;
            case BOX_CHARGE -> BOX_CHARGE;
            case GAUNTLET_CROSS -> GAUNTLET_CROSS;
            case GAUNTLET_HOOK -> GAUNTLET_HOOK;
            case GAUNTLET_POMMEL -> GAUNTLET_POMMEL;
            case GAUNTLET_SHOULDER -> GAUNTLET_SHOULDER;
            case ITEM_SWAT -> ITEM_SWAT;
            case ITEM_BACKSWAT -> ITEM_BACKSWAT;
            case ITEM_BONK -> ITEM_BONK;
            case TWIN_RIGHT, TWIN_LEFT, TWIN_SCISSOR, TWIN_FANG, TWIN_WHIRL, TWIN_DIVE, TWIN_RUSH, TWIN_FLURRY,
                 TWIN_CYCLONE, BOX_BACKFIST, BOX_TWIN_PALM, DAGGER_RAKE, DAGGER_SHADOWTURN, BLADE_WHEEL,
                 BLADE_CRESCENT_MOON, KATANA_SWALLOW, KATANA_PASSING, RAPIER_TRIAD, RAPIER_FINAL_BOW,
                 SPEAR_WHEEL, SPEAR_RAIN, CHOP_UPROOT, CHOP_AVALANCHE, WHIP_SERPENT, WHIP_THUNDER,
                 HEAVY_UPHEAVAL, HEAVY_METEOR, ART_BOX, ART_DAGGER, ART_TWIN, ART_BLADE, ART_KATANA, ART_RAPIER,
                 ART_SPEAR, ART_WHIP, ART_CHOP, ART_HEAVY -> MasteryPoses.keys(anim);
            case SKILL_SEVERING_DRAW -> SKILL_SEVERING_DRAW;
            case SKILL_HEAVEN_PARTING_ARC -> SKILL_HEAVEN_PARTING_ARC;
            case SKILL_SANCTUM_HYMN -> SKILL_SANCTUM_HYMN;
            case SKILL_VOW_OF_TEN_LIGHTS -> SKILL_VOW_OF_TEN_LIGHTS;
            case SKILL_HEAVEN_SCORNING_PALM -> SKILL_HEAVEN_SCORNING_PALM;
            case SKILL_BLOOD_DEMON_ASCENSION -> SKILL_BLOOD_DEMON_ASCENSION;
            case SKILL_SWORD_FLIGHT -> SKILL_SWORD_FLIGHT;
            case SKILL_MYRIAD_SWORD_ARRAY -> SKILL_MYRIAD_SWORD_ARRAY;
        };
    }

    /** Blend weight with the vanilla pose at time t. */
    public static float weight(float t, Key[] keys) {
        float in = Math.min(1F, t / Math.max(0.05F, keys[0].t() * 0.6F));
        if (keys == HEAVY_CHARGE || keys == BOX_CHARGE) return smooth(in);   // held for as long as the button is (§26a)
        float out = t > 0.7F ? Math.max(0F, (1F - t) / 0.3F) : 1F;
        return smooth(Math.min(in, out));
    }

    /** The pose at time t, eased between keys (fast strike, soft settle). */
    public static Key sample(Key[] keys, float t) {
        int i = segment(keys, t);
        return between(keys, i, eased(keys, i, t));
    }

    /** The pose {@code f} of the way from key i to the next; below 0 pulls back past key i. */
    static Key between(Key[] keys, int i, float f) {
        if (i >= keys.length - 1) return keys[keys.length - 1];
        Key a = keys[i], b = keys[i + 1];
        float[] fp = new float[6];
        for (int j = 0; j < 6; j++) fp[j] = Mth.lerp(f, a.fp()[j], b.fp()[j]);
        return new Key(Mth.lerp(f, a.t(), b.t()), Mth.lerp(f, a.rx(), b.rx()), Mth.lerp(f, a.ry(), b.ry()), Mth.lerp(f, a.rz(), b.rz()),
                Mth.lerp(f, a.lx(), b.lx()), Mth.lerp(f, a.ly(), b.ly()), Mth.lerp(f, a.lz(), b.lz()),
                Mth.lerp(f, a.body(), b.body()), Mth.lerp(f, a.lean(), b.lean()),
                Mth.lerp(f, a.torsoPitch(), b.torsoPitch()), Mth.lerp(f, a.rightLeg(), b.rightLeg()),
                Mth.lerp(f, a.leftLeg(), b.leftLeg()), fp);
    }

    private static float smooth(float x) {
        return x * x * (3F - 2F * x);
    }
}
