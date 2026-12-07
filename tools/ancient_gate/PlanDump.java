import com.projectzero.gates.AncientGatePlan;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

/**
 * Runs AncientGatePlan outside the game for preview.py. Reads from stdin:
 *   line 1: portalWidth portalHeight sizeIndex layout|random seed
 *   line 2: ring cells "u,h,k u,h,k ..."
 *   then:   ground lines "u n top"
 * Prints "lift L", "layout X", "broken i" and "b u h n ROLE dir dark" lines.
 */
public class PlanDump {
    public static void main(String[] args) throws Exception {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        String[] head = in.readLine().trim().split("\\s+");
        String[] cells = in.readLine().trim().split("\\s+");
        int[][] ring = new int[cells.length][];
        for (int i = 0; i < cells.length; i++) {
            String[] p = cells[i].split(",");
            ring[i] = new int[] {Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])};
        }
        Map<Long, Integer> tops = new HashMap<>();
        String line;
        while ((line = in.readLine()) != null) {
            String[] p = line.trim().split("\\s+");
            if (p.length < 3) continue;
            tops.put(((long) Integer.parseInt(p[0]) << 32) ^ (Integer.parseInt(p[1]) & 0xFFFFFFFFL), Integer.parseInt(p[2]));
        }
        AncientGatePlan.Layout layout = "random".equals(head[3]) ? null : AncientGatePlan.Layout.byName(head[3]);
        AncientGatePlan plan = new AncientGatePlan(Integer.parseInt(head[0]), Integer.parseInt(head[1]),
                Integer.parseInt(head[2]), ring, Long.parseLong(head[4]), layout);
        int lift = plan.lift();
        // Ground heights arrive relative to the land; shift them under this plan's raised anchor.
        plan.generate((u, n) -> tops.getOrDefault(((long) u << 32) ^ (n & 0xFFFFFFFFL), 0) - 1 - lift);
        System.out.println("lift " + lift);
        System.out.println("layout " + plan.layout());
        for (int i : plan.brokenRing()) System.out.println("broken " + i);
        for (AncientGatePlan.Block b : plan.blocks()) {
            System.out.println("b " + b.u() + " " + b.h() + " " + b.n() + " " + b.role() + " " + b.dir() + " " + (b.dark() ? 1 : 0));
        }
    }
}
