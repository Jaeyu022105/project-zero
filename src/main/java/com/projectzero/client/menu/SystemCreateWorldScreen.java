package com.projectzero.client.menu;

import com.projectzero.ProjectZero;
import com.projectzero.client.SystemUi;
import com.projectzero.continent.ContinentRules;
import com.projectzero.gates.GateRules;
import com.projectzero.gates.HardStartRules;
import com.projectzero.gates.SealedZoneRules;
import com.projectzero.gates.hidden.HiddenDungeonRules;
import com.projectzero.gates.red.RedGateRules;
import com.projectzero.story.StoryRules;
import com.projectzero.worldgen.town.TownRules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.EditGameRulesScreen;
import net.minecraft.client.gui.screens.worldselection.PresetEditor;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.WorldDataConfiguration;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * World creation as a System window. The vanilla screen stays behind it as the engine: every choice goes into
 * its {@link WorldCreationUiState}, and creating the world, experiments and data packs run its own code. When
 * vanilla code goes "back" to that hidden screen, {@link #of} brings this one up again.
 */
public final class SystemCreateWorldScreen extends Screen {
    private static final Map<CreateWorldScreen, SystemCreateWorldScreen> SHOWN = new WeakHashMap<>();
    private static final Method CREATE = method("onCreate"),
            EXPERIMENTS = method("openExperimentsScreen", WorldDataConfiguration.class),
            DATA_PACKS = method("openDataPackSelectionScreen", WorldDataConfiguration.class);

    private final CreateWorldScreen engine;
    private final WorldCreationUiState state;
    private int page;
    private EditBox name, seed;
    private int x, y, w, h, left, fieldW, cardX, cardW, top, tabW;

    private SystemCreateWorldScreen(CreateWorldScreen engine) {
        super(Component.translatable("selectWorld.create"));
        this.engine = engine;
        this.state = engine.getUiState();
    }

    static SystemCreateWorldScreen of(CreateWorldScreen engine) {
        return SHOWN.computeIfAbsent(engine, SystemCreateWorldScreen::new);
    }

    /** A new world first asks where to awaken (§20); coming back from another screen leads straight to the settings. */
    static Screen opening(CreateWorldScreen engine) {
        return SHOWN.containsKey(engine) ? of(engine) : of(engine).chooser(true);
    }

    private int continent() {
        return Math.max(1, Math.min(ContinentRules.values().length, state.getGameRules().getInt(ContinentRules.RULE_START)));
    }

    private Screen chooser(boolean first) {
        if (state.getGameRules().getInt(ContinentRules.RULE_START) == 0) start(1);
        return AwakeningScreen.beforeWorld(continent(), first, engine, n -> {
            start(n);
            minecraft().setScreen(this);
        }, first ? engine::popScreen : () -> minecraft().setScreen(this));
    }

    private void start(int n) {
        change(rules -> rules.getRule(ContinentRules.RULE_START).set(n, null));
    }

    private void change(Consumer<GameRules> edit) {
        GameRules rules = state.getGameRules().copy();
        edit.accept(rules);
        state.setGameRules(rules);
    }

    private static net.minecraft.client.Minecraft minecraft() {
        return net.minecraft.client.Minecraft.getInstance();
    }

    private static Method method(String name, Class<?>... args) {
        try {
            Method m = CreateWorldScreen.class.getDeclaredMethod(name, args);
            m.setAccessible(true);
            return m;
        } catch (NoSuchMethodException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void run(Method m, Object... args) {
        try {
            m.invoke(engine, args);
        } catch (IllegalAccessException ex) {
            throw new IllegalStateException(ex);
        } catch (InvocationTargetException ex) {
            if (ex.getCause() instanceof RuntimeException r) throw r;
            throw new IllegalStateException(ex.getCause());
        }
    }

    // ---------------------------------------------------------------- layout

    @Override
    protected void init() {
        engine.init(minecraft, width, height); // gives the engine its Minecraft; it is never drawn
        w = Math.min(500, width - 12);
        h = Math.min(322, height - 10);
        x = (width - w) / 2;
        y = (height - h) / 2;
        left = x + 16;
        cardW = w >= (page == 2 ? 490 : 400) ? 176 : 0; // the System rules need the room on small screens
        cardX = x + w - 16 - cardW;
        fieldW = (cardW > 0 ? cardX - 16 : x + w - 16) - left;
        top = y + 58;
        String[] tabs = {"createWorld.tab.game.title", "createWorld.tab.world.title", "screen.projectzero.create.system", "createWorld.tab.more.title"};
        tabW = Math.min(78, (w - 32) / tabs.length);
        for (int i = 0; i < tabs.length; i++) {
            int p = i;
            add(new SysButton(left + i * tabW, y + 33, tabW - 3, 18, Component.translatable(tabs[i]), SysButton.Look.TAB, () -> page == p, () -> true, () -> open(p)));
        }
        name = seed = null;
        switch (page) {
            case 0 -> game();
            case 1 -> world();
            case 2 -> system();
            default -> more();
        }
        int bottom = y + h - 32, big = (w - 38) * 2 / 3;
        add(new SysButton(left, bottom, big, 20, Component.translatable("selectWorld.create"), SysButton.Look.PLAIN, () -> false, () -> true, () -> run(CREATE)));
        add(SysButton.plain(left + big + 6, bottom, w - 38 - big, 20, Component.translatable("gui.cancel"), this::onClose));
    }

    private void open(int p) {
        page = p;
        rebuildWidgets();
    }

    private void add(SysButton b) {
        addRenderableWidget(b);
    }

    private int gap() {
        return Math.min(40, (y + h - 42 - top) / 4);
    }

    private void game() {
        name = box(top + 11, state.getName(), "selectWorld.enterName", state::setName);
        setInitialFocus(name);
        int g = gap();
        choices(top + g + 11, List.of(SelectedGameMode.SURVIVAL, SelectedGameMode.HARDCORE, SelectedGameMode.CREATIVE),
                m -> m.displayName, state::getGameMode, state::setGameMode, () -> !state.isDebug(), null);
        choices(top + 2 * g + 11, List.of(Difficulty.values()), Difficulty::getDisplayName, state::getDifficulty, state::setDifficulty,
                () -> !state.isHardcore(), Difficulty::getInfo);
        toggle(top + 3 * g + 2, "selectWorld.allowCommands.new", state::isAllowCommands, state::setAllowCommands, () -> !state.isDebug() && !state.isHardcore());
    }

    private void world() {
        int g = gap();
        int half = (fieldW - 6) / 2;
        boolean edit = state.getPresetEditor() != null;
        SysButton type = new SysButton(left, top + 11, edit ? half : fieldW, 18, state.getWorldType().describePreset(), SysButton.Look.PLAIN, () -> false,
                () -> state.getWorldType().preset() != null, this::nextType);
        if (state.getWorldType().isAmplified()) type.setTooltip(Tooltip.create(Component.translatable("generator.minecraft.amplified.info")));
        add(type);
        if (edit) add(SysButton.plain(left + half + 6, top + 11, half, 18, Component.translatable("selectWorld.customizeType"), () -> {
            PresetEditor editor = state.getPresetEditor();
            if (editor != null) minecraft.setScreen(editor.createEditScreen(engine, state.getSettings()));
        }));
        seed = box(top + g + 11, state.getSeed(), "selectWorld.enterSeed", state::setSeed);
        seed.setHint(Component.translatable("selectWorld.seedInfo").withColor(SystemUi.LOCKED & 0xFFFFFF));
        toggle(top + 2 * g + 2, "selectWorld.mapFeatures", state::isGenerateStructures, state::setGenerateStructures, () -> !state.isDebug());
        toggle(top + 3 * g + 2, "selectWorld.bonusItems", state::isBonusChest, state::setBonusChest, () -> !state.isHardcore() && !state.isDebug());
    }

    /** Our own rules, one switch each; the other game rules stay under "More". */
    private record Rule(String name, GameRules.Key<GameRules.BooleanValue> key) {}

    private static List<Rule> rules() {
        return List.of(new Rule("mainStory", StoryRules.MAIN_STORY), new Rule("frontierStart", TownRules.RULE_FRONTIER_START),
                new Rule("hardStart", HardStartRules.RULE_HARD_START), new Rule("continentSeals", ContinentRules.RULE_SEALS),
                new Rule("hostileLands", ContinentRules.RULE_HOSTILE_LANDS), new Rule("gateSpawning", GateRules.RULE_GATE_SPAWNING),
                new Rule("gateAging", GateRules.RULE_GATE_AGING), new Rule("dungeonBreaks", GateRules.RULE_DUNGEON_BREAKS),
                new Rule("breakCorruption", GateRules.RULE_BREAK_CORRUPTION), new Rule("sealedZones", SealedZoneRules.RULE_SEALED_ZONES),
                new Rule("redGates", RedGateRules.RULE_RED_GATES), new Rule("hiddenDungeons", HiddenDungeonRules.RULE_HIDDEN_DUNGEONS));
    }

    private int ruleRow() {
        return Math.min(24, (y + h - 44 - top - 36) / ((rules().size() + 1) / 2));
    }

    private void system() {
        ContinentRules c = ContinentRules.byNumber(continent());
        add(SysButton.plain(left, top + 11, fieldW, 18, Component.empty().append(c.theme()).append("  ").append(AwakeningScreen.levels(c)), () -> minecraft.setScreen(chooser(false))));
        List<Rule> rules = rules();
        for (int i = 0; i < rules.size(); i++) {
            Rule r = rules.get(i);
            int half = (fieldW - 10) / 2, rx = left + i % 2 * (half + 10);
            SysButton b = new SysButton(rx + half - 22, top + 36 + i / 2 * ruleRow(), 22, 11, Component.translatable("screen.projectzero.create.rule." + r.name()), SysButton.Look.SWITCH,
                    () -> state.getGameRules().getBoolean(r.key()), () -> true,
                    () -> change(all -> all.getRule(r.key()).set(!all.getBoolean(r.key()), null)));
            b.setTooltip(Tooltip.create(Component.translatable("screen.projectzero.create.rule." + r.name() + ".info")));
            add(b);
        }
    }

    private void nextType() {
        var all = hasAltDown() ? state.getAltPresetList() : state.getNormalPresetList();
        if (all.isEmpty()) return;
        int at = all.indexOf(state.getWorldType());
        state.setWorldType(all.get(Math.floorMod(at + (hasShiftDown() ? -1 : 1), all.size())));
        rebuildWidgets();
    }

    private void more() {
        String[] keys = {"selectWorld.gameRules", "selectWorld.experiments", "selectWorld.dataPacks"};
        Runnable[] acts = {
                () -> minecraft.setScreen(new EditGameRulesScreen(state.getGameRules().copy(), rules -> {
                    minecraft.setScreen(this);
                    rules.ifPresent(state::setGameRules);
                })),
                () -> run(EXPERIMENTS, state.getSettings().dataConfiguration()),
                () -> run(DATA_PACKS, state.getSettings().dataConfiguration())};
        for (int i = 0; i < 3; i++) add(SysButton.plain(left, top + 6 + i * 27, fieldW, 20, Component.translatable(keys[i]), acts[i]));
    }

    private EditBox box(int by, String value, String label, Consumer<String> changed) {
        EditBox b = new EditBox(font, left + 6, by + 5, fieldW - 12, 10, Component.translatable(label));
        b.setBordered(false);
        b.setMaxLength(128);
        b.setValue(value);
        b.setResponder(changed);
        return addRenderableWidget(b);
    }

    private <T> void choices(int by, List<T> all, java.util.function.Function<T, Component> text, java.util.function.Supplier<T> now, Consumer<T> pick,
                             BooleanSupplier usable, @org.jetbrains.annotations.Nullable java.util.function.Function<T, Component> info) {
        int n = all.size(), cw = (fieldW - 3 * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            T one = all.get(i);
            SysButton b = new SysButton(left + i * (cw + 3), by, cw, 18, text.apply(one), SysButton.Look.CHOICE, () -> now.get() == one, usable, () -> pick.accept(one));
            if (info != null) b.setTooltip(Tooltip.create(info.apply(one)));
            add(b);
        }
    }

    private void toggle(int by, String key, BooleanSupplier now, Consumer<Boolean> set, BooleanSupplier usable) {
        add(new SysButton(left + fieldW - 24, by, 24, 11, Component.translatable(key), SysButton.Look.SWITCH, now, usable, () -> set.accept(!now.getAsBoolean())));
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        MenuBackdrop.draw(g, width, height);
        SystemUi.systemFrame(g, font, x, y, w, h, title.getString());
        SystemUi.tabBaseline(g, left, y + 51, w - 32, left + page * tabW, tabW - 3);
        SystemUi.divider(g, x + 12, y + h - 38, w - 24);
        int gap = gap();
        switch (page) {
            case 0 -> {
                label(g, "selectWorld.enterName", top);
                field(g, top + 11, name);
                label(g, "selectWorld.gameMode", top + gap);
                label(g, "options.difficulty", top + 2 * gap);
                label(g, "selectWorld.allowCommands.new", top + 3 * gap + 3);
                note(g, "selectWorld.allowCommands.info", top + 3 * gap + 15);
            }
            case 1 -> {
                label(g, "selectWorld.mapType", top);
                label(g, "selectWorld.enterSeed", top + gap);
                field(g, top + gap + 11, seed);
                label(g, "selectWorld.mapFeatures", top + 2 * gap + 3);
                note(g, "selectWorld.mapFeatures.info", top + 2 * gap + 15);
                label(g, "selectWorld.bonusItems", top + 3 * gap + 3);
            }
            case 2 -> {
                label(g, "screen.projectzero.create.awaken", top);
                List<Rule> rules = rules();
                int half = (fieldW - 10) / 2;
                for (int i = 0; i < rules.size(); i++) {
                    String s = Component.translatable("screen.projectzero.create.rule." + rules.get(i).name()).getString();
                    g.drawString(font, font.plainSubstrByWidth(s, half - 25), left + i % 2 * (half + 10), top + 38 + i / 2 * ruleRow(),
                            state.getGameRules().getBoolean(rules.get(i).key()) ? 0xFFD5DEE8 : SystemUi.MUTED, false);
                }
            }
            default -> {}
        }
        if (cardW > 0) card(g);
    }

    private void label(GuiGraphics g, String key, int ly) {
        g.drawString(font, Component.translatable(key).getString().toUpperCase(java.util.Locale.ROOT), left, ly, SystemUi.LABEL, false);
    }

    private void note(GuiGraphics g, String key, int ny) {
        if (ny + 9 > y + h - 40) return;
        g.drawString(font, font.plainSubstrByWidth(Component.translatable(key).getString(), fieldW), left, ny, SystemUi.MUTED, false);
    }

    private void field(GuiGraphics g, int fy, EditBox box) {
        SystemUi.inset(g, left, fy, fieldW, 18);
        if (box != null && box.isFocused()) g.renderOutline(left, fy, fieldW, 18, SystemUi.BORDER);
    }

    /** What kind of run this will be, with a picture that follows the game mode. */
    private void card(GuiGraphics g) {
        int cy = top, ch = y + h - 46 - top, ph = Math.min(ch / 2, cardW * 9 / 16);
        SystemUi.inset(g, cardX, cy, cardW, ch);
        if (page == 2) {
            ContinentRules c = ContinentRules.byNumber(continent());
            AwakeningScreen.picture(g, continent(), cardX + 1, cy + 1, cardW - 2, ph);
            g.drawString(font, c.theme().getString().toUpperCase(java.util.Locale.ROOT), cardX + 9, cy + ph + 9, SystemUi.HIGHLIGHT, false);
            g.drawString(font, AwakeningScreen.levels(c), cardX + 9, cy + ph + 21, 0xFFFFD34D, false);
            int ly = cy + ph + 34;
            for (var line : font.split(c.trait().description(), cardW - 18)) {
                if (ly + 9 > cy + ch - 3) break;
                g.drawString(font, line, cardX + 9, ly, 0xFFD5DEE8, false);
                ly += 10;
            }
            return;
        }
        SelectedGameMode mode = state.getGameMode();
        String plate = mode == SelectedGameMode.CREATIVE ? "day" : mode == SelectedGameMode.HARDCORE ? "night" : "sunset";
        ResourceLocation tex = ProjectZero.id("textures/gui/menu/" + plate + ".png");
        int crop = Math.round(256F * ph / (cardW * 9F / 16F));
        // The day picture has its peaks on the right, so it is shown closer.
        int part = plate.equals("day") ? 150 : 256;
        g.blit(tex, cardX + 1, cy + 1, cardW - 2, ph, 256F - part, (256 - crop * part / 256F) / 2F, part, crop * part / 256, 256, 256);
        g.fill(cardX + 1, cy + 1 + ph, cardX + cardW - 1, cy + 2 + ph, SystemUi.BORDER_DIM);
        int ty = cy + ph + 9;
        g.drawString(font, mode.displayName.getString().toUpperCase(java.util.Locale.ROOT), cardX + 9, ty, SystemUi.HIGHLIGHT, false);
        ty += 13;
        String key = mode == SelectedGameMode.CREATIVE ? "creative" : mode == SelectedGameMode.HARDCORE ? "hardcore" : "survival";
        for (var line : font.split(Component.translatable("screen.projectzero.create." + key), cardW - 18)) {
            if (ty + 9 > cy + ch - 3) break;
            g.drawString(font, line, cardX + 9, ty, 0xFFD5DEE8, false);
            ty += 10;
        }
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (super.keyPressed(key, scan, mods)) return true;
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            run(CREATE);
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        engine.popScreen();
    }
}
