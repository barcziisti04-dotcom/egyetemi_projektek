package com.team1.mini_transport_tycoon.model;

import java.util.*;

import com.team1.mini_transport_tycoon.model.vehicle.Cargobay;
import com.team1.mini_transport_tycoon.model.vehicle.Direction;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;
import com.team1.mini_transport_tycoon.model.vehicle.VehicleType;
import com.team1.mini_transport_tycoon.timer.GameTime;
import com.team1.mini_transport_tycoon.timer.Timer;

// A játéktér állapotát (grid), az objektumokat és a járműveket kezeli.
public class GameLevel {
    public final int rows, cols;
    public final Timer timer;
    public final GameMap map;
    private final ArrayList<Vehicle> vehicles = new ArrayList<>();
    private final List<ChangingObject> changingObjects;
    private final List<Station> stations = new ArrayList<>();
    private final List<Bridge> bridges = new ArrayList<>();

    private final Budget budget;
    private final List<MoneyEvent> moneyEvents = new ArrayList<>(); // a nézet még fel nem dolgozott bevételei
    private int lastUpkeepDay = -1; // melyik napra vontuk le utoljára a fenntartási díjat (-1: még egyszer sem)
    // Kereszteződésenként a behajtásra váró járművek érkezési sorrendben
    private final Map<Position, Deque<Vehicle>> intersectionQueues = new HashMap<>();
    private final Runnable tickFunction = () -> {
        chargeDailyUpkeep(Timer.getInstance().getElapsedMillis());
        stepVehicles();
        updateChangingObjects();
    };

    public GameLevel(int rows, int cols, Budget budget) {
        this.rows = rows;
        this.cols = cols;
        this.map = new GameMap(rows, cols);
        this.budget = budget;
        this.changingObjects = new MapFactory(map).createMap();
        this.timer = Timer.getInstance();
        timer.addTickFunction(tickFunction);
    }

    // Mentett állásból: a térképet nem generáljuk, hanem a betöltött objektumokból rakjuk össze
    public GameLevel(GameMap map, Budget budget, List<ChangingObject> changingObjects,
                     List<Station> stations, List<Bridge> bridges, List<Vehicle> vehicles) {
        this.rows = map.getRows();
        this.cols = map.getCols();
        this.map = map;
        this.budget = budget;
        this.changingObjects = new ArrayList<>(changingObjects);
        this.stations.addAll(stations);
        this.bridges.addAll(bridges);
        this.vehicles.addAll(vehicles);
        this.timer = Timer.getInstance();
        timer.addTickFunction(tickFunction);
    }

    // Minden új játéknap elején levonja a járművek napi fenntartási díját.
    // Az első hívás (játék kezdete vagy betöltés) csak megjegyzi a napot, így ugyanarra a napra nincs dupla levonás.
    void chargeDailyUpkeep(int elapsedMillis) {
        int day = GameTime.day(elapsedMillis);
        if (lastUpkeepDay == -1) {
            lastUpkeepDay = day;
            return;
        }
        if (day > lastUpkeepDay) {
            lastUpkeepDay = day;
            int upkeep = vehicles.stream().mapToInt(v -> v.type.getDailyUpkeep()).sum();
            if (upkeep > 0) budget.charge(upkeep);
        }
    }

    // Egy megállásnál több szomszédos helyszínnek is leadhat a jármű: ezek egyetlen „+összeg” feliratot adnak
    private void mergeMoneyEventsSince(int fromIndex, Position at) {
        if (moneyEvents.size() - fromIndex <= 1) return;
        List<MoneyEvent> added = moneyEvents.subList(fromIndex, moneyEvents.size());
        int total = added.stream().mapToInt(MoneyEvent::amount).sum();
        added.clear();
        moneyEvents.add(new MoneyEvent(at, total));
    }

    // A legutóbbi lekérdezés óta keletkezett bevételek (a lekérdezés kiüríti a listát)
    public List<MoneyEvent> takeMoneyEvents() {
        List<MoneyEvent> events = new ArrayList<>(moneyEvents);
        moneyEvents.clear();
        return events;
    }

    // A pálya leiratkozik a timerről, hogy lecserélés után ne fusson tovább a háttérben
    public void dispose() {
        timer.removeTickFunction(tickFunction);
    }


