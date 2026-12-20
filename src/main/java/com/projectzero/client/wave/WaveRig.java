package com.projectzero.client.wave;

/**
 * Per-mob tuning for {@link WaveModel}: how it walks, flies, swims and orbits.
 *
 * @param stride    leg swing (radians at full stride)
 * @param gait      stride rate (multiplies limb swing)
 * @param bob       body bob per step (pixels)
 * @param tail      tail / segment sway amount
 * @param flapRate  wing beats per tick (radians) in the air
 * @param flapAmp   wing beat size
 * @param hop       hopper: the whole body jumps each stride instead of the legs alternating (pixels)
 * @param swim      undulating body (segments sway strongly, more when moving)
 * @param orbit     orbiting parts' speed (radians per tick)
 * @param sleepDrop how far the body sinks when lying down (pixels)
 * @param hover     floats: bobs in place and does not use the leg gait in the air
 */
public record WaveRig(float stride, float gait, float bob, float tail, float flapRate, float flapAmp,
                      float hop, boolean swim, float orbit, float sleepDrop, boolean hover) {
    public static WaveRig walker(float stride, float bob, float sleepDrop) {
        return new WaveRig(stride, 0.6662F, bob, 0.25F, 0.9F, 0.9F, 0F, false, 0.08F, sleepDrop, false);
    }

    public static WaveRig hopper(float hop, float sleepDrop) {
        return new WaveRig(0.5F, 0.6662F, 0F, 0.2F, 0.9F, 0.9F, hop, false, 0.08F, sleepDrop, false);
    }

    public static WaveRig bird(float stride, float flapRate, float flapAmp) {
        return new WaveRig(stride, 0.9F, 0.4F, 0.15F, flapRate, flapAmp, 0F, false, 0.08F, 2F, false);
    }

    public static WaveRig floater(float flapRate, float flapAmp, float orbit) {
        return new WaveRig(0F, 0.6662F, 0F, 0.2F, flapRate, flapAmp, 0F, false, orbit, 0F, true);
    }

    public static WaveRig swimmer(float tail) {
        return new WaveRig(0F, 0.6662F, 0F, tail, 0.6F, 0.5F, 0F, true, 0.08F, 0F, true);
    }
}
