import com.projectzero.gates.red.world.RedForestEdge;

/** Dumps RedForestEdge blocks for a box as "x y z code" lines (preview.py reads them). */
public final class ForestDump {
    public static void main(String[] a) {
        int radius = Integer.parseInt(a[0]);
        int minX = Integer.parseInt(a[1]), minZ = Integer.parseInt(a[2]);
        int maxX = Integer.parseInt(a[3]), maxZ = Integer.parseInt(a[4]);
        long seed = Long.parseLong(a[5]);
        StringBuilder sb = new StringBuilder(1 << 20);
        java.util.HashMap<Long, Character> world = new java.util.HashMap<>();
        RedForestEdge.Sink sink = (x, y, z, c, replace) -> {
            if (x < minX || x > maxX || z < minZ || z > maxZ) return;
            long k = ((long) x & 0xFFFFF) | (((long) z & 0xFFFFF) << 20) | ((long) y << 40);
            Character cur = world.get(k);
            if (!replace && cur != null && "ftoyYhHG".indexOf(cur) < 0) return;
            if (!replace && cur != null && cur == 'w') return;
            world.put(k, c);
        };
        RedForestEdge.build(sink, 0, 64, 0, radius, 56, seed, minX, minZ, maxX, maxZ);
        world.forEach((k, c) -> {
            if (c == 's') return;
            int x = (int) (k & 0xFFFFF); if (x >= 0x80000) x -= 0x100000;
            int z = (int) ((k >> 20) & 0xFFFFF); if (z >= 0x80000) z -= 0x100000;
            int y = (int) (k >> 40);
            sb.append(x).append(' ').append(y).append(' ').append(z).append(' ').append(c).append('\n');
        });
        System.out.print(sb);
    }
}