    // Jármű vásárlás a garázsban: az új jármű a garázs előtti útmezőn jelenik meg
    public boolean buyVehicle(VehicleType type, Garage garage) {
        Optional<Position> exit = getGarageExit(garage);
        if (exit.isPresent() && budget.purchase(type.price)) {
            vehicles.add(new Vehicle(exit.get(), type));
            return true;
        }
        return false;
    }

    // A garázs melletti első út- vagy megállómező, ide áll ki a megvett jármű
    public Optional<Position> getGarageExit(Garage garage) {
        return garage.getPosition().getNeighbours().stream()
                .filter(map::isValidPosition)
                .filter(n -> map.levelItemAt(n) == LevelItem.ROAD || map.levelItemAt(n) == LevelItem.STATION)
                .findFirst();
    }

    public Optional<Garage> getGarageAt(Position p) {
        return changingObjects.stream()
                .filter(obj -> obj instanceof Garage)
                .map(obj -> (Garage) obj)
                .filter(g -> g.getPosition().equals(p))
                .findFirst();
    }

    public Optional<Station> getStationAt(Position p) {
        return stations.stream().filter(s -> s.pos.equals(p)).findFirst();
    }

    public Optional<Vehicle> getVehicleAt(Position p) {
        return vehicles.stream().filter(v -> v.getPosition().equals(p)).findFirst();
    }

    public Optional<Site> getSiteAt(Position p) {
        if (!map.isValidPosition(p)) return Optional.empty();
        LevelItem item = map.levelItemAt(p);
        if (item != LevelItem.INDUSTRY && item != LevelItem.CITY) {
            return Optional.empty();
        }
        return changingObjects.stream()
                .filter(obj -> obj instanceof Site)
                .map(obj -> (Site) obj)
                .filter(site -> site.getPositions().contains(p))
                .findFirst();
    }

    public boolean canAfford(int amount) {
        return budget.getBalance() >= amount;
    }

    // Van-e úthálózaton át vezető kapcsolat a két mező között
    public boolean hasPath(Position from, Position to) {
        return from.equals(to) || !findPath(from, to).isEmpty();
    }

    // A jármű útvonalának lecserélése (a Jármű ablak „Mentés” gombja hívja)
    public void setRoute(Vehicle v, List<Position> stops) {
        List<Position> route = new ArrayList<>(stops);
        int index = 0;
        // Ha a jármű éppen a garázs felé tart karbantartásra, a garázs maradjon a célpontja
        if (v.getUnderMaintenance() && !v.stopped) {
            Optional<Position> garage = v.itinerary.stream()
                    .filter(p -> map.levelItemAt(p) == LevelItem.GARAGE)
                    .findFirst();
            if (garage.isPresent()) {
                route.add(garage.get());
                index = route.size() - 1;
            }
        }
        v.itinerary = route;
        v.currentItineraryIndex = index;
        v.currentPath.clear(); // Újratervezés kikényszerítése
    }

    // Járművek listája
    public ArrayList<Vehicle> getVehicles() {
        return vehicles;
    }

    public List<ChangingObject> getChangingObjects() {
        return changingObjects;
    }

    // Megálló építése: csak érvényes helyre, és csak ha ki tudjuk fizetni
    public boolean buildStation(int x, int y) {
        Position p = new Position(x, y);
        if (getStationPlacementError(p).isPresent() || !budget.purchase(Station.STATION_COST)) {
            return false;
        }
        map.setLevelItemAt(y, x, LevelItem.STATION);
        stations.add(new Station(p, "Megálló #" + (stations.size() + 1)));
        return true;
    }

    // Miért nem építhető ide megálló (üres, ha építhető). A pénzt nem vizsgálja.
    public Optional<String> getStationPlacementError(Position p) {
        if (!map.isValidPosition(p)) return Optional.of("A pályán kívül van");
        LevelItem item = map.levelItemAt(p);
        if (item == LevelItem.STATION) return Optional.of("Itt már van megálló");
        if (isBridgeAt(p)) return Optional.of("Hídra nem építhető megálló");
        if (item != LevelItem.ROAD) return Optional.of("Nincs úthoz kötve");
        boolean hasSiteNeighbour = p.getNeighbours().stream()
                .filter(map::isValidPosition)
                .map(map::levelItemAt)
                .anyMatch(n -> n == LevelItem.CITY || n == LevelItem.INDUSTRY);
        if (!hasSiteNeighbour) return Optional.of("Nincs város vagy üzem a közelben");
        return Optional.empty();
    }

    // Megállók listája
    public List<Station> getStations() { return stations; }

