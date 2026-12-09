package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;
import com.team1.mini_transport_tycoon.timer.GameTimer;

import java.util.*;

public class Industry implements ChangingObject, Site, Producer, Consumer {
    public static final int DEFAULT_MAX_STOCK = 50;
    public static final int DEFAULT_INPUT_CAPACITY = 30;
    public static final double PRODUCTION_CHANCE_PER_TICK = 0.7;

    private final List<Position> positions;
    private final String name;
    private final Cargo producedCargo;
    private final Cargo rawMaterial;
    private int stock;
    private final int maxStock;

    private final Map<Cargo, Integer> inputStock = new HashMap<>();
    private final Map<Cargo, Integer> inputCapacity = new HashMap<>();
    private final Random random = new Random();

    public record IndustryRecipe(String name, Cargo rawMaterial, Cargo producedCargo) {}

    public static final List<IndustryRecipe> RECIPES = List.of(
            new IndustryRecipe("Vasbánya", Cargo.TOOLS, Cargo.IRON),      // Eszközöket/gépeket igényel és Vasércet termel
            new IndustryRecipe("Fűrésztelep", Cargo.TOOLS, Cargo.WOOD),   // Eszközöket igényel és Fát termel
            new IndustryRecipe("Acélmű", Cargo.IRON, Cargo.STEEL),        // Vasércből Acélt állít elő
            new IndustryRecipe("Papírgyár", Cargo.WOOD, Cargo.PAPER),     // Fából Papírt állít elő
            new IndustryRecipe("Gépgyár", Cargo.STEEL, Cargo.TOOLS)       // Acélból Eszközöket/Gépeket állít elő (ami visszacsatol a bányákhoz és városokhoz)
    );

    public Industry(List<Position> positions, String name, Cargo rawMaterial, Cargo producedCargo) {
        this.positions = new ArrayList<>(positions);
        this.name = name;
        this.rawMaterial = rawMaterial;
        this.producedCargo = producedCargo;
        this.maxStock = DEFAULT_MAX_STOCK;
        // Kezdeti készletek és alapanyagok, hogy már a játék elején indulhasson a termelés és szállítás
        this.stock = 5;

        // Consumer rész: munkaerő (PASSENGER) és az adott ipari alapanyag (rawMaterial)
        inputCapacity.put(Cargo.PASSENGER, DEFAULT_INPUT_CAPACITY);
        inputCapacity.put(rawMaterial, DEFAULT_INPUT_CAPACITY);

        inputStock.put(Cargo.PASSENGER, 5);
        inputStock.put(rawMaterial, 10);
    }

    public Industry(List<Position> positions) {
        this(positions, new Random());
    }

    private static IndustryRecipe getRandomRecipe(Random rand) {
        return RECIPES.get(rand.nextInt(RECIPES.size()));
    }

    public Industry(List<Position> positions, Random rand) {
        this(positions, getRandomRecipe(rand));
    }

    private Industry(List<Position> positions, IndustryRecipe recipe) {
        this(positions, recipe.name(), recipe.rawMaterial(), recipe.producedCargo());
    }

    public String getName() {
        return name;
    }

    public Cargo getRawMaterial() {
        return rawMaterial;
    }

    public boolean canProduce() {
        int passengers = inputStock.getOrDefault(Cargo.PASSENGER, 0);
        int raw = inputStock.getOrDefault(rawMaterial, 0);
        return passengers >= 1 && raw >= 1 && stock < maxStock;
    }

    @Override
    public double getProductionRate() {
        return canProduce() ? PRODUCTION_CHANCE_PER_TICK * GameTimer.TICKS_PER_SECOND : 0.0;
    }

    @Override
    public double getMaxProductionRate() {
        return PRODUCTION_CHANCE_PER_TICK * GameTimer.TICKS_PER_SECOND;
    }

    public String getDescription() {
        return name + ": " + cargoAccusative(producedCargo)
                + " állít elő, ehhez munkásokra és " + cargoSublative(rawMaterial) + " van szükség.";
    }

