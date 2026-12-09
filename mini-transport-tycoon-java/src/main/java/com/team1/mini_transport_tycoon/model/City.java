package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;
import com.team1.mini_transport_tycoon.timer.GameTimer;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class City implements ChangingObject, Site, Producer, Consumer {
    public static final double CITY_GROWTH_RATE = 0.002;
    public static final Integer MAX_BUILDING_TYPE = 7;
    public static final int DEFAULT_PASSENGER_CAPACITY = 60;
    public static final int DEFAULT_GOODS_CAPACITY = 40;
    public static final double BASE_PASSENGER_CHANCE_PER_TICK = 0.2;
    public static final double GOODS_CONSUMPTION_CHANCE_PER_TICK = 0.1;
    public static final List<Cargo> CONSUMED_GOODS = List.of(Cargo.TOOLS, Cargo.PAPER, Cargo.STEEL);

    private final Map<Position, LevelItem> cityBlueprint;
    private final Map<Position, Integer> buildingTypes = new HashMap<>();
    private final GameMap map;

    private int passengerStock = 10;
    private final int maxPassengerStock = DEFAULT_PASSENGER_CAPACITY;
    private final Map<Cargo, Integer> deliveredGoods = new HashMap<>();
    private final Map<Cargo, Integer> goodsCapacity = new HashMap<>();

    public City(Position[][] positions, GameMap map) {
        this.map = map;
        initGoodsCapacity();
        List<Position> positionList = Arrays.stream(positions)
                .flatMap(Arrays::stream)
                .toList();
        cityBlueprint = new HashMap<>();
        for (Position pos : positionList) {
            if (pos.x == positions[1][0].x || pos.y == positions[0][1].y) {
                map.getMap()[pos.y][pos.x] = LevelItem.ROAD;
                cityBlueprint.put(pos, LevelItem.ROAD);
            } else {
                map.getMap()[pos.y][pos.x] = LevelItem.CITY;
                buildingTypes.put(pos, (int) (Math.random()*MAX_BUILDING_TYPE) + 1);
                cityBlueprint.put(pos, LevelItem.CITY);
            }
        }
    }
    // Mentett állásból: a térkép már tartalmazza a város mezőit, ezért azt nem írjuk át
    public City(GameMap map, Map<Position, LevelItem> blueprint, Map<Position, Integer> buildingTypes) {
        this.map = map;
        initGoodsCapacity();
        this.cityBlueprint = new HashMap<>(blueprint);
        this.buildingTypes.putAll(buildingTypes);
    }

    private void initGoodsCapacity() {
        goodsCapacity.put(Cargo.TOOLS, DEFAULT_GOODS_CAPACITY);
        goodsCapacity.put(Cargo.PAPER, DEFAULT_GOODS_CAPACITY);
        goodsCapacity.put(Cargo.STEEL, DEFAULT_GOODS_CAPACITY);
        deliveredGoods.put(Cargo.TOOLS, 0);
        deliveredGoods.put(Cargo.PAPER, 0);
        deliveredGoods.put(Cargo.STEEL, 0);
    }
    public Map<Position, LevelItem> getBlueprint() {
        return Collections.unmodifiableMap(cityBlueprint);
    }
    @Override
    public List<Position> getPositions() {
        return List.copyOf(cityBlueprint.keySet());
    }
    public Map<Position, Integer> getBuildingTypes() {
        return buildingTypes;
    }

    public String getName() {
        return "Város";
    }

    public String getDescription() {
        return "Város: utasokat (munkásokat) állít elő, emellett szerszámokat, papírt és acélt fogyaszt. Az áruellátás gyorsítja a termelést.";
    }

    @Override
    public double getProductionRate() {
        if (passengerStock >= maxPassengerStock) {
            return 0.0;
        }
        double chancePerTick = BASE_PASSENGER_CHANCE_PER_TICK;
        for (Cargo cargo : CONSUMED_GOODS) {
            if (deliveredGoods.getOrDefault(cargo, 0) > 0) {
                chancePerTick += GOODS_CONSUMPTION_CHANCE_PER_TICK;
            }
        }
        return chancePerTick * GameTimer.TICKS_PER_SECOND;
    }

    @Override
    public double getMaxProductionRate() {
        return (BASE_PASSENGER_CHANCE_PER_TICK + CONSUMED_GOODS.size() * GOODS_CONSUMPTION_CHANCE_PER_TICK)
                * GameTimer.TICKS_PER_SECOND;
    }

    public String getProductionStatusText() {
        if (passengerStock >= maxPassengerStock) {
            return "Áll (megtelt)";
        }
        int suppliedCount = 0;
        for (Cargo cargo : CONSUMED_GOODS) {
            if (deliveredGoods.getOrDefault(cargo, 0) > 0) {
                suppliedCount++;
            }
        }
        if (suppliedCount == 0) {
            return "Alap termelés (nincs áruellátás)";
        }
        return "Aktív (" + suppliedCount + "/" + CONSUMED_GOODS.size() + " árufajta ellátva)";
    }
    @Override
    public void update() {
        Map<Position, LevelItem> tempCityMap = new HashMap<>();
        for (Position pos : cityBlueprint.keySet()) {
            // Alacsonyabb valószínűséggel nő az út, mint hogy beépüljön, és csak 1 szomszédos úttal (elkerülve a 2x2-es aszfaltfoltokat)
            if (Math.random() < (CITY_GROWTH_RATE / 5) && cityBlueprint.get(pos) == LevelItem.ROAD) {
                tryGrowCityRoad(pos).ifPresent(position -> tempCityMap.put(position, LevelItem.ROAD));
            }
            if (Math.random() < CITY_GROWTH_RATE && cityBlueprint.get(pos) == LevelItem.CITY) {
                Optional<Position> item = map.tryToGrow(pos, LevelItem.EMPTY);
                if (item.isPresent()) {
                    boolean hasRoad = item.get().getNeighbours().stream()
                            .anyMatch(neighbour -> cityBlueprint.get(neighbour) == LevelItem.ROAD);
                    if (hasRoad) {
                        item.ifPresent(position -> tempCityMap.put(position, LevelItem.CITY));
                        map.setLevelItemAt(item.get(), LevelItem.CITY);
                        buildingTypes.put(item.get(), (int) (Math.random() * MAX_BUILDING_TYPE) + 1);
                    }
                }
            }
        }
        cityBlueprint.putAll(tempCityMap);

        // A város növekedése a szomszédos üres sarkok fokozatos beépítésével (City growth)
        for (Position road : cityBlueprint.keySet().stream().filter(pos -> cityBlueprint.get(pos) == LevelItem.ROAD).toList()) {
            for (Position neighbour : road.getNeighbours()) {
                if (map.isValidPosition(neighbour) && map.levelItemAt(neighbour) == LevelItem.EMPTY) {
                    long adjacentCityRoads = neighbour.getNeighbours().stream()
                            .filter(map::isValidPosition)
                            .filter(n -> cityBlueprint.get(n) == LevelItem.ROAD)
                            .count();
                    if (adjacentCityRoads >= 2 && Math.random() < CITY_GROWTH_RATE * 2) {
                        map.setLevelItemAt(neighbour, LevelItem.CITY);
                        buildingTypes.put(neighbour, (int) (Math.random() * MAX_BUILDING_TYPE) + 1);
                        cityBlueprint.put(neighbour, LevelItem.CITY);
                    }
                }
            }
        }

        // Lakosság / utasok termelődése idővel (Producer)
        if (passengerStock < maxPassengerStock && Math.random() < BASE_PASSENGER_CHANCE_PER_TICK) {
            produce(1);
        }

        // Áruk tényleges fogyasztása a városban (Consumer):
        // A lakók és üzletek időről-időre elfogyasztják a beérkezett termékeket (TOOLS, PAPER, STEEL)
        for (Cargo cargo : CONSUMED_GOODS) {
            int current = deliveredGoods.getOrDefault(cargo, 0);
            if (current > 0 && Math.random() < GOODS_CONSUMPTION_CHANCE_PER_TICK) {
                deliveredGoods.put(cargo, current - 1);
                // Ha van ellátottság, az gyorsítja a lakossági növekedést / több utas jelenik meg
                if (passengerStock < maxPassengerStock) {
                    produce(1);
                }
            }
        }
    }

    private Optional<Position> tryGrowCityRoad(Position from) {
        List<Position> candidates = from.getNeighbours();
        Collections.shuffle(candidates);
        for (Position cand : candidates) {
            if (map.isValidPosition(cand) && map.levelItemAt(cand) == LevelItem.EMPTY && countAdjacentRoads(cand) == 1) {
                map.setLevelItemAt(cand, LevelItem.ROAD);
                return Optional.of(cand);
            }
        }
        return Optional.empty();
    }

    private long countAdjacentRoads(Position pos) {
        return pos.getNeighbours().stream()
                .filter(map::isValidPosition)
                .filter(n -> {
                    LevelItem item = map.levelItemAt(n);
                    return item == LevelItem.ROAD || item == LevelItem.STATION;
                })
                .count();
    }

    // Producer interfész (Utasok / munkaerő kibocsátása)
    @Override
    public Cargo getProducedCargo() {
        return Cargo.PASSENGER;
    }

    @Override
    public int getStock() {
        return passengerStock;
    }

    @Override
    public int getMaxStock() {
        return maxPassengerStock;
    }

    @Override
    public void produce(int amount) {
        passengerStock = Math.min(maxPassengerStock, passengerStock + amount);
    }

    @Override
    public int takeCargo(int maxAmount) {
        int toTake = Math.min(passengerStock, maxAmount);
        passengerStock -= toTake;
        return toTake;
    }

    // Consumer interfész (Késztermékek és érkező utasok fogadása)
    @Override
    public boolean acceptsCargo(Cargo cargo) {
        return cargo == Cargo.PASSENGER || goodsCapacity.containsKey(cargo);
    }

    @Override
    public int getDemand(Cargo cargo) {
        if (!acceptsCargo(cargo)) return 0;
        if (cargo == Cargo.PASSENGER) {
            return Math.max(0, maxPassengerStock - passengerStock);
        }
        int cur = deliveredGoods.getOrDefault(cargo, 0);
        int cap = goodsCapacity.getOrDefault(cargo, DEFAULT_GOODS_CAPACITY);
        return Math.max(0, cap - cur);
    }

    @Override
    public int getDelivered(Cargo cargo) {
        if (cargo == Cargo.PASSENGER) return passengerStock;
        return deliveredGoods.getOrDefault(cargo, 0);
    }

    @Override
    public int getMaxCapacity(Cargo cargo) {
        if (cargo == Cargo.PASSENGER) return maxPassengerStock;
        return goodsCapacity.getOrDefault(cargo, DEFAULT_GOODS_CAPACITY);
    }

    @Override
    public int deliverCargo(Cargo cargo, int amount) {
        if (!acceptsCargo(cargo)) return 0;
        int demand = getDemand(cargo);
        int accepted = Math.min(demand, amount);
        if (cargo == Cargo.PASSENGER) {
            passengerStock += accepted;
        } else {
            deliveredGoods.put(cargo, deliveredGoods.getOrDefault(cargo, 0) + accepted);
        }
        return accepted;
    }

    @Override
    public Map<Cargo, Integer> getRequiredCargos() {
        return Collections.unmodifiableMap(deliveredGoods);
    }

    public void restoreState(int passengerStock, Map<Cargo, Integer> goods) {
        this.passengerStock = passengerStock;
        deliveredGoods.putAll(goods);
    }
}
