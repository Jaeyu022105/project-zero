package com.projectzero.mobs.longbeast;

/**
 * The body of a {@link LongBeastEntity}: how many links, how thick, how it bends (DESIGN-DOCUMENT §17d, §33).
 *
 * @param px           blocks per model pixel (tools/mobs/long_beasts.py)
 * @param links        body links behind the head
 * @param spacing      blocks between two full links
 * @param neckGap      the first link sits this far behind the head's middle
 * @param headHeight   height of the head's hitbox
 * @param linkHitbox   size of a full link's hitbox
 * @param mouthForward from the head's middle to the teeth
 * @param turnRadius   the tightest circle the head swims
 * @param linkBend     the most one link turns against the one ahead, radians
 * @param fins         the link that carries the fins, or -1
 * @param thinNeck     girth right behind the head, 1 = full
 * @param thinTail     girth of the last link
 */
public record LongShape(float px, int links, double spacing, double neckGap, float headHeight, float linkHitbox,
                        double mouthForward, double turnRadius, double linkBend, int fins, float thinNeck, float thinTail) {
    /** Girth of link {@code i}: slim behind the head, full in the middle, then a long taper. */
    public float girth(int i) {
        float t = i / (float) (links - 1);
        if (t < 0.2F) {
            float u = t / 0.2F;
            return thinNeck + (1F - thinNeck) * u * u * (3F - 2F * u);
        }
        if (t < 0.5F) return 1F;
        float u = (t - 0.5F) / 0.5F;
        return 1F - (1F - thinTail) * (float) Math.pow(u, 1.3);
    }

    /** Length scale of link {@code i}: thin links shorten less than they narrow. */
    public float stretch(int i) {
        return 0.5F + 0.5F * girth(i);
    }

    /** Distance behind the head of every link, plus one last entry for the tail. */
    public double[] distances() {
        double[] d = new double[links + 1];
        double at = neckGap;
        for (int i = 0; i < links; i++) {
            d[i] = at;
            at += spacing * (stretch(i) + stretch(Math.min(links - 1, i + 1))) * 0.5;
        }
        d[links] = at;
        return d;
    }
}
