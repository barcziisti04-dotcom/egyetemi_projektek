package com.team1.mini_transport_tycoon.persistence;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.team1.mini_transport_tycoon.model.Bridge;
import com.team1.mini_transport_tycoon.model.Budget;
import com.team1.mini_transport_tycoon.model.ChangingObject;
import com.team1.mini_transport_tycoon.model.City;
import com.team1.mini_transport_tycoon.model.Forest;
import com.team1.mini_transport_tycoon.model.GameLevel;
import com.team1.mini_transport_tycoon.model.GameMap;
import com.team1.mini_transport_tycoon.model.Garage;
import com.team1.mini_transport_tycoon.model.LevelItem;
import com.team1.mini_transport_tycoon.model.Position;
import com.team1.mini_transport_tycoon.model.Station;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// A játékállás mentése JSON fájlba és visszatöltése onnan
public final class GameSaver {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public record LoadedGame(GameLevel level, Budget budget, int elapsedMillis) {}

    private GameSaver() {}

    public static void save(GameLevel level, int balance, int elapsedMillis, Path file) throws IOException {
        SaveData data = toData(level, balance, elapsedMillis);
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        Files.writeString(file, GSON.toJson(data), StandardCharsets.UTF_8);
    }

    public static LoadedGame load(Path file) throws IOException {
        try {
            SaveData data = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), SaveData.class);
            if (data == null || data.version != SaveData.CURRENT_VERSION) {
                throw new IOException("Ismeretlen vagy hibás mentésfájl");
            }
            return fromData(data);
        } catch (JsonParseException | IllegalArgumentException | IndexOutOfBoundsException | NullPointerException e) {
            throw new IOException("Hibás mentésfájl", e);
        }
    }

    // ---------- Modell -> mentés ----------

    private static SaveData toData(GameLevel level, int balance, int elapsedMillis) {
        SaveData data = new SaveData();
        data.version = SaveData.CURRENT_VERSION;
        data.balance = balance;
        data.elapsedMillis = elapsedMillis;
        data.rows = level.rows;
        data.cols = level.cols;

        for (int y = 0; y < level.rows; y++) {
            StringBuilder row = new StringBuilder(level.cols);
            for (int x = 0; x < level.cols; x++) {
                row.append(level.map.levelItemAt(y, x).representation);
            }
            data.map.add(row.toString());
        }

        for (ChangingObject obj : level.getChangingObjects()) {
            if (obj instanceof City city) {
                data.cities.add(toData(city));
            } else if (obj instanceof com.team1.mini_transport_tycoon.model.Industry industry) {
                data.industries.add(toData(industry));
            } else if (obj instanceof Forest forest) {
                data.forests.add(toData(forest));
            } else if (obj instanceof Garage garage) {
                data.garages.add(toData(garage));
            }
        }
        for (Station station : level.getStations()) {
            SaveData.StationData sd = new SaveData.StationData();
            sd.pos = station.pos;
            sd.name = station.name;
            data.stations.add(sd);
        }
        for (Bridge bridge : level.getBridges()) {
            SaveData.BridgeData bd = new SaveData.BridgeData();
            bd.start = bridge.getStartPosition();
            bd.length = bridge.getLength();
            bd.horizontal = bridge.isHorizontal();
            bd.water.addAll(bridge.getWaterPositions());
            data.bridges.add(bd);
        }
        for (Vehicle vehicle : level.getVehicles()) {
            data.vehicles.add(toData(vehicle));
        }
        return data;
    }

    private static SaveData.CityData toData(City city) {
        SaveData.CityData cd = new SaveData.CityData();
        for (Map.Entry<Position, LevelItem> entry : city.getBlueprint().entrySet()) {
            SaveData.TileData td = new SaveData.TileData();
            td.pos = entry.getKey();
            td.item = entry.getValue();
            cd.blueprint.add(td);
        }
        for (Map.Entry<Position, Integer> entry : city.getBuildingTypes().entrySet()) {
            SaveData.BuildingData bd = new SaveData.BuildingData();
            bd.pos = entry.getKey();
            bd.type = entry.getValue();
            cd.buildings.add(bd);
        }
        cd.passengerStock = city.getStock();
        cd.deliveredGoods = new HashMap<>(city.getRequiredCargos());
        return cd;
    }

    private static SaveData.IndustryData toData(com.team1.mini_transport_tycoon.model.Industry industry) {
        SaveData.IndustryData indData = new SaveData.IndustryData();
        indData.positions.addAll(industry.getPositions());
        indData.name = industry.getName();
        indData.rawMaterial = industry.getRawMaterial();
        indData.producedCargo = industry.getProducedCargo();
        indData.stock = industry.getStock();
        indData.passengers = industry.getDelivered(com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo.PASSENGER);
        indData.raw = industry.getDelivered(industry.getRawMaterial());
        return indData;
    }

    private static SaveData.ForestData toData(Forest forest) {
        SaveData.ForestData fd = new SaveData.ForestData();
        for (Map.Entry<Position, Forest.ForestField> entry : forest.getForestFields().entrySet()) {
            SaveData.ForestFieldData ffd = new SaveData.ForestFieldData();
            ffd.pos = entry.getKey();
            ffd.trees = entry.getValue().getTrees();
            fd.fields.add(ffd);
        }
        return fd;
    }

    private static SaveData.GarageData toData(Garage garage) {
        SaveData.GarageData gd = new SaveData.GarageData();
        gd.pos = garage.getPosition();
        gd.name = garage.name;
        for (Map.Entry<Vehicle, Integer> entry : garage.getRepairProgress().entrySet()) {
            SaveData.RepairData rd = new SaveData.RepairData();
            rd.vehicleId = entry.getKey().id;
            rd.ticks = entry.getValue();
            gd.repairs.add(rd);
        }
        return gd;
    }

    private static SaveData.VehicleData toData(Vehicle vehicle) {
        SaveData.VehicleData vd = new SaveData.VehicleData();
        vd.id = vehicle.id;
        vd.type = vehicle.type;
        vd.pos = vehicle.getPosition();
        vd.lastPos = vehicle.lastPos;
        vd.direction = vehicle.direction;
        vd.stopped = vehicle.stopped;
        vd.underMaintenance = vehicle.getUnderMaintenance();
        vd.itinerary.addAll(vehicle.itinerary);
        vd.currentItineraryIndex = vehicle.currentItineraryIndex;
        if (vehicle.currentPath != null) vd.currentPath.addAll(vehicle.currentPath);
        vd.mileage = vehicle.getMileage();
        vd.cargo = vehicle.getCargobay().getCargos();
        return vd;
    }

    // ---------- Mentés -> modell ----------

    private static LoadedGame fromData(SaveData data) throws IOException {
        if (data.map.size() != data.rows) {
            throw new IOException("A térkép mérete nem egyezik a mentésben");
        }
        GameMap map = new GameMap(data.rows, data.cols);
        for (int y = 0; y < data.rows; y++) {
            String row = data.map.get(y);
            for (int x = 0; x < data.cols; x++) {
                map.setLevelItemAt(y, x, levelItemOf(row.charAt(x)));
            }
        }

        Map<Integer, Vehicle> vehiclesById = new HashMap<>();
        List<Vehicle> vehicles = new ArrayList<>();
        for (SaveData.VehicleData vd : data.vehicles) {
            Vehicle v = fromData(vd);
            vehiclesById.put(v.id, v);
            vehicles.add(v);
        }

        List<ChangingObject> changingObjects = new ArrayList<>();
        for (SaveData.CityData cd : data.cities) {
            Map<Position, LevelItem> blueprint = new HashMap<>();
            for (SaveData.TileData td : cd.blueprint) blueprint.put(td.pos, td.item);
            Map<Position, Integer> buildings = new HashMap<>();
            for (SaveData.BuildingData bd : cd.buildings) buildings.put(bd.pos, bd.type);
            City city = new City(map, blueprint, buildings);
            if (cd.passengerStock != null) {
                city.restoreState(cd.passengerStock, cd.deliveredGoods != null ? cd.deliveredGoods : Map.of());
            }
            changingObjects.add(city);
        }
        if (data.industries != null) {
            for (SaveData.IndustryData indData : data.industries) {
                com.team1.mini_transport_tycoon.model.Industry industry = new com.team1.mini_transport_tycoon.model.Industry(
                        indData.positions, indData.name, indData.rawMaterial, indData.producedCargo
                );
                industry.restoreState(indData.stock, indData.passengers, indData.raw);
                changingObjects.add(industry);
            }
        }
        for (SaveData.ForestData fd : data.forests) {
            Map<Position, int[][]> fields = new HashMap<>();
            for (SaveData.ForestFieldData ffd : fd.fields) fields.put(ffd.pos, ffd.trees);
            changingObjects.add(new Forest(map, fields));
        }
        for (SaveData.GarageData gd : data.garages) {
            Garage garage = new Garage(gd.pos, gd.name);
            for (SaveData.RepairData rd : gd.repairs) {
                Vehicle v = vehiclesById.get(rd.vehicleId);
                if (v != null) garage.restoreRepair(v, rd.ticks);
            }
            changingObjects.add(garage);
        }

        List<Station> stations = new ArrayList<>();
        for (SaveData.StationData sd : data.stations) {
            stations.add(new Station(sd.pos, sd.name));
        }
        List<Bridge> bridges = new ArrayList<>();
        for (SaveData.BridgeData bd : data.bridges) {
            Bridge bridge = new Bridge(bd.start, bd.length, bd.horizontal);
            for (Position p : bd.water) bridge.addWaterPosition(p);
            bridges.add(bridge);
        }

        Budget budget = new Budget(data.balance);
        GameLevel level = new GameLevel(map, budget, changingObjects, stations, bridges, vehicles);
        return new LoadedGame(level, budget, data.elapsedMillis);
    }

    private static Vehicle fromData(SaveData.VehicleData vd) {
        Vehicle v = new Vehicle(vd.id, vd.pos, vd.type);
        v.lastPos = vd.lastPos;
        v.direction = vd.direction;
        v.stopped = vd.stopped;
        v.setUnderMaintenance(vd.underMaintenance);
        v.itinerary = new ArrayList<>(vd.itinerary);
        v.currentItineraryIndex = vd.currentItineraryIndex;
        v.currentPath = new ArrayList<>(vd.currentPath);
        v.setMileage(vd.mileage);
        if (vd.cargo != null) v.getCargobay().restore(vd.cargo);
        return v;
    }

    private static LevelItem levelItemOf(char representation) {
        for (LevelItem item : LevelItem.values()) {
            if (item.representation == representation) return item;
        }
        throw new IllegalArgumentException("Ismeretlen mezőtípus a mentésben: '" + representation + "'");
    }
}
