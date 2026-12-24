package com.projectzero.client.wave;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Everything on a wave body that hangs, trails or grows and so never keeps quite still: coats, kilts and capes, chains,
 * keys, beads and cables, plumes, snakes, roots and feelers. Parts are picked by name.
 */
final class WaveSway {
    private enum Kind { CLOTH, CHAIN, HAIR }

    private static final Pattern
            CLOTH = Pattern.compile("cape|coat_[lr]|kilt.*|skirt\\d+(_b)?|tabard|robe\\d+|hem\\d+|f\\d_cloak|tassel|strap\\d*|scrap\\d+|talisman|f\\d_seal|beard.*|hair|page_[lr]"),
            CHAIN = Pattern.compile("chain\\d+|chainlink\\d+|links\\d+|key\\d+|keyring|censer|line_[lr]|bead[bf]\\d+|vessel\\d+|bell|bag_[lr]|shackle\\d+|haul\\d+|cable\\d+|fray\\d+|ledger|quiver"),
            HAIR = Pattern.compile("plume\\d+|snake\\d+(_h)?|snake_head|wisp\\d+|flare\\d+|villus\\d+|root\\d+(_b)?|fan\\d+|frond_[lr]\\d|whisker_[lr]|ear_[lr]_tip|bristle\\d+|f\\d_tongue\\d+|f\\d_flare|crest\\d+|spine_[lr]\\d*");

    private record Bit(ModelPart part, Kind kind, float phase, float size, boolean round, boolean back) {}

    private final List<Bit> bits = new ArrayList<>();

    WaveSway(String[] paths, Map<String, ModelPart> parts) {
        for (String path : paths) {
            String[] steps = path.split("/");
            String name = steps[steps.length - 1];
            Kind kind = kind(name);
            if (kind == null) continue;
            int above = 0;                                     // links of one chain share the swing between them
            for (int i = 0; i < steps.length - 1; i++) if (kind(steps[i]) == kind) above++;
            ModelPart p = parts.get(name);
            PartPose rest = p.getInitialPose();
            bits.add(new Bit(p, kind, bits.size() * 1.7F - above * 0.9F, 1F / (1F + above * 0.6F),
                    Math.abs(rest.yRot) > 0.3F, rest.z > 0.5F));
        }
    }

    private static Kind kind(String name) {
        return CLOTH.matcher(name).matches() ? Kind.CLOTH : CHAIN.matcher(name).matches() ? Kind.CHAIN
                : HAIR.matcher(name).matches() ? Kind.HAIR : null;
    }

    /** {@code w} the stride, {@code amt} how fast it walks, {@code turn} how far an attack has the body twisted, {@code jolt} a hit or a blow landing. */
    void move(float age, float w, float amt, float turn, float jolt) {
        for (Bit b : bits) {
            ModelPart p = b.part;
            float s = b.size, a = b.phase;
            switch (b.kind) {
                case CLOTH -> {
                    float air = Mth.sin(age * 0.075F + a) * 0.035F, step = Mth.sin(w * 2F + a) * 0.07F * amt;
                    float trail = b.round ? 0.12F * amt : b.back ? 0.32F * amt : -0.16F * amt * Math.abs(Mth.cos(w));
                    p.xRot += (air + step + trail + (b.back || b.round ? 0.25F : -0.18F) * jolt) * s;
                    p.zRot += (Mth.sin(age * 0.052F + a * 1.3F) * 0.025F - turn * 0.18F) * s;
                }
                case CHAIN -> {
                    p.xRot += (Mth.sin(age * 0.09F + a) * 0.05F + Mth.sin(w + a) * 0.20F * amt + 0.35F * jolt * Mth.cos(a)) * s;
                    p.zRot += (Mth.sin(age * 0.067F + a * 1.4F) * 0.045F + Mth.cos(w + a) * 0.12F * amt - turn * 0.35F) * s;
                }
                case HAIR -> {
                    p.xRot += (Mth.sin(age * 0.11F + a) * 0.06F + 0.10F * amt + 0.2F * jolt) * s;
                    p.zRot += (Mth.sin(age * 0.083F + a * 1.6F) * 0.05F - turn * 0.12F) * s;
                }
            }
        }
    }
}
