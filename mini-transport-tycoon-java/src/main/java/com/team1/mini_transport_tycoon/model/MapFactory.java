package com.team1.mini_transport_tycoon.model;

import de.kherud.llama.InferenceParameters;
import de.kherud.llama.LlamaModel;
import de.kherud.llama.ModelParameters;
import de.kherud.llama.args.LogFormat;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MapFactory {
    private static final String DEFAULT_MODEL_PATH = "data/SmolLM2-135M-Instruct-Q4_K_M.gguf";
    private static LlamaModel llamaModel;

    static final int INDUSTRY_COUNT = 10;
    static final int CITY_COUNT = 7;
    static final int FOREST_COUNT = 20;
    static final int WATER_COUNT = 5;
    private final GameMap map;
    private final Random rand = new Random();
    private String modelPath = DEFAULT_MODEL_PATH;

    public MapFactory(GameMap map) {
        this.map = map;
    }
    protected void clearModelPathForFallbackTesting() {
        // This method is for testing purposes to set a custom model path
        this.modelPath = "";
    }

    public static void preloadModel() {
        Thread preloadThread = new Thread(MapFactory::getModel, "MapFactory-AI-Preload");
        preloadThread.setDaemon(true);
        preloadThread.start();
    }

    private static synchronized LlamaModel getModel() {
        if (llamaModel == null) {
            Path path = Paths.get(DEFAULT_MODEL_PATH);
            if (Files.isRegularFile(path)) {
                try {
                    LlamaModel.setLogger(LogFormat.TEXT, (level, msg) -> {});
                    ModelParameters params = new ModelParameters()
                            .setModel(path.toString())
                            .setCtxSize(1024)
                            .setPredict(1024)
                            .setThreads(4)
                            .skipWarmup()
                            .disableLog();
                    llamaModel = new LlamaModel(params);
                    Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                        if (llamaModel != null) llamaModel.close();
                    }));
                } catch (Throwable e) {
                    System.err.println("Local AI model betöltése sikertelen: " + e.getMessage());
                }
            }
        }
        return llamaModel;
    }

    public List<ChangingObject> createMap() {
        List<ChangingObject> changingObjects = new ArrayList<>();
        int targetRivers = 1 + rand.nextInt(3);
        String plan = generateMapPlanWithAi(targetRivers);
        if (plan == null || plan.isBlank()) {
            plan = loadFallbackPlan();
        }

        for (String rawLine : plan.split("\\R")) {
            int idx = rawLine.indexOf("RIVER");
            if (idx < 0) idx = rawLine.indexOf("LAKE");
            if (idx < 0) idx = rawLine.indexOf("FOREST");
            if (idx < 0) idx = rawLine.indexOf("CITY");
            if (idx < 0) idx = rawLine.indexOf("INDUSTRY");
            if (idx < 0) continue;

            String[] p = rawLine.substring(idx).replace("\"", "").replace(",", " ").trim().split("\\s+");
            switch (p[0]) {
                case "RIVER" -> {
                    boolean isLarge = "LARGE".equals(p[1]);
                    List<Position> pts = new ArrayList<>();
                    for (int i = 2; i + 1 < p.length; i += 2) {
                        pts.add(new Position(Integer.parseInt(p[i]), Integer.parseInt(p[i + 1])));
                    }
                    drawRiver(pts, isLarge);
                }
                case "LAKE" -> {
                    for (int i = 1; i + 1 < p.length; i += 2) {
                        growCluster(new Position(Integer.parseInt(p[i]), Integer.parseInt(p[i + 1])),
                                5 + rand.nextInt(4), LevelItem.WATER);
                    }
                }
                case "FOREST" -> {
                    for (int i = 1; i + 1 < p.length; i += 2) {
                        ChangingObject f = growCluster(new Position(Integer.parseInt(p[i]), Integer.parseInt(p[i + 1])),
                                5 + rand.nextInt(4), LevelItem.FOREST);
                        if (f != null) changingObjects.add(f);
                    }
                }
                case "CITY" -> {
                    for (int i = 1; i + 1 < p.length; i += 2) {
                        ChangingObject c = placeBuilding(new Position(Integer.parseInt(p[i]), Integer.parseInt(p[i + 1])),
                                3, LevelItem.CITY);
                        if (c != null) changingObjects.add(c);
                    }
                }
                case "INDUSTRY" -> {
                    int industryIndex = 0;
                    for (int i = 1; i + 1 < p.length; i += 2) {
                        Industry.IndustryRecipe recipe = Industry.RECIPES.get(industryIndex % Industry.RECIPES.size());
                        ChangingObject ind = placeIndustry(new Position(Integer.parseInt(p[i]), Integer.parseInt(p[i + 1])),
                                2, recipe);
                        if (ind != null) {
                            changingObjects.add(ind);
                            industryIndex++;
                        }
                    }
                }
            }
        }
        return changingObjects;
    }

    private String loadFallbackPlan() {
        try (InputStream is = MapFactory.class.getResourceAsStream("/fallback_map.json")) {
            return is != null ? new String(is.readAllBytes(), StandardCharsets.UTF_8) : "";
        } catch (Exception e) {
            return "";
        }
    }

    private String buildGrammar(int riverCount) {
        StringBuilder root = new StringBuilder("root ::=");
        StringBuilder rules = new StringBuilder();

        for (int r = 0; r < riverCount; r++) {
            root.append(" river").append(r);
            String rType = (r == 0) ? "SMALL" : (r == 1) ? "LARGE" : (rand.nextBoolean() ? "SMALL" : "LARGE");
            boolean horizontal = (r % 2 == 0) ? rand.nextBoolean() : (r == 1);
            int pointCount = 5 + rand.nextInt(6);

            rules.append("river").append(r).append(" ::= \"RIVER ").append(rType).append("\"");
            for (int p = 0; p < pointCount; p++) {
                if (horizontal) {
                    int xStep = (p * (map.getCols() - 1)) / (pointCount - 1);
                    rules.append(" \" ").append(xStep).append(",\" y");
                } else {
                    int yStep = (p * (map.getRows() - 1)) / (pointCount - 1);
                    rules.append(" \" \" x \",").append(yStep).append("\"");
                }
            }
            rules.append(" \"\\n\"\n");
        }

        root.append(" lakes forests cities industries\n");
        rules.append("lakes ::= \"LAKE\"").append(" \" \" x \",\" y".repeat(WATER_COUNT)).append(" \"\\n\"\n");
        rules.append("forests ::= \"FOREST\"").append(" \" \" x \",\" y".repeat(FOREST_COUNT)).append(" \"\\n\"\n");
        rules.append("cities ::= \"CITY\"").append(" \" \" x \",\" y".repeat(CITY_COUNT)).append(" \"\\n\"\n");
        rules.append("industries ::= \"INDUSTRY\"").append(" \" \" x \",\" y".repeat(INDUSTRY_COUNT)).append(" \"\\n\"\n");
        rules.append("x ::= [1-6][0-9] | \"7\" [0-4]\ny ::= [1-4][0-9] | \"5\" [0-4]\n");
        return root.toString() + rules;
    }

    private String generateMapPlanWithAi(int riverCount) {
        if (modelPath.isBlank() || !Files.isRegularFile(Paths.get(modelPath))) return null;
        LlamaModel model = getModel();
        if (model == null) return null;

        int seed = rand.nextInt(1_000_000);
        String prompt = "80x60 map layout (seed " + seed + ", " + riverCount + " rivers):\n";
        // Lehet hogy érdemes lenne bővíteni a promptot, bár ez a kicsi modell nem biztos hogy bármit is megért belőle.
        //TODO: Kipróbálni a promptbővítést. Esetleg a Tempreaturet és a büntetéseket is érdemes lehet megnézni.
        try {
            InferenceParameters inferParams = new InferenceParameters(prompt)
                    .setGrammar(buildGrammar(riverCount))
                    .setTemperature(1.1f)
                    .setRepeatPenalty(1.15f)
                    .setFrequencyPenalty(0.6f)
                    .setPresencePenalty(0.5f)
                    .setTopK(40)
                    .setSeed(seed)
                    .setNPredict(1024);
            return model.complete(inferParams);
        } catch (Exception e) {
            return null;
        }
    }

    private void drawRiver(List<Position> points, boolean isLarge) {
        for (int i = 0; i < points.size() - 1; i++) {
            Position p1 = points.get(i), p2 = points.get(i + 1);
            int steps = Math.max(1, Math.max(Math.abs(p2.x - p1.x), Math.abs(p2.y - p1.y)));
            for (int s = 0; s <= steps; s++) {
                int cx = (int) Math.round(p1.x + (p2.x - p1.x) * ((double) s / steps));
                int cy = (int) Math.round(p1.y + (p2.y - p1.y) * ((double) s / steps));
                int width = isLarge ? (2 + rand.nextInt(3)) : (1 + rand.nextInt(2));
                int offset = width / 2;
                for (int dy = -offset; dy < -offset + width; dy++) {
                    for (int dx = -offset; dx < -offset + width; dx++) {
                        Position wp = new Position(cx + dx, cy + dy);
                        if (map.isValidPosition(wp) && map.levelItemAt(wp) == LevelItem.EMPTY) {
                            map.setLevelItemAt(wp, LevelItem.WATER);
                        }
                    }
                }
            }
        }
    }

    private ChangingObject growCluster(Position preferredSeed, int estimatedWidth, LevelItem itemType) {
        Position seed = findNearestEmpty(preferredSeed, 1);
        if (seed == null) return null;
        List<Position> cluster = new ArrayList<>();
        map.setLevelItemAt(seed, itemType);
        cluster.add(seed);

        for (int i = 0; i < estimatedWidth; i++) {
            for (Position pos : new ArrayList<>(cluster)) {
                Position newPos = pos.getNeighbours().remove(rand.nextInt(4));
                if (map.isValidPosition(newPos) && map.levelItemAt(newPos) == LevelItem.EMPTY) {
                    map.setLevelItemAt(newPos, itemType);
                    cluster.add(newPos);
                }
            }
        }
        return itemType == LevelItem.FOREST ? new Forest(cluster, map) : null;
    }

    private ChangingObject placeBuilding(Position preferredPos, int size, LevelItem itemType) {
        Position start = findNearestEmpty(preferredPos, size);
        if (start == null) return null;
        if (itemType == LevelItem.CITY) {
            Position[][] positions = new Position[size][size];
            for (int y = start.y; y < start.y + size; y++)
                for (int x = start.x; x < start.x + size; x++)
                    positions[x - start.x][y - start.y] = new Position(x, y);
            return new City(positions, map);
        }
        if (itemType == LevelItem.INDUSTRY) {
            return placeIndustry(preferredPos, size, Industry.RECIPES.get(rand.nextInt(Industry.RECIPES.size())));
        }
        for (int y = start.y; y < start.y + size; y++)
            for (int x = start.x; x < start.x + size; x++)
                map.getMap()[y][x] = itemType;
        return null;
    }

    private ChangingObject placeIndustry(Position preferredPos, int size, Industry.IndustryRecipe recipe) {
        Position start = findNearestEmpty(preferredPos, size);
        if (start == null) return null;
        List<Position> posList = new ArrayList<>();
        for (int y = start.y; y < start.y + size; y++) {
            for (int x = start.x; x < start.x + size; x++) {
                map.getMap()[y][x] = LevelItem.INDUSTRY;
                posList.add(new Position(x, y));
            }
        }
        return new Industry(posList, recipe.name(), recipe.rawMaterial(), recipe.producedCargo());
    }

    private Position findNearestEmpty(Position preferred, int size) {
        int maxX = map.getCols() - size, maxY = map.getRows() - size;
        int baseX = Math.max(2, Math.min(maxX - 2, preferred.x));
        int baseY = Math.max(2, Math.min(maxY - 2, preferred.y));
        for (int r = 0; r <= Math.max(maxX, maxY); r++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.abs(dx) != r && Math.abs(dy) != r) continue;
                    int x = baseX + dx, y = baseY + dy;
                    if (x >= 1 && x <= maxX - 1 && y >= 1 && y <= maxY - 1 && canPlaceBlock(x, y, size))
                        return new Position(x, y);
                }
            }
        }
        return null;
    }

    private boolean canPlaceBlock(int startX, int startY, int size) {
        for (int y = startY - 1; y <= startY + size; y++)
            for (int x = startX - 1; x <= startX + size; x++)
                if (map.isValidPosition(new Position(x, y)) && map.levelItemAt(y, x) != LevelItem.EMPTY)
                    return false;
        return true;
    }
}
