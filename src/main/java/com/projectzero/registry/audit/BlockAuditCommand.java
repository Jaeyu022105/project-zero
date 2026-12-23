package com.projectzero.registry.audit;

import com.mojang.brigadier.CommandDispatcher;
import com.projectzero.ProjectZero;
import com.projectzero.den.block.DrawnWallBlock;
import com.projectzero.mobs.drake.WyrmEggBlock;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Debug command {@code /pz blocks audit}: writes one line per Project Zero block to
 * {@code projectzero-blocks.csv} in the game folder (hardness, blast resistance, tool, tier, mining times, drops,
 * recipes, fire), warns about the mistakes owner rule §17a forbids, and lists crafting recipes that shadow each other.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BlockAuditCommand {
    private BlockAuditCommand() {}

    private static final Item[] IRON_TOOLS = {Items.IRON_PICKAXE, Items.IRON_AXE, Items.IRON_SHOVEL, Items.IRON_HOE};
    private static final int DROP_ROLLS = 30;

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz").requires(src -> src.hasPermission(2))
                .then(Commands.literal("blocks").then(Commands.literal("audit")
                        .executes(ctx -> run(ctx.getSource())))));
    }

    private static int run(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPos.containing(source.getPosition());
        Map<Item, TreeSet<String>> recipes = recipesByResult(level);
        List<String> lines = new ArrayList<>();
        lines.add("id,hardness,blast,needs_tool,tool,tier,hand_s,iron_tool_s,light,flammability,fire_spread,has_item,drops,recipes,problems");
        int blocks = 0;
        int flagged = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals(ProjectZero.MOD_ID)) continue;
            blocks++;
            BlockState state = block.defaultBlockState();
            float hardness = state.getDestroySpeed(level, pos);
            boolean needsTool = state.requiresCorrectToolForDrops();
            String tool = tools(state);
            Item item = block.asItem();
            ItemStack best = bestTool(state);
            String drops = drops(state, level, pos, best);
            boolean noTable = block.getLootTable().location().getPath().equals("empty");
            String made = String.join(" ", recipes.getOrDefault(item, new TreeSet<>()));

            List<String> problems = new ArrayList<>();
            if (hardness >= 0 && needsTool && tool.isEmpty()) problems.add("needs a tool but has no tool tag");
            if (hardness >= 1.0F && tool.isEmpty() && !(block instanceof WyrmEggBlock)) problems.add("no tool mines it faster");
            if (drops.isEmpty() && !noTable) drops = dropsWithCare(state, level, pos);
            if (hardness >= 0 && drops.isEmpty() && !noTable && !(block instanceof DrawnWallBlock)) problems.add("drops nothing");
            if (!problems.isEmpty()) flagged++;

            lines.add(String.join(",", id.getPath(), num(hardness), num(block.getExplosionResistance()),
                    needsTool ? "yes" : "no", tool, tier(state),
                    seconds(state, hardness, ItemStack.EMPTY), seconds(state, hardness, best),
                    String.valueOf(state.getLightEmission(level, pos)),
                    String.valueOf(state.getFlammability(level, pos, Direction.UP)),
                    String.valueOf(state.getFireSpreadSpeed(level, pos, Direction.UP)),
                    item == Items.AIR ? "no" : "yes", noTable ? "none on purpose" : drops, made,
                    String.join("; ", problems)));
        }
        Path file = level.getServer().getServerDirectory().resolve("projectzero-blocks.csv");
        try {
            Files.write(file, lines);
        } catch (IOException e) {
            source.sendFailure(Component.literal("Could not write " + file + ": " + e.getMessage()));
            return 0;
        }
        List<String> clashes = recipeClashes(level);
        for (String clash : clashes) source.sendSuccess(() -> Component.literal(clash), false);
        int total = blocks;
        int bad = flagged;
        source.sendSuccess(() -> Component.literal(total + " blocks written to " + file.toAbsolutePath().normalize()
                + ", " + bad + " with problems. " + clashes.size() + " crafting clashes."), false);
        return total;
    }

    /**
     * Lays out every crafting recipe with the first item each ingredient accepts and asks the game what it would make.
     * Two answers mean a player can only ever get one of them.
     */
    private static List<String> recipeClashes(ServerLevel level) {
        TreeSet<String> out = new TreeSet<>();
        List<RecipeHolder<CraftingRecipe>> all = level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
        for (RecipeHolder<CraftingRecipe> holder : all) {
            CraftingRecipe recipe = holder.value();
            if (recipe.isSpecial() || recipe.getIngredients().isEmpty()) continue;
            int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            int height = recipe instanceof ShapedRecipe shaped ? shaped.getHeight() : 3;
            List<ItemStack> grid = new ArrayList<>();
            for (Ingredient ingredient : recipe.getIngredients()) {
                ItemStack[] accepted = ingredient.getItems();
                grid.add(accepted.length == 0 ? ItemStack.EMPTY : accepted[0].copyWithCount(1));
            }
            while (grid.size() < width * height) grid.add(ItemStack.EMPTY);
            CraftingInput input = CraftingInput.of(width, height, grid);
            List<RecipeHolder<CraftingRecipe>> fits = all.stream().filter(r -> r.value().matches(input, level)).toList();
            ItemStack result = recipe.assemble(input, level.registryAccess());
            boolean differ = fits.stream().anyMatch(r -> !ItemStack.matches(r.value().assemble(input, level.registryAccess()), result));
            List<String> made = fits.stream().map(r -> r.id().toString()).sorted().toList();
            if (differ && made.stream().anyMatch(r -> r.startsWith(ProjectZero.MOD_ID + ":"))) {
                out.add("Same grid, several results: " + String.join(", ", made));
            }
        }
        return new ArrayList<>(out);
    }

    private static Map<Item, TreeSet<String>> recipesByResult(ServerLevel level) {
        Map<Item, TreeSet<String>> out = new java.util.HashMap<>();
        for (RecipeHolder<?> holder : level.getServer().getRecipeManager().getRecipes()) {
            ItemStack result = holder.value().getResultItem(level.registryAccess());
            if (result.isEmpty()) continue;
            String type = BuiltInRegistries.RECIPE_TYPE.getKey(holder.value().getType()).getPath();
            out.computeIfAbsent(result.getItem(), i -> new TreeSet<>()).add(type + ":" + holder.id().getPath());
        }
        return out;
    }

    private static String tools(BlockState state) {
        List<String> out = new ArrayList<>();
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) out.add("pickaxe");
        if (state.is(BlockTags.MINEABLE_WITH_AXE)) out.add("axe");
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) out.add("shovel");
        if (state.is(BlockTags.MINEABLE_WITH_HOE)) out.add("hoe");
        return String.join("+", out);
    }

    private static String tier(BlockState state) {
        if (state.is(BlockTags.NEEDS_DIAMOND_TOOL)) return "diamond";
        if (state.is(BlockTags.NEEDS_IRON_TOOL)) return "iron";
        if (state.is(BlockTags.NEEDS_STONE_TOOL)) return "stone";
        return "any";
    }

    private static ItemStack bestTool(BlockState state) {
        ItemStack best = ItemStack.EMPTY;
        float speed = 1.0F;
        for (Item tool : IRON_TOOLS) {
            ItemStack stack = new ItemStack(tool);
            float s = stack.getDestroySpeed(state);
            if (s > speed) {
                speed = s;
                best = stack;
            }
        }
        return best;
    }

    /** Vanilla's mining time, standing on the ground with no effects. */
    private static String seconds(BlockState state, float hardness, ItemStack tool) {
        if (hardness < 0) return "never";
        if (hardness == 0) return "0";
        boolean harvest = !state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state);
        float perTick = tool.getDestroySpeed(state) / hardness / (harvest ? 30.0F : 100.0F);
        if (perTick >= 1.0F) return "0";
        return num((float) Math.ceil(1.0F / perTick) / 20.0F);
    }

    /** What the block gave over {@link #DROP_ROLLS} breaks, with the most of each item. */
    private static String drops(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool) {
        Map<String, Integer> most = new TreeMap<>();
        for (int i = 0; i < DROP_ROLLS; i++) {
            LootParams.Builder params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                    .withParameter(LootContextParams.TOOL, tool);
            for (ItemStack stack : state.getDrops(params)) {
                most.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(), stack.getCount(), Math::max);
            }
        }
        return most.entrySet().stream().map(e -> e.getKey() + " x" + e.getValue()).collect(Collectors.joining(" "));
    }

    /** For glass, leaves and the like: what silk touch or shears get. */
    private static String dropsWithCare(BlockState state, ServerLevel level, BlockPos pos) {
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        String got = drops(state, level, pos, silk);
        if (!got.isEmpty()) return "silk touch: " + got;
        got = drops(state, level, pos, new ItemStack(Items.SHEARS));
        return got.isEmpty() ? "" : "shears: " + got;
    }

    private static String num(float value) {
        String s = String.format(Locale.ROOT, "%.2f", value);
        return s.contains(".") ? s.replaceAll("0+$", "").replaceAll("\\.$", "") : s;
    }
}
