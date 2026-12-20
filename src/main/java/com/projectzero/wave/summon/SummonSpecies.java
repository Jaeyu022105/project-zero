package com.projectzero.wave.summon;

import com.projectzero.ProjectZero;
import com.projectzero.wave.WaveEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * The summon roster. Each species has a true grade, the grade the System shows before it understands it, three
 * forms with the companion level each one needs, base health and damage, and what it does.
 */
public enum SummonSpecies {
    INKLING("inkling", SummonGrade.OFF_SCALE, SummonGrade.F, new String[]{"Inkling", "Inkshade", "Brushwyrm"},
            12, 2.0, "A blot of living ink. Form 2 strikes whatever you strike; form 3 writes binding seals on the ground.",
            () -> WaveEntities.INKLING.get()),
    SPIRIT_HOUND("spirit_hound", SummonGrade.C, SummonGrade.C, new String[]{"Spirit Hound", "Hearth Hound", "Pyre Hound"},
            20, 4.0, "Pack hunter. Form 2 bites set foes alight; form 3 howls to strengthen you and your summons.",
            () -> WaveEntities.SPIRIT_HOUND.get()),
    BRAMBLE_GOLEM("bramble_golem", SummonGrade.B, SummonGrade.B, new String[]{"Bramble Golem", "Thicket Bulwark", "Grove Colossus"},
            40, 5.0, "Tank. Taunts nearby foes and roots them with ground slams. Form 2 takes less damage; form 3 heals allies near it.",
            () -> WaveEntities.BRAMBLE_GOLEM.get()),
    LANTERN_CHOIR("lantern_choir", SummonGrade.B, SummonGrade.B, new String[]{"Choir of Three", "Choir of Five", "Requiem Host"},
            16, 3.0, "Skull lanterns that circle you and fire soul bolts. More lanterns each form; form 3's halo mends you.",
            () -> WaveEntities.LANTERN_CHOIR.get()),
    GLASS_KESTREL("glass_kestrel", SummonGrade.C, SummonGrade.C, new String[]{"Glass Kestrel", "Prism Falcon", "Sun-glass Roc"},
            12, 2.5, "Scout. Flies ahead and marks foes: marked foes glow and take more damage from you.",
            () -> WaveEntities.GLASS_KESTREL.get()),
    MENDMOTH_SWARM("mendmoth_swarm", SummonGrade.C, SummonGrade.C, new String[]{"Mendmoth Swarm", "Veil Swarm", "Moon Swarm"},
            10, 0.0, "Healer. Patches your wounds; later forms clear ailments and give regeneration.",
            () -> WaveEntities.MENDMOTH_SWARM.get()),
    ECHO_KNIGHT("echo_knight", SummonGrade.OFF_SCALE, SummonGrade.S, new String[]{"Echo Knight", "Echo Champion", "Thousandfold Knight"},
            30, 5.0, "Hollow armor that fights in the style of the strongest foe you last killed. Form 2 drinks life; form 3 throws blade shards.",
            () -> WaveEntities.ECHO_KNIGHT.get());

    public final String id;
    public final SummonGrade grade, shownGrade;
    public final String[] forms;
    public final double baseHealth, baseDamage;
    public final String blurb;
    private final Supplier<? extends EntityType<?>> type;

    /** Companion level needed for form 2 and form 3. */
    public static final int FORM2_LEVEL = 10, FORM3_LEVEL = 25;

    SummonSpecies(String id, SummonGrade grade, SummonGrade shownGrade, String[] forms, double hp, double dmg,
                  String blurb, Supplier<? extends EntityType<?>> type) {
        this.id = id;
        this.grade = grade;
        this.shownGrade = shownGrade;
        this.forms = forms;
        this.baseHealth = hp;
        this.baseDamage = dmg;
        this.blurb = blurb;
        this.type = type;
    }

    public EntityType<?> entityType() {
        return type.get();
    }

    public ResourceLocation entityId() {
        return ProjectZero.id(id);
    }

    public static int formFor(int level) {
        return level >= FORM3_LEVEL ? 3 : level >= FORM2_LEVEL ? 2 : 1;
    }

    /** The grade the System shows at this form (Off-Scale reads true from form 2). */
    public String gradeLabel(int form) {
        if (grade == SummonGrade.OFF_SCALE && form < 2) return shownGrade.label + "?";
        return grade.label;
    }

    public net.minecraft.ChatFormatting gradeColor(int form) {
        return grade == SummonGrade.OFF_SCALE && form < 2 ? shownGrade.color : grade.color;
    }

    public int manaCost() {
        return (grade == SummonGrade.OFF_SCALE ? shownGrade : grade).manaCost;
    }

    public static @Nullable SummonSpecies byId(String id) {
        for (SummonSpecies s : values()) if (s.id.equals(id)) return s;
        return null;
    }

    public static @Nullable SummonSpecies byEntity(ResourceLocation entityId) {
        for (SummonSpecies s : values()) if (s.entityId().equals(entityId)) return s;
        return null;
    }
}
