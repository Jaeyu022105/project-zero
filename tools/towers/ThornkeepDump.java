import com.projectzero.towers.ThornkeepShell;

import java.util.HashMap;
import java.util.Map;

/**
 * Dumps Thornkeep's blocks as "x y z state" lines for tools/towers/preview.py. Floors 1-4 get a plain tile
 * floor in place of their theme; the crown gets the real crown floor. Numbers match towers/thornkeep.json
 * and TowerRules (outer 21, inner 18, floor 16, 5 floors, door 2/7, stair depth 9, clear 14).
 */
public final class ThornkeepDump {
    public static void main(String[] a) {
        long seed = a.length > 0 ? Long.parseLong(a[0]) : 20261221L;
        Map<Long, String> world = new HashMap<>();
        ThornkeepShell.Sink sink = (x, y, z, st, soft) -> {
            long k = key(x, y, z);
            if (soft) {
                String cur = world.get(k);
                if (cur != null && (cur.equals(ThornkeepShell.BOUND) || cur.equals(ThornkeepShell.SEAL))) return;
            }
            world.put(k, st);
        };
        boolean[] open = {false, false, false, false, false, true};
        ThornkeepShell shell = new ThornkeepShell(21, 18, 16, 5, 2, 7, 9, 14, seed);
        shell.build(sink, open, 0, (f, fy) -> {
            if (f == 5) {
                ThornkeepShell.crownFloor((x, y, z, st, soft) -> sink.put(x, y + fy, z, st, soft), 18, seed ^ (f * 9973L));
            }
        });
        StringBuilder sb = new StringBuilder(1 << 22);
        world.forEach((k, st) -> {
            if (st.equals(ThornkeepShell.AIR)) return;
            int x = (int) ((k & 0xFFFF) - 0x8000);
            int y = (int) (((k >> 16) & 0xFFFF) - 0x8000);
            int z = (int) (((k >> 32) & 0xFFFF) - 0x8000);
            sb.append(x).append(' ').append(y).append(' ').append(z).append(' ').append(st).append('\n');
        });
        System.out.print(sb);
    }

    private static long key(int x, int y, int z) {
        return ((long) (x + 0x8000)) | ((long) (y + 0x8000) << 16) | ((long) (z + 0x8000) << 32);
    }
}
