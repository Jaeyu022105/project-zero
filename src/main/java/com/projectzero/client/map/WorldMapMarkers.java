package com.projectzero.client.map;

import com.projectzero.gates.GateRank;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Client view-model for persistent gate sightings and future settlement/travel overlays. */
public final class WorldMapMarkers {
    private WorldMapMarkers() {}
    public record Gate(BlockPos pos, GateRank rank, boolean broken) {}
    public record Civilization(String id, BlockPos pos, int tier, String name) {}
    public record Route(String id, List<BlockPos> points, String kind, String name) {
        public Route { points = List.copyOf(points); }
    }
    private static final Map<ResourceLocation, Map<BlockPos, Gate>> GATES = new HashMap<>();
    private static final Map<ResourceLocation, List<Civilization>> CIVILIZATIONS_BY_DIM = new HashMap<>();
    private static final Map<ResourceLocation, List<Route>> ROUTES_BY_DIM = new HashMap<>();
    private static final List<Civilization> CIVILIZATIONS = new ArrayList<>();
    private static final List<Route> ROUTES = new ArrayList<>();
    private static Component objectiveLine;
    private static BlockPos objective;

    public static List<Gate> gates(ResourceLocation dimension) {
        return List.copyOf(GATES.getOrDefault(dimension, Map.of()).values());
    }

    public static void rememberGate(ResourceLocation dimension, BlockPos pos, GateRank rank, boolean broken) {
        GATES.computeIfAbsent(dimension, key -> new HashMap<>()).put(pos.immutable(), new Gate(pos.immutable(), rank, broken));
    }

    public static void reconcileGates(Level level, BlockPos center, int radius, List<Gate> observed) {
        Map<BlockPos, Gate> gates = GATES.computeIfAbsent(level.dimension().location(), key -> new HashMap<>());
        double radiusSq = (double) radius * radius;
        gates.entrySet().removeIf(entry -> entry.getKey().distSqr(center) <= radiusSq
                && level.hasChunkAt(entry.getKey()) && observed.stream().noneMatch(g -> g.pos().equals(entry.getKey())));
        for (Gate gate : observed) rememberGate(level.dimension().location(), gate.pos(), gate.rank(), gate.broken());
    }

    /** Hook for planned settlements; markers become visible after civilization discovery is implemented. */
    public static void addCivilization(String id, BlockPos pos, int tier, String name) {
        CIVILIZATIONS.removeIf(c -> c.id().equals(id));
        CIVILIZATIONS.add(new Civilization(id, pos.immutable(), tier, name));
    }

    public static void setCivilizations(ResourceLocation dimension, List<Civilization> towns) {
        CIVILIZATIONS_BY_DIM.put(dimension, List.copyOf(towns));
        CIVILIZATIONS.clear();
        CIVILIZATIONS.addAll(towns);
    }

    public static List<Civilization> civilizations(ResourceLocation dimension) {
        return List.copyOf(CIVILIZATIONS_BY_DIM.getOrDefault(dimension, List.of()));
    }

    /** Hook for train, subway, and plane routes / station hubs (dimension-scoped). */
    public static void addRoute(String id, List<BlockPos> points, String kind, String name) {
        ROUTES.removeIf(route -> route.id().equals(id));
        ROUTES.add(new Route(id, points, kind, name));
    }

    public static void setRoutes(ResourceLocation dimension, List<Route> routes) {
        ROUTES_BY_DIM.put(dimension, List.copyOf(routes));
        ROUTES.clear();
        ROUTES.addAll(routes);
    }

    public static List<Route> routes(ResourceLocation dimension) {
        return List.copyOf(ROUTES_BY_DIM.getOrDefault(dimension, List.of()));
    }

    public static List<Civilization> civilizations() { return List.copyOf(CIVILIZATIONS); }
    public static List<Route> routes() { return List.copyOf(ROUTES); }
    public static void setObjective(Component line, BlockPos target) {
        objectiveLine = line;
        objective = target == null ? null : target.immutable();
    }
    public static Component objectiveLine() { return objectiveLine; }
    public static BlockPos objective() { return objective; }
    public static void clear() { GATES.clear(); CIVILIZATIONS_BY_DIM.clear(); ROUTES_BY_DIM.clear(); CIVILIZATIONS.clear(); ROUTES.clear(); objective = null; objectiveLine = null; }
}
