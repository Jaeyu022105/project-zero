package com.projectzero.client.magic.glyph;

import com.projectzero.network.EnemyGlyphPacket;
import com.projectzero.network.WorldGlyphPacket;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The monsters' magic circles that are up right now, as the server last described them (DESIGN-DOCUMENT §38). No
 * client-only imports: the packets touch this class. {@link GlyphRenderer} draws them, {@link GlyphWeaponLayer} those
 * on weapons.
 */
public final class ClientGlyphs {
    private ClientGlyphs() {}

    public static final int BURST_TICKS = 9, SHATTER_TICKS = 13, FADE_TICKS = 6;
    private static final int MAX_STANDING = 400;

    /** The circles of one attack. */
    public static final class Cast {
        public final EnemyGlyphPacket m;
        public int age, end, endAge;
        /** Where the target stood when last seen moving; circles at the target keep to this once the blow is locked in. */
        public Vec3 target, targetOld;
        /** Floor heights around the caster and the target, looked up once per spot. */
        public final Object[] floors = new Object[2];

        Cast(EnemyGlyphPacket m) { this.m = m; }

        public int total() { return Math.max(1, m.windup() + m.signal()); }
        public boolean locked() { return age >= m.windup(); }
    }

    /** A circle that stands in the world by itself. */
    public static final class Standing {
        public final WorldGlyphPacket m;
        public int age;
        public Object floor;

        Standing(WorldGlyphPacket m) { this.m = m; }
    }

    private static final List<Cast> CASTS = new ArrayList<>();
    private static final List<Standing> STANDING = new ArrayList<>();

    public static List<Cast> casts() { return CASTS; }
    public static List<Standing> standing() { return STANDING; }

    public static void apply(EnemyGlyphPacket m) {
        for (Cast c : CASTS) if (c.m.entity() == m.entity() && c.end == 0) {
            c.end = m.end() == EnemyGlyphPacket.OPEN ? EnemyGlyphPacket.FADE : m.end();
            c.endAge = 0;
        }
        if (m.end() == EnemyGlyphPacket.OPEN) CASTS.add(new Cast(m));
    }

    public static void add(WorldGlyphPacket m) {
        if (STANDING.size() >= MAX_STANDING) STANDING.remove(0);
        STANDING.add(new Standing(m));
    }

    public static void tick() {
        CASTS.removeIf(c -> {
            c.age++;
            if (c.end == 0) return c.age > c.total() + 60;                       // a lost packet never leaves one up
            c.endAge++;
            int hold = 0;
            if (c.end == EnemyGlyphPacket.RELEASE) for (var g : c.m.glyphs()) hold = Math.max(hold, g.hold());
            return c.endAge > hold + SHATTER_TICKS;
        });
        STANDING.removeIf(s -> ++s.age > s.m.ticks() + BURST_TICKS);
    }

    public static void clear() {
        CASTS.clear();
        STANDING.clear();
    }
}