    public String getProductionStatusText() {
        if (stock >= maxStock) {
            return "Áll (raktár megtelt)";
        }
        int passengers = inputStock.getOrDefault(Cargo.PASSENGER, 0);
        int raw = inputStock.getOrDefault(rawMaterial, 0);
        if (passengers < 1 && raw < 1) {
            return "Áll (nincs munkaerő és " + cargoNominativeLower(rawMaterial) + ")";
        }
        if (passengers < 1) {
            return "Áll (nincs munkaerő)";
        }
        if (raw < 1) {
            return "Áll (nincs " + cargoNominativeLower(rawMaterial) + ")";
        }
        return "Aktív";
    }

    private static String cargoAccusative(Cargo cargo) {
        return switch (cargo) {
            case IRON -> "vasércet";
            case WOOD -> "faanyagot";
            case STEEL -> "acélt";
            case PAPER -> "papírt";
            case TOOLS -> "szerszámokat";
            case PASSENGER -> "utasokat";
        };
    }

    private static String cargoSublative(Cargo cargo) {
        return switch (cargo) {
            case IRON -> "vasércre";
            case WOOD -> "faanyagra";
            case STEEL -> "acélra";
            case PAPER -> "papírra";
            case TOOLS -> "szerszámokra";
            case PASSENGER -> "munkásokra";
        };
    }

    private static String cargoNominativeLower(Cargo cargo) {
        return switch (cargo) {
            case IRON -> "vasérc";
            case WOOD -> "faanyag";
            case STEEL -> "acél";
            case PAPER -> "papír";
            case TOOLS -> "szerszám";
            case PASSENGER -> "munkaerő";
        };
    }

    // Site interfész
    @Override
    public List<Position> getPositions() {
        return Collections.unmodifiableList(positions);
    }

    // Producer interfész
    @Override
    public Cargo getProducedCargo() {
        return producedCargo;
    }

    @Override
    public int getStock() {
        return stock;
    }

    @Override
    public int getMaxStock() {
        return maxStock;
    }

    @Override
    public void produce(int amount) {
        this.stock = Math.min(maxStock, this.stock + amount);
    }

    @Override
    public int takeCargo(int maxAmount) {
        int toTake = Math.min(stock, maxAmount);
        stock -= toTake;
        return toTake;
    }

    // Consumer interfész
    @Override
    public boolean acceptsCargo(Cargo cargo) {
        return cargo == Cargo.PASSENGER || cargo == rawMaterial;
    }

    @Override
    public int getDemand(Cargo cargo) {
        if (!acceptsCargo(cargo)) return 0;
        int current = inputStock.getOrDefault(cargo, 0);
        int cap = inputCapacity.getOrDefault(cargo, DEFAULT_INPUT_CAPACITY);
        return Math.max(0, cap - current);
    }

    @Override
    public int getDelivered(Cargo cargo) {
        return inputStock.getOrDefault(cargo, 0);
    }

    @Override
    public int getMaxCapacity(Cargo cargo) {
        return inputCapacity.getOrDefault(cargo, DEFAULT_INPUT_CAPACITY);
    }

    @Override
    public int deliverCargo(Cargo cargo, int amount) {
        if (!acceptsCargo(cargo)) return 0;
        int demand = getDemand(cargo);
        int accepted = Math.min(demand, amount);
        inputStock.put(cargo, inputStock.getOrDefault(cargo, 0) + accepted);
        return accepted;
    }

    @Override
    public Map<Cargo, Integer> getRequiredCargos() {
        return Collections.unmodifiableMap(inputStock);
    }

    // ChangingObject interfész - a GameTimer minden tickjében az updateChangingObjects hívja
    @Override
    public void update() {
        // Termeléshez kell: legalább 1 munkaerő (PASSENGER) és 1 alapanyag (rawMaterial)
        int passengers = inputStock.getOrDefault(Cargo.PASSENGER, 0);
        int raw = inputStock.getOrDefault(rawMaterial, 0);

        if (canProduce()) {
            // Randomizált termelés: nem minden tickben termel fixen, hanem bizonyos eséllyel (pl. 30%)
            if (random.nextDouble() < PRODUCTION_CHANCE_PER_TICK) {
                inputStock.put(Cargo.PASSENGER, passengers - 1);
                inputStock.put(rawMaterial, raw - 1);
                produce(1);
            }
        }
    }

    // Mentéshez és visszaállításhoz
    public void restoreState(int stock, int passengers, int raw) {
        this.stock = stock;
        inputStock.put(Cargo.PASSENGER, passengers);
        inputStock.put(rawMaterial, raw);
    }
}
