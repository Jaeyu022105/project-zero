package com.projectzero.client.wave;

import com.projectzero.ProjectZero;
import com.projectzero.den.DenEntities;
import com.projectzero.myth.MythEntities;
import com.projectzero.wave.WaveAnimated;
import com.projectzero.wave.WaveEntities;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Client registration for the mob wave: one baked layer and one {@link WaveRenderer} per mob. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WaveClient {
    private WaveClient() {}

    private record Entry(RegistryObject<? extends EntityType<?>> type, String id, Supplier<LayerDefinition> layer,
                         WaveRig rig, float shadow, float scale, boolean alt) {
        ModelLayerLocation location() {
            return new ModelLayerLocation(ProjectZero.id("wave/" + id), "main");
        }
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();

    private static void add(RegistryObject<? extends EntityType<?>> type, String id, Supplier<LayerDefinition> layer,
                            WaveRig rig, float shadow) {
        ENTRIES.add(new Entry(type, id, layer, rig, shadow, 1.0F, false));
    }

    private static void addAlt(RegistryObject<? extends EntityType<?>> type, String id, Supplier<LayerDefinition> layer,
                               WaveRig rig, float shadow) {
        ENTRIES.add(new Entry(type, id, layer, rig, shadow, 1.0F, true));
    }

    private static void addSea(RegistryObject<? extends EntityType<?>> type, String id, Supplier<LayerDefinition> layer,
                               WaveRig rig, float shadow, float scale) {
        ENTRIES.add(new Entry(type, id, layer, rig, shadow, scale, false));
    }

    /** A god: its other look is the weathered idol it is while it sleeps (§36q). */
    private static void addGod(RegistryObject<? extends EntityType<?>> type, String id, Supplier<LayerDefinition> layer,
                               WaveRig rig, float shadow, float scale) {
        ENTRIES.add(new Entry(type, id, layer, rig, shadow, scale, true));
    }

    static {
        add(WaveEntities.INKLING, "inkling", WaveLayers::inkling, WaveRig.hopper(0.5F, 0.3F), 0.3F);
        add(WaveEntities.SPIRIT_HOUND, "spirit_hound", WaveLayers::spirit_hound, WaveRig.walker(0.9F, 0.4F, 0.5F), 0.4F);
        add(WaveEntities.BRAMBLE_GOLEM, "bramble_golem", WaveLayers::bramble_golem, WaveRig.walker(0.5F, 0.6F, 0.3F), 0.8F);
        add(WaveEntities.LANTERN_CHOIR, "lantern_choir", WaveLayers::lantern_choir, WaveRig.floater(0.3F, 0.2F, 1.0F), 0.0F);
        add(WaveEntities.GLASS_KESTREL, "glass_kestrel", WaveLayers::glass_kestrel, WaveRig.bird(0.8F, 1.4F, 0.9F), 0.25F);
        add(WaveEntities.MENDMOTH_SWARM, "mendmoth_swarm", WaveLayers::mendmoth_swarm, WaveRig.floater(1.8F, 0.8F, 0.8F), 0.0F);
        add(WaveEntities.ECHO_KNIGHT, "echo_knight", WaveLayers::echo_knight, WaveRig.walker(0.7F, 0.3F, 0.2F), 0.5F);
        add(WaveEntities.FURROWBACK, "furrowback", WaveLayers::furrowback, WaveRig.walker(0.5F, 0.5F, 0.6F), 0.8F);
        add(WaveEntities.DOWNHEN, "downhen", WaveLayers::downhen, WaveRig.bird(1.0F, 1.6F, 0.6F), 0.3F);
        add(WaveEntities.BURRWOOL, "burrwool", WaveLayers::burrwool, WaveRig.walker(0.7F, 0.4F, 0.5F), 0.5F);
        add(WaveEntities.HEARTHKIT, "hearthkit", WaveLayers::hearthkit, WaveRig.walker(1.0F, 0.3F, 0.4F), 0.3F);
        add(WaveEntities.POSTWING, "postwing", WaveLayers::postwing, WaveRig.bird(0.9F, 1.6F, 1.0F), 0.25F);
        add(WaveEntities.GRANARY_NIBBLER, "granary_nibbler", WaveLayers::granary_nibbler, WaveRig.walker(1.3F, 0.3F, 0.3F), 0.25F);
        add(WaveEntities.PACKSTRIDER, "packstrider", WaveLayers::packstrider, WaveRig.walker(0.6F, 0.5F, 0.7F), 0.7F);
        addAlt(WaveEntities.BRACKEN_DOE, "bracken_doe", WaveLayers::bracken_doe, WaveRig.walker(0.8F, 0.4F, 0.6F), 0.5F);
        addAlt(WaveEntities.SHARDHARE, "shardhare", WaveLayers::shardhare, WaveRig.hopper(0.6F, 0.2F), 0.3F);
        addAlt(WaveEntities.GLOWSHELL_SNAIL, "glowshell_snail", WaveLayers::glowshell_snail, WaveRig.walker(0.3F, 0.1F, 0.1F), 0.35F);
        addAlt(WaveEntities.STILTWADER, "stiltwader", WaveLayers::stiltwader, WaveRig.bird(0.6F, 1.0F, 1.0F), 0.4F);
        addAlt(WaveEntities.STEAM_TOAD, "steam_toad", WaveLayers::steam_toad, WaveRig.hopper(0.5F, 0.2F), 0.35F);
        addAlt(WaveEntities.SHOOT_BADGER, "shoot_badger", WaveLayers::shoot_badger, WaveRig.walker(0.9F, 0.3F, 0.4F), 0.45F);
        add(WaveEntities.GLIMMERFIN, "glimmerfin", WaveLayers::glimmerfin, WaveRig.swimmer(0.6F), 0.2F);
        add(WaveEntities.PETAL_WISP, "petal_wisp", WaveLayers::petal_wisp, WaveRig.floater(0.6F, 0.4F, 0.6F), 0.0F);
        add(WaveEntities.DRIFTMOTE, "driftmote", WaveLayers::driftmote, WaveRig.floater(0.4F, 0.3F, 0.4F), 0.0F);
        add(WaveEntities.COFFER_MAW, "coffer_maw", WaveLayers::coffer_maw, WaveRig.hopper(0.4F, 0.0F), 0.5F);
        add(WaveEntities.DELVE_EEL, "delve_eel", WaveLayers::delve_eel, WaveRig.swimmer(0.8F), 0.4F);
        add(WaveEntities.HUSHFANG, "hushfang", WaveLayers::hushfang, WaveRig.walker(0.9F, 0.4F, 0.5F), 0.5F);
        add(WaveEntities.CINDERLING, "cinderling", WaveLayers::cinderling, WaveRig.walker(1.0F, 0.4F, 0.3F), 0.3F);
        add(WaveEntities.ROTSPINNER, "rotspinner", WaveLayers::rotspinner, WaveRig.walker(1.0F, 0.2F, 0.3F), 0.6F);
        add(WaveEntities.GLYPH_WARDEN, "glyph_warden", WaveLayers::glyph_warden, WaveRig.walker(0.5F, 0.4F, 0.2F), 0.8F);
        add(WaveEntities.RIFTLEECH, "riftleech", WaveLayers::riftleech, WaveRig.swimmer(0.7F), 0.3F);
        add(WaveEntities.CLIFFCALLER_HARPY, "cliffcaller_harpy", WaveLayers::cliffcaller_harpy, WaveRig.bird(0.8F, 1.2F, 1.0F), 0.5F);
        add(WaveEntities.DUSKPROWLER, "duskprowler", WaveLayers::duskprowler, WaveRig.walker(0.9F, 0.3F, 0.5F), 0.5F);
        add(WaveEntities.BRINE_SCUTTLER, "brine_scuttler", WaveLayers::brine_scuttler, WaveRig.walker(1.2F, 0.2F, 0.2F), 0.5F);
        add(WaveEntities.VENT_SKINK, "vent_skink", WaveLayers::vent_skink, WaveRig.walker(1.1F, 0.2F, 0.3F), 0.4F);
        // Sea depths, first wave (§33b): models in tools/mobs/wave.py. Hollowcry, Moorback: client/sea.
        addSea(com.projectzero.sea.SeaEntities.PUFFBELL, "puffbell", WaveLayers::puffbell, WaveRig.floater(0.5F, 0.3F, 0.1F), 0.0F, 1.4F);
        addSea(com.projectzero.sea.SeaEntities.LANTERNRAY, "lanternray", WaveLayers::lanternray, new WaveRig(0F, 0.6662F, 0F, 0.3F, 0.18F, 0.45F, 0F, true, 0.08F, 0F, true), 0.0F, 1.0F);
        addSea(com.projectzero.sea.SeaEntities.SILT_SNAPPER, "silt_snapper", WaveLayers::silt_snapper, WaveRig.swimmer(0.5F), 0.3F, 1.0F);
        addSea(com.projectzero.sea.SeaEntities.KELPWARDEN, "kelpwarden", WaveLayers::kelpwarden, WaveRig.swimmer(0.6F), 0.0F, 1.0F);
        addSea(com.projectzero.sea.SeaEntities.PLATEHEAD, "platehead", WaveLayers::platehead, WaveRig.swimmer(0.45F), 0.0F, 1.6F);
        addSea(com.projectzero.sea.SeaEntities.LAMPSNUFFER, "lampsnuffer", WaveLayers::lampsnuffer, WaveRig.floater(0.3F, 0.2F, 0.1F), 0.0F, 1.7F);
        // §33e land and sky myth beasts (models: tools/mobs/myth_beasts.py). The last number scales each model so its height matches its hitbox (re-fitted 2026-12-22).
        addSea(MythEntities.TARNMARE, "tarnmare", WaveLayers::tarnmare, WaveRig.walker(0.7F, 0.4F, 0.6F), 0.7F, 0.8F);
        addSea(MythEntities.STIFFWALKER, "stiffwalker", WaveLayers::stiffwalker, WaveRig.hopper(0.35F, 0F), 0.4F, 0.98F);
        addSea(MythEntities.GRAVEWRAPPED, "gravewrapped", WaveLayers::gravewrapped, WaveRig.hopper(0.35F, 0F), 0.4F, 1.0F);
        addSea(MythEntities.TALISMAN_TORN, "talisman_torn", WaveLayers::talisman_torn, WaveRig.hopper(0.4F, 0F), 0.45F, 1.03F);
        addSea(MythEntities.SHRIKEFLOCK, "shrikeflock", WaveLayers::shrikeflock, WaveRig.bird(0.9F, 1.2F, 0.9F), 0.3F, 0.65F);
        addSea(MythEntities.SNATCHWING, "snatchwing", WaveLayers::snatchwing, WaveRig.bird(0.6F, 1.0F, 1.0F), 0.35F, 0.83F);
        // §36p, the sirens of the sea stacks (model: tools/mobs/sea_singers.py).
        WaveRig striding = new WaveRig(0.42F, 0.55F, 0.4F, 0.1F, 0.9F, 0.9F, 0F, false, 0.05F, 0F, false);
        addGod(com.projectzero.gods.GodContent.POSEIDON, "poseidon", WaveLayers::poseidon, striding, 1.3F, 2.5F);
        addGod(com.projectzero.gods.GodContent.THOR, "thor", WaveLayers::thor, striding, 1.4F, 2.5F);
        addGod(com.projectzero.gods.GodContent.ARES, "ares", WaveLayers::ares, striding, 1.3F, 2.5F);
        addGod(com.projectzero.gods.GodContent.HEL, "hel", WaveLayers::hel, striding, 1.2F, 2.5F);
        addSea(com.projectzero.registry.ModEntities.SIREN, "siren", WaveLayers::siren, WaveRig.bird(0.5F, 0.55F, 0.55F), 0.6F, 1.45F);
        addSea(MythEntities.ONESTILT, "onestilt", WaveLayers::onestilt, WaveRig.hopper(0.6F, 0F), 0.4F, 0.84F);
        addSea(MythEntities.HOOKWING, "hookwing", WaveLayers::hookwing, WaveRig.walker(0.6F, 0.4F, 0.6F), 0.9F, 1.3F);
        addSea(MythEntities.HOARDMAW, "hoardmaw", WaveLayers::hoardmaw, WaveRig.walker(1.0F, 0.3F, 0.4F), 0.5F, 0.75F);
        addSea(MythEntities.LUMENHOOF, "lumenhoof", WaveLayers::lumenhoof, WaveRig.walker(0.7F, 0.3F, 0.6F), 0.55F, 0.76F);
        addSea(MythEntities.LOREHORN, "lorehorn", WaveLayers::lorehorn, WaveRig.walker(0.5F, 0.3F, 0.6F), 0.65F, 0.97F);
        addSea(MythEntities.MARBLEWIDOW, "marblewidow", WaveLayers::marblewidow, WaveRig.walker(0.2F, 0.2F, 0F), 0.8F, 1.36F);
        addSea(MythEntities.MISMANE, "mismane", WaveLayers::mismane, WaveRig.walker(0.6F, 0.5F, 0.6F), 1.4F, 1.75F);
        addSea(MythEntities.THRICEMAW, "thricemaw", WaveLayers::thricemaw, WaveRig.walker(0.7F, 0.5F, 0.6F), 1.6F, 2.0F);
        // §9d den gates (models: tools/mobs/den_beasts.py).
        WaveRig scuttle = new WaveRig(0.55F, 1.1F, 0.25F, 0.15F, 1.8F, 0.7F, 0F, false, 0.08F, 0.4F, false);
        WaveRig slither = new WaveRig(0F, 0.6662F, 0F, 0.45F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false);
        addSea(DenEntities.AMBERJAW_WORKER, "amberjaw_worker", WaveLayers::amberjaw_worker, scuttle, 0.6F, 1.6F);
        addSea(DenEntities.AMBERJAW_SOLDIER, "amberjaw_soldier", WaveLayers::amberjaw_soldier, scuttle, 0.9F, 1.7F);
        addSea(DenEntities.AMBERJAW_SPITTER, "amberjaw_spitter", WaveLayers::amberjaw_spitter, scuttle, 0.7F, 1.6F);
        addSea(DenEntities.AMBERJAW_DRONE, "amberjaw_drone", WaveLayers::amberjaw_drone, scuttle, 0.5F, 1.5F);
        addSea(DenEntities.OSSARA, "ossara", WaveLayers::ossara, new WaveRig(0.35F, 0.7F, 0.5F, 0.12F, 0.9F, 0.3F, 0F, false, 0.08F, 0F, false), 2.4F, 2.9F);
        addSea(DenEntities.VEYRAX, "veyrax", WaveLayers::veyrax, new WaveRig(0.7F, 0.55F, 0.4F, 0.2F, 1.9F, 0.6F, 0F, false, 0.08F, 0F, false), 0.8F, 1.25F);
        addSea(DenEntities.WEBSTALKER, "webstalker", WaveLayers::webstalker, scuttle, 0.8F, 1.3F);
        addSea(DenEntities.VELMIRA, "velmira", WaveLayers::velmira, new WaveRig(0.45F, 0.8F, 0.4F, 0.12F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 2.3F, 2.5F);
        addSea(DenEntities.MIRE_ADDER, "mire_adder", WaveLayers::mire_adder, slither, 0.4F, 1.0F);
        addSea(DenEntities.SYTHRA, "sythra", WaveLayers::sythra, slither, 1.8F, 1.4F);
        addSea(DenEntities.ORC_DRUMMER, "orc_drummer", WaveLayers::orc_drummer, WaveRig.walker(0.55F, 0.5F, 0.2F), 0.8F, 1.15F);
        addSea(DenEntities.URZHAK, "urzhak", WaveLayers::urzhak, WaveRig.walker(0.5F, 0.5F, 0.2F), 1.0F, 1.5F);
        // §9e, the second four (models: tools/mobs/den_beasts_2.py).
        WaveRig rooted = new WaveRig(0F, 0.6662F, 0F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false);
        addSea(DenEntities.PLINTHGUARD, "plinthguard", WaveLayers::plinthguard, WaveRig.walker(0.45F, 0.6F, 0.2F), 1.1F, 1.2F);
        addSea(DenEntities.CALLIPER, "calliper", WaveLayers::calliper, new WaveRig(0.45F, 1.0F, 0.6F, 0.2F, 0.9F, 0.9F, 0F, false, 0.08F, 0.4F, false), 0.6F, 1.1F);
        addSea(DenEntities.ORVANE, "orvane", WaveLayers::orvane, new WaveRig(0.35F, 0.5F, 0.3F, 0.1F, 0.9F, 0.9F, 0F, false, 0.05F, 0F, false), 1.0F, 1.75F);
        addSea(DenEntities.URNLING, "urnling", WaveLayers::urnling, new WaveRig(0.6F, 1.2F, 0.4F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.5F, 0.95F);
        addSea(DenEntities.GILT_WARDEN, "gilt_warden", WaveLayers::gilt_warden, new WaveRig(0.5F, 0.6F, 0.3F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 9F, false), 0.6F, 1.2F);
        addSea(DenEntities.MERRAKHEN, "merrakhen", WaveLayers::merrakhen, new WaveRig(0.4F, 0.5F, 0.4F, 0.1F, 0.9F, 0.9F, 0F, false, 0.045F, 0F, false), 1.1F, 1.65F);
        addSea(DenEntities.STRINGLING, "stringling", WaveLayers::stringling, new WaveRig(0.95F, 0.9F, 1.0F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 8F, false), 0.35F, 1.0F);
        addSea(DenEntities.UNDERSTUDY, "understudy", WaveLayers::understudy, WaveRig.walker(0.8F, 0.3F, 0.2F), 0.4F, 1.05F);
        addSea(DenEntities.CORVELLE, "corvelle", WaveLayers::corvelle, new WaveRig(0F, 0.4F, 0.8F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 1.2F, 1.6F);
        addSea(DenEntities.PALECELL, "palecell", WaveLayers::palecell, new WaveRig(0.3F, 0.7F, 0F, 0.1F, 0.9F, 0.9F, 3F, false, 0.08F, 0F, false), 0.7F, 1.35F);
        addSea(DenEntities.LASHWORM, "lashworm", WaveLayers::lashworm, rooted, 0.7F, 1.4F);
        addSea(DenEntities.GHORRUM, "ghorrum", WaveLayers::ghorrum, rooted, 2.6F, 2.7F);
        // §9f, the third four (models: tools/mobs/den_beasts_3.py).
        addSea(DenEntities.STRAPLING, "strapling", WaveLayers::strapling, new WaveRig(0.7F, 0.8F, 0.5F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.4F, 1.0F);
        addSea(DenEntities.CABLEGNAW, "cablegnaw", WaveLayers::cablegnaw, new WaveRig(0.8F, 0.9F, 0.3F, 0.3F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.6F, 1.25F);
        addSea(DenEntities.HALVORN, "halvorn", WaveLayers::halvorn, new WaveRig(0.4F, 0.5F, 0.3F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 1.1F, 1.7F);
        addSea(DenEntities.SLAGLING, "slagling", WaveLayers::slagling, new WaveRig(0.8F, 1.1F, 0.5F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.4F, 0.95F);
        addSea(DenEntities.SPOILHEAP, "spoilheap", WaveLayers::spoilheap, new WaveRig(0.4F, 0.6F, 0.5F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 1.1F, 1.45F);
        addSea(DenEntities.BRONDT, "brondt", WaveLayers::brondt, new WaveRig(0.4F, 0.5F, 0.4F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 1.4F, 1.75F);
        addSea(DenEntities.NAMEBEARER, "namebearer", WaveLayers::namebearer, WaveRig.floater(0.3F, 0.2F, 0.06F), 0.4F, 1.15F);
        addSea(DenEntities.CUDGELKIN, "cudgelkin", WaveLayers::cudgelkin, new WaveRig(0.65F, 0.7F, 0.6F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.6F, 1.25F);
        addSea(DenEntities.HAESOL, "haesol", WaveLayers::haesol, new WaveRig(0.3F, 0.5F, 0.2F, 0.1F, 0.9F, 0.9F, 0F, false, 0.04F, 0F, false), 1.2F, 1.65F);
        addSea(DenEntities.STARHUSK, "starhusk", WaveLayers::starhusk, new WaveRig(0.55F, 0.6F, 0.3F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.6F, 1.2F);
        addSea(DenEntities.VOIDHOUND, "voidhound", WaveLayers::voidhound, new WaveRig(0.75F, 0.7F, 0.3F, 0.3F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.7F, 1.15F);
        addSea(DenEntities.AURELITH, "aurelith", WaveLayers::aurelith, WaveRig.floater(0.12F, 0.18F, 0.04F), 1.2F, 1.65F);
        addSea(DenEntities.HOARKIN_ARCHER, "hoarkin_archer", WaveLayers::hoarkin_archer, new WaveRig(0.65F, 0.7F, 0.5F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.45F, 1.15F);
        addSea(DenEntities.HOARKIN_BLADE, "hoarkin_blade", WaveLayers::hoarkin_blade, new WaveRig(0.75F, 0.8F, 0.6F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.45F, 1.1F);
        addSea(DenEntities.SNOWMAW, "snowmaw", WaveLayers::snowmaw, new WaveRig(0.55F, 0.6F, 0.7F, 0.1F, 0.9F, 0.9F, 0F, false, 0.1F, 0F, false), 1.1F, 1.25F);
        addSea(DenEntities.HRAVANE, "hravane", WaveLayers::hravane, new WaveRig(0.4F, 0.55F, 0.4F, 0.1F, 0.9F, 0.9F, 0F, false, 0.05F, 0F, false), 1.2F, 1.6F);
        addSea(DenEntities.OATH_HOLLOW, "oath_hollow", WaveLayers::oath_hollow, new WaveRig(0.55F, 0.6F, 0.4F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.55F, 1.15F);
        addSea(DenEntities.PENNANT_HOLLOW, "pennant_hollow", WaveLayers::pennant_hollow, new WaveRig(0.6F, 0.7F, 0.7F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.55F, 1.15F);
        addSea(DenEntities.CALDRITH, "caldrith", WaveLayers::caldrith, new WaveRig(0.45F, 0.6F, 0.4F, 0.1F, 0.9F, 0.9F, 0F, false, 0.05F, 0F, false), 1.1F, 1.6F);
        // §9h, the Pyrehold (models: tools/mobs/den_beasts_5.py).
        addSea(DenEntities.CINDLING, "cindling", WaveLayers::cindling, new WaveRig(0.8F, 1.0F, 0.6F, 0.25F, 1.6F, 0.5F, 0F, false, 0.08F, 0F, false), 0.35F, 0.95F);
        addSea(DenEntities.PYRE_BAILIFF, "pyre_bailiff", WaveLayers::pyre_bailiff, new WaveRig(0.55F, 0.65F, 0.5F, 0.16F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.55F, 1.2F);
        addSea(DenEntities.PYRE_CANTOR, "pyre_cantor", WaveLayers::pyre_cantor, new WaveRig(0F, 0.5F, 0.6F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.45F, 1.2F);
        addSea(DenEntities.TOLLKEEPER, "tollkeeper", WaveLayers::tollkeeper, new WaveRig(0.45F, 0.55F, 0.7F, 0.14F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 1.1F, 1.5F);
        addSea(DenEntities.IZKARATH, "izkarath", WaveLayers::izkarath, new WaveRig(0.4F, 0.5F, 0.5F, 0.12F, 0.5F, 0.35F, 0F, false, 0.05F, 0F, false), 1.2F, 1.75F);
        // §24c, the Reckoning Ground (model: tools/mobs/den_beasts_6.py).
        addSea(DenEntities.TALLYBACK, "tallyback", WaveLayers::tallyback, new WaveRig(0.6F, 1.0F, 0.4F, 0.3F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 1.1F, 1.3F);
        // The later red gate worlds (§28b, §29f)
        addSea(com.projectzero.gates.red.RedEntities.LATTICE_HUSK, "lattice_husk", WaveLayers::lattice_husk, new WaveRig(0.55F, 0.6F, 0.4F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.5F, 1.15F);
        addSea(com.projectzero.gates.red.RedEntities.LAMP_HUSK, "lamp_husk", WaveLayers::lamp_husk, new WaveRig(0.45F, 0.55F, 0.4F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.5F, 1.2F);
        addSea(com.projectzero.gates.red.RedEntities.WIRE_CRAWLER, "wire_crawler", WaveLayers::wire_crawler, WaveRig.walker(0.6F, 0.2F, 0F), 0.7F, 1.1F);
        addSea(com.projectzero.gates.red.RedEntities.SUSPENDED_SAINT, "suspended_saint", WaveLayers::suspended_saint, new WaveRig(0.3F, 0.35F, 0.2F, 0.1F, 0.9F, 0.9F, 0F, false, 0.03F, 0F, false), 1.6F, 2.9F);
        addSea(com.projectzero.gates.red.RedEntities.PALE_WALKER, "pale_walker", WaveLayers::pale_walker, new WaveRig(0.5F, 0.5F, 0.4F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.5F, 1.1F);
        addSea(com.projectzero.gates.red.RedEntities.WIRE_SHRIKE, "wire_shrike", WaveLayers::wire_shrike, WaveRig.bird(0.5F, 0.9F, 0.9F), 0.3F, 0.8F);
        addSea(com.projectzero.gates.red.RedEntities.LAST_KEEPER, "last_keeper", WaveLayers::last_keeper, new WaveRig(0.45F, 0.42F, 0.3F, 0.1F, 0.9F, 0.9F, 0F, false, 0.05F, 0F, false), 1.1F, 1.9F);
        addSea(com.projectzero.gates.red.RedEntities.LINGERING, "lingering", WaveLayers::lingering, new WaveRig(0.4F, 0.5F, 0.2F, 0.1F, 0.9F, 0.9F, 0F, false, 0.08F, 0F, false), 0.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        for (Entry entry : ENTRIES) e.registerLayerDefinition(entry.location(), entry.layer());
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        for (Entry entry : ENTRIES) {
            EntityType type = entry.type().get();
            boolean hung = type == com.projectzero.gates.red.RedEntities.LATTICE_HUSK.get() || type == com.projectzero.gates.red.RedEntities.SUSPENDED_SAINT.get();
            e.registerEntityRenderer(type, ctx -> hung
                    ? new HungRenderer(ctx, entry.location(), entry.id(), entry.rig(), entry.shadow(), entry.scale(), entry.alt())
                    : new WaveRenderer(ctx, entry.location(), entry.id(), entry.rig(), entry.shadow(), entry.scale(), entry.alt()));
        }
    }

    @SuppressWarnings("unused")
    private static <T extends Mob & WaveAnimated> void typeCheck() {}
}