    // Hidak listája
    public List<Bridge> getBridges() { return bridges; }

    // Út építése egy mezőre
    public boolean buildRoad(int x, int y) {
        return buildRoads(List.of(new Position(x, y)));
    }

    // Építhető-e út az adott mezőre (csak üres mezőre lehet)
    public boolean canBuildRoadAt(Position p) {
        return map.isValidPosition(p) && (map.levelItemAt(p) == LevelItem.EMPTY || map.levelItemAt(p) == LevelItem.FOREST) ;
    }

    // Már út vagy megálló van-e a mezőn (ezeket építéskor átugorjuk, nem kerülnek pénzbe)
    public boolean isRoadAt(Position p) {
        return map.isValidPosition(p)
                && (map.levelItemAt(p) == LevelItem.ROAD || map.levelItemAt(p) == LevelItem.STATION);
    }

    // A vonal mezőiből az utak költsége (csak az üres mezők számítanak)
    public int getRoadCost(List<Position> line) {
        List<Position> road = line.stream().filter(this::canBuildRoadAt).toList();
        int treeCount = road.stream().filter(x -> map.levelItemAt(x) == LevelItem.FOREST).mapToInt(x -> {
            Forest forest = changingObjects.stream()
                    .filter(obj -> obj instanceof Forest)
                    .map(obj -> (Forest) obj)
                    .filter(f -> f.getPositions().contains(x))
                    .findFirst()
                    .orElse(null);
            if (forest != null) {
                Forest.ForestField field = forest.getForestFields().get(x);
                return field != null ? field.getTreeCount() : 0;
            } else {
                return 0;
            }
        }).sum();
        return (int) road.size() * GameMap.ROAD_COST + treeCount * GameMap.FOREST_CLEAR_COST;
    }


    // Útépítés egy vonalban: az üres mezőkre épül út, de csak ha a teljes költséget fedezi az egyenleg
    public boolean buildRoads(List<Position> line) {
        List<Position> tiles = line.stream().filter(this::canBuildRoadAt).distinct().toList();

        if (tiles.isEmpty() || !budget.purchase(getRoadCost(tiles))) {  //TODO: borzasztó rossz helyen van ez a konstans
            return false;
        }
        for (Position p : tiles) {
            boolean wasForest = map.levelItemAt(p) == LevelItem.FOREST;
            map.setLevelItemAt(p, LevelItem.ROAD);
            // Ha erdő volt, akkor a mezőn lévő erdőt is eltávolítjuk
            if (wasForest) {
                changingObjects.stream()
                        .filter(obj -> obj instanceof Forest)
                        .map(obj -> (Forest) obj)
                        .filter(f -> f.getPositions().contains(p))
                        .findFirst()
                        .ifPresent(f -> f.removeForestField(p));
            }
        }
        return true;
    }

    // Garázs építése
    public boolean buildGarage(int x, int y) {
        Position p = new Position(x, y);
        if (getGaragePlacementError(p).isPresent() || !budget.purchase(Garage.GARAGE_COST)) {
            return false;
        }
        map.setLevelItemAt(y, x, LevelItem.GARAGE);
        changingObjects.add(new Garage(p, "Garázs #" + (changingObjects.size() + 1)));
        return true;
    }

    // Miért nem építhető ide garázs (üres, ha építhető). A pénzt nem vizsgálja.
    public Optional<String> getGaragePlacementError(Position p) {
        if (!map.isValidPosition(p)) return Optional.of("A pályán kívül van");
        LevelItem current = map.levelItemAt(p);
        if (current == LevelItem.GARAGE) return Optional.of("Itt már van garázs");
        if (current != LevelItem.EMPTY) return Optional.of("Csak üres mezőre építhető");
        boolean hasRoadNeighbour = p.getNeighbours().stream()
                .filter(map::isValidPosition)
                .map(map::levelItemAt)
                .anyMatch(n -> n == LevelItem.ROAD || n == LevelItem.STATION);
        if (!hasRoadNeighbour) return Optional.of("Csak út mellé építhető");
        return Optional.empty();
    }

    // Híd építése (alapértelmezetten 1 hosszú, vízszintes)
    public boolean buildBridge(int x, int y) {
        return buildBridge(x, y, Bridge.SHORT_LENGTH, true);
    }

