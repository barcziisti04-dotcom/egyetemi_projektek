package com.team1.mini_transport_tycoon.persistence;

import com.team1.mini_transport_tycoon.model.LevelItem;
import com.team1.mini_transport_tycoon.model.Position;
import com.team1.mini_transport_tycoon.model.vehicle.Cargobay;
import com.team1.mini_transport_tycoon.model.vehicle.Direction;
import com.team1.mini_transport_tycoon.model.vehicle.VehicleType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// A mentésfájl (JSON) szerkezete. A Gson ezeket a mezőket írja ki és olvassa vissza.
class SaveData {
    static final int CURRENT_VERSION = 1;

    int version;
    int balance;
    int elapsedMillis;
    int rows;
    int cols;
    List<String> map = new ArrayList<>(); // soronként a mezők LevelItem.representation karakterei
    List<CityData> cities = new ArrayList<>();
    List<IndustryData> industries = new ArrayList<>();
    List<ForestData> forests = new ArrayList<>();
    List<GarageData> garages = new ArrayList<>();
    List<StationData> stations = new ArrayList<>();
    List<BridgeData> bridges = new ArrayList<>();
    List<VehicleData> vehicles = new ArrayList<>();

    static class TileData {
        Position pos;
        LevelItem item;
    }

    static class BuildingData {
        Position pos;
        int type;
    }

    static class CityData {
        List<TileData> blueprint = new ArrayList<>();
        List<BuildingData> buildings = new ArrayList<>();
        Integer passengerStock;
        Map<Cargobay.Cargo, Integer> deliveredGoods;
    }

    static class IndustryData {
        List<Position> positions = new ArrayList<>();
        String name;
        Cargobay.Cargo rawMaterial;
        Cargobay.Cargo producedCargo;
        int stock;
        int passengers;
        int raw;
    }

    static class ForestFieldData {
        Position pos;
        int[][] trees;
    }

    static class ForestData {
        List<ForestFieldData> fields = new ArrayList<>();
    }

    static class RepairData {
        int vehicleId;
        int ticks;
    }

    static class GarageData {
        Position pos;
        String name;
        List<RepairData> repairs = new ArrayList<>();
    }

    static class StationData {
        Position pos;
        String name;
    }

    static class BridgeData {
        Position start;
        int length;
        boolean horizontal;
        List<Position> water = new ArrayList<>();
    }

    static class VehicleData {
        int id;
        VehicleType type;
        Position pos;
        Position lastPos;
        Direction direction;
        boolean stopped;
        boolean underMaintenance;
        List<Position> itinerary = new ArrayList<>();
        int currentItineraryIndex;
        List<Position> currentPath = new ArrayList<>();
        long mileage;
        Map<Cargobay.Cargo, Integer> cargo;
    }
}
