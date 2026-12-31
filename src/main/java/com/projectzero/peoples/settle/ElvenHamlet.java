package com.projectzero.peoples.settle;

import com.projectzero.peoples.settle.Blueprint.Mode;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A small elven settlement in the Elderwood: a stair tree in the middle and six houses round it, all off the ground. */
public final class ElvenHamlet extends ElvenBuild {
    /** How far from the middle anything of it reaches. */
    public static final int REACH = 40;
    private static final double OUT = 26, LANDING = 10;

    public ElvenHamlet(BlockPos base, long seed, int deck, String town) {
        super(seed, town);
        double cx = base.getX() + 0.5, cz = base.getZ() + 0.5, first = rnd.nextDouble() * Math.PI;
        ring(cx, cz, 2.6, 9, (x, z, r, a) -> bp.put(x, 0, z, hash(x, 9, z) % 3 == 0 ? MOSS : hash(x, 9, z) % 3 == 1 ? DIORITE : st(Blocks.GRAVEL), Mode.GROUND));
        for (int k = 0; k < 6; k++) {
            int x = Mth.floor(cx + Math.cos(k * Math.PI / 3 + 0.4) * 9.6), z = Mth.floor(cz + Math.sin(k * Math.PI / 3 + 0.4) * 9.6);
            bp.put(x, 1, z, fence, Mode.ON_GROUND);
            bp.put(x, 2, z, LANTERN, Mode.ON_GROUND);
        }
        double[] ways = new double[6];
        for (int k = 0; k < 6; k++) ways[k] = first + k * Math.PI / 3;
        // the stair begins between two bridges
        landing(cx, deck, cz, LANDING, ways[0], ways);
        House[] kinds = {House.TEAHOUSE, House.HOME, House.GROVEKEEPER, House.HERBALIST, House.HOME, rnd.nextBoolean() ? House.WEAVER : House.SINGER};
        List<Built> homes = new ArrayList<>();
        for (int k = 0; k < 6; k++) {
            double c = Math.cos(ways[k]), s = Math.sin(ways[k]), r = OUT + rnd.nextInt(3);
            youngTree(cx + c * r, deck, cz + s * r, 8, ways[k]);
            bridge(cx + c * (LANDING - 0.8), cz + s * (LANDING - 0.8), cx + c * (r - 6.8), cz + s * (r - 6.8), deck, 1.6, false);
            homes.add(house(cx + c * r, deck, cz + s * r, ways[k] + Math.PI, kinds[k], 0));
        }
        BlockPos table = homes.get(0).stand, watch = BlockPos.containing(cx + Math.cos(first + 0.5) * 6, deck + 1, cz + Math.sin(first + 0.5) * 8);
        for (int k = 0; k < 6; k++) {
            Built b = homes.get(k);
            if (kinds[k] != House.HOME) {
                String role = kinds[k] == House.TEAHOUSE ? "teakeeper" : kinds[k].name().toLowerCase(Locale.ROOT);
                folk(b.stones.get(0), role, b.beds.isEmpty() ? null : b.beds.get(0), b.work, table, table, null, b.yaw);
                continue;
            }
            for (int i = 0; i < b.beds.size(); i++)
                folk(b.stones.get(i == 0 ? 0 : b.stones.size() - 1), i == 0 ? "warden" : "villager", b.beds.get(i), i == 0 ? watch : b.stand, table, table, null, b.yaw);
        }
    }

    public Blueprint blueprint() { return bp; }
}