    // Híd építése megadott hosszal (1, 3 vagy 5) és iránnyal
    public boolean buildBridge(int x, int y, int length, boolean horizontal) {
        if (length != Bridge.SHORT_LENGTH && length != Bridge.MIDDLE_LENGTH && length != Bridge.LONG_LENGTH) {
            return false;
        }
        Bridge bridge = new Bridge(new Position(x, y), length, horizontal);
        for (Position pos : bridge.getPositions()) {
            if (!map.isValidPosition(pos) || isBridgeAt(pos)) {
                return false;
            }
            LevelItem item = map.levelItemAt(pos);
            if (item != LevelItem.WATER && item != LevelItem.EMPTY && item != LevelItem.ROAD) {
                return false;
            }
        }
        if (!budget.purchase(bridge.getCost())) {
            return false;
        }
        for (Position pos : bridge.getPositions()) {
            if (map.levelItemAt(pos) == LevelItem.WATER) {
                bridge.addWaterPosition(pos);
            }
            map.setLevelItemAt(pos.y, pos.x, LevelItem.ROAD);
        }
        bridges.add(bridge);
        return true;
    }

    public boolean isBridgeAt(Position pos) {
        for (Bridge bridge : bridges) {
            if (bridge.getPositions().contains(pos)) {
                return true;
            }
        }
        return false;
    }

    public boolean canMoveBetween(Position from, Position to) {
        for (Bridge bridge : bridges) {
            if (!bridge.canConnect(from, to)) {
                return false;
            }
        }
        return true;
    }

    // BFS útkeresés
    public List<Position> findPath(Position start, Position goal) {
        if (!map.isValidPosition(start) || !map.isValidPosition(goal)) return new ArrayList<>();

        boolean[][] visited = new boolean[rows][cols];
        Position[][] parent = new Position[rows][cols];
        Queue<Position> queue = new LinkedList<>();

        queue.add(start);
        visited[start.y][start.x] = true;

        // A 4 lehetséges irány (Fel, Le, Balra, Jobbra)
        int[] dx = {0, 0, -1, 1};
        int[] dy = {-1, 1, 0, 0};

        boolean found = false;

        while (!queue.isEmpty()) {
            Position curr = queue.poll();

            if (curr.x == goal.x && curr.y == goal.y) {
                found = true;
                break;
            }

            for (int i = 0; i < 4; i++) {
                int nx = curr.x + dx[i];
                int ny = curr.y + dy[i];
                Position nextPos = new Position(nx, ny);

                // Csak akkor léphetünk oda, ha a pályán van, még nem voltunk ott, és ÚT (ROAD)
                // (Kivétel: ha maga a célpont nem út, de oda akarunk érni, azt megengedjük)
                if (map.isValidPosition(nextPos) && !visited[ny][nx] && canMoveBetween(curr, nextPos)) {
                    if (map.levelItemAt(ny, nx) == LevelItem.ROAD || map.levelItemAt(ny, nx) == LevelItem.STATION || (nx == goal.x && ny == goal.y)) {
                        visited[ny][nx] = true;
                        parent[ny][nx] = curr;
                        queue.add(nextPos);
                    }
                }
            }
        }

        List<Position> path = new ArrayList<>();
        if (found) {
            Position step = goal;
            while (step != null && !step.equals(start)) {
                path.add(step);
                step = parent[step.y][step.x];
            }
            // Mivel a céltól indultunk visszafelé, meg kell fordítani a listát
            Collections.reverse(path);
        }

        return path; // Ha üres listát ad vissza, nincs elérhető út!
    }

    public void stepVehicles() {
        for (Vehicle v : vehicles) {
            // Ha nincs megadva útvonal, az autó áll
            if (v.itinerary.isEmpty()) continue;
            
            if (v.stopped) {
                if (v.getUnderMaintenance() && map.isValidPosition(v.getPosition()) && map.levelItemAt(v.getPosition()) == LevelItem.GARAGE) {
                    // Várunk a garázsra, hogy befejezze a karbantartást (a Garage.update() fogja un-stoppolni)
                } else {
                    int eventsBefore = moneyEvents.size();
                    for (Position pos : v.getPosition().getNeighbours()) {
                        tryToUnloadCargo(v, pos);
                    }
                    mergeMoneyEventsSince(eventsBefore, v.getPosition());
                    v.stopped = false;
                }
                continue; // Várunk egy ticket
            }

            // Ha jelenleg nincs kiszámolt lépésről-lépésre útja, számoljunk egyet
            if (v.currentPath == null || v.currentPath.isEmpty()) {
                // Biztonsági ellenőrzés: ha az index kiment a határok közül (pl. törlés vagy karbantartás miatt)
                if (v.currentItineraryIndex >= v.itinerary.size()) {
                    v.currentItineraryIndex = 0;
                }
                
                Position nextDest = v.itinerary.get(v.currentItineraryIndex);

                // Ha már elérte a jelenlegi célpontját, lépjünk a körjárat következő elemére
                if (v.getPosition().equals(nextDest)) {
                    v.stopped = true;
                    v.currentItineraryIndex = (v.currentItineraryIndex + 1) % v.itinerary.size();
                    
                    // Ha a jelenlegi cél a garázs volt karbantartás miatt, kezdjük meg a javítást
                    if (v.getUnderMaintenance() && map.levelItemAt(v.getPosition()) == LevelItem.GARAGE) {
                        Optional<Garage> garageOpt = changingObjects.stream()
                                .filter(obj -> obj instanceof Garage)
                                .map(obj -> (Garage) obj)
                                .filter(g -> g.getPosition().equals(v.getPosition()))
                                .findFirst();
                        if (garageOpt.isPresent()) {
                            budget.charge(garageOpt.get().repair(v));
                        }
                        
                        // Garázst eltávolítjuk az útvonalból
                        int garageIndex = v.itinerary.indexOf(v.getPosition());
                        if (garageIndex != -1) {
                            v.itinerary.remove(garageIndex);
                            if (v.currentItineraryIndex > garageIndex) {
                                v.currentItineraryIndex--;
                            }
                            if (v.currentItineraryIndex >= v.itinerary.size()) v.currentItineraryIndex = 0;
                        }
                        continue;
                    }
                    
                    if (v.itinerary.isEmpty()) continue;
                    nextDest = v.itinerary.get(v.currentItineraryIndex);
                }

                v.currentPath = findPath(v.getPosition(), nextDest);
            }

            // Csak akkor lépünk, ha nem állt meg ebben a tickben
            if (!v.stopped && v.currentPath != null && !v.currentPath.isEmpty()) {
                Position nextTile = v.currentPath.get(0);

                Direction intendedDirection = Direction.getDirection(nextTile.x - v.getPosition().x, nextTile.y - v.getPosition().y);
                if (intendedDirection == null) intendedDirection = v.direction;
                v.direction = intendedDirection;

                boolean tileOccupied = false;
                for (Vehicle otherVehicle : vehicles) {
                    if (otherVehicle != v && otherVehicle.getPosition().equals(nextTile)) {
                        if (otherVehicle.direction == intendedDirection || otherVehicle.stopped) {
                            tileOccupied = true;
                            break;
                        }
                    }
                }

                if (!tileOccupied && isIntersection(nextTile)) {
                    tileOccupied = !mayEnterIntersection(v, nextTile);
                }

                if (!tileOccupied) {
                    if (v.canMoveThisTick()) {
                        Position entered = v.currentPath.remove(0);
                        v.updatePosition(entered);
                        Deque<Vehicle> queue = intersectionQueues.get(entered);
                        if (queue != null) queue.remove(v);
                        budget.charge(v.returnConsumption());
                        handleMaintenance(v);
                    }
                }
            }
        }
    }

    // Kereszteződés: olyan út- vagy megállómező, amelybe legalább 3 irányból vezet út
    public boolean isIntersection(Position p) {
        if (!isRoadAt(p)) return false;
        long roadNeighbours = p.getNeighbours().stream()
                .filter(n -> isRoadAt(n) && canMoveBetween(p, n))
                .count();
        return roadNeighbours >= 3;
    }

    // A kereszteződés elé érkező jármű beáll a sorba; csak a sor elején álló hajthat be, és csak ha üres a kereszteződés
    boolean mayEnterIntersection(Vehicle v, Position intersection) {
        Deque<Vehicle> queue = intersectionQueues.computeIfAbsent(intersection, k -> new ArrayDeque<>());
        // Aki már nem ide tart (új útvonal, eladás, karbantartás), kikerül a sorból
        queue.removeIf(o -> o != v && (!vehicles.contains(o) || o.currentPath == null
                || o.currentPath.isEmpty() || !o.currentPath.get(0).equals(intersection)));
        if (!queue.contains(v)) queue.addLast(v);
        boolean occupied = vehicles.stream().anyMatch(o -> o != v && o.getPosition().equals(intersection));
        return queue.peekFirst() == v && !occupied;
    }

    // Teszteléshez: a kereszteződésre várakozók érkezési sorrendben
    List<Vehicle> getIntersectionQueue(Position intersection) {
        return new ArrayList<>(intersectionQueues.getOrDefault(intersection, new ArrayDeque<>()));
    }

    private void tryToStop(Vehicle v) {
        // Ha a jármű megállóban van, akkor "megáll" és vár egy tick-et
        if (map.levelItemAt(v.getPosition()) == LevelItem.STATION) {
            v.stopped = true;
        }
    }

    private void tryToUnloadCargo(Vehicle vehicle, Position pos) {
        if (map.isValidPosition(pos) && (map.levelItemAt(pos) == LevelItem.INDUSTRY || map.levelItemAt(pos) == LevelItem.CITY)) {
            Optional<Site> siteOpt = changingObjects.stream()
                    .filter(obj -> obj instanceof Site)
                    .map(obj -> (Site) obj)
                    .filter(s -> s.getPositions().contains(pos))
                    .findFirst();
            if (siteOpt.isPresent()) {
                Site site = siteOpt.get();
                Cargobay cargobay = vehicle.getCargobay();

                // 1. LEADÁS (Unload / Deliver): ha a helyszín Consumer és igényli a rakományt
                if (site instanceof Consumer consumer) {
                    int earned = 0;
                    Map<Cargobay.Cargo, Integer> currentCargos = cargobay.getCargos();
                    for (Map.Entry<Cargobay.Cargo, Integer> entry : currentCargos.entrySet()) {
                        Cargobay.Cargo cargo = entry.getKey();
                        int amountOnVehicle = entry.getValue();
                        if (amountOnVehicle > 0 && consumer.acceptsCargo(cargo)) {
                            int demand = consumer.getDemand(cargo);
                            int toDeliver = Math.min(amountOnVehicle, demand);
                            if (toDeliver > 0) {
                                cargobay.unload(cargo, toDeliver);
                                consumer.deliverCargo(cargo, toDeliver);
                                // Pénzjutalom a játékosnak: utasért 20, egyéb áruért 35 egységenként
                                int rewardPerUnit = (cargo == Cargobay.Cargo.PASSENGER) ? 20 : 35;
                                budget.earn(toDeliver * rewardPerUnit);
                                earned += toDeliver * rewardPerUnit;
                            }
                        }
                    }
                    if (earned > 0) {
                        moneyEvents.add(new MoneyEvent(vehicle.getPosition(), earned));
                    }
                }

                // 2. FELVÉTEL (Load / Pickup): ha a helyszín Producer és a jármű tudja szállítani
                if (site instanceof Producer producer) {
                    Cargobay.Cargo produced = producer.getProducedCargo();
                    if (vehicle.type.validator.apply(produced) && cargobay.availableSlots()) {
                        int freeSlots = cargobay.getFreeSlots();
                        int toTake = producer.takeCargo(freeSlots);
                        if (toTake > 0) {
                            List<Cargobay.Cargo> toLoad = new ArrayList<>();
                            for (int i = 0; i < toTake; i++) {
                                toLoad.add(produced);
                            }
                            cargobay.load(toLoad);
                        }
                    }
                }
            }
        }
        vehicle.stopped = false; // újraindul
    }

    private void handleMaintenance(Vehicle v) {
        if (!v.getUnderMaintenance() && v.checkMaintenance()) {
            Position currentPos = v.getPosition();
            Optional<Garage> nearestGarage = changingObjects.stream()
                    .filter(obj -> obj instanceof Garage)
                    .map(obj -> (Garage) obj)
                    .filter(g -> !findPath(currentPos, g.getPosition()).isEmpty())
                    .min(Comparator.comparingInt(g -> findPath(currentPos, g.getPosition()).size()));

            if (nearestGarage.isPresent()) {
                Position garagePos = nearestGarage.get().getPosition();
                List<Position> pathToGarage = findPath(currentPos, garagePos);
                if (!pathToGarage.isEmpty()) {
                    v.itinerary.add(garagePos);
                    v.currentItineraryIndex = v.itinerary.size() - 1;
                    v.setUnderMaintenance(true);
                    v.currentPath = new ArrayList<>(pathToGarage);
                    v.stopped = false;
                }
            }
        }
    }

    public void updateChangingObjects() {
        List<ChangingObject> copy = new ArrayList<>(changingObjects);
        for (ChangingObject obj : copy) {
            obj.update();
        }
    }


}
