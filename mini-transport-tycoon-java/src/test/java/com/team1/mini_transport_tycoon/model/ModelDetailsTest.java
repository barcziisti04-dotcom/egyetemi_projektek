package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;
import com.team1.mini_transport_tycoon.model.vehicle.Direction;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;
import com.team1.mini_transport_tycoon.model.vehicle.VehicleType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

// Híd, irány, járműtípus, garázs, üzem és város kisebb, eddig teszteletlen részletei
public class ModelDetailsTest {

    // ---------- Híd ----------

    @Test
    void testBridgeCostsAndValidation() {
        assertEquals(Bridge.SHORT_COST, Bridge.getCost(Bridge.SHORT_LENGTH));
        assertEquals(Bridge.MIDDLE_COST, Bridge.getCost(Bridge.MIDDLE_LENGTH));
        assertEquals(Bridge.LONG_COST, Bridge.getCost(Bridge.LONG_LENGTH));
        assertEquals(Bridge.MIDDLE_COST, new Bridge(new Position(0, 0), Bridge.MIDDLE_LENGTH, true).getCost());
        assertThrows(IllegalArgumentException.class, () -> Bridge.getCost(2));
        assertThrows(IllegalArgumentException.class, () -> new Bridge(new Position(0, 0), 4, true));
        assertThrows(IllegalArgumentException.class, () -> new Bridge(null, Bridge.SHORT_LENGTH, true));
    }

    @Test
    void testBridgePositionsAndWater() {
        Bridge vertical = new Bridge(new Position(2, 1), Bridge.MIDDLE_LENGTH, false);
        assertEquals(new Position(2, 1), vertical.getStartPosition());
        assertEquals(new Position(2, 3), vertical.getEndPosition());
        assertEquals(List.of(new Position(2, 1), new Position(2, 2), new Position(2, 3)), vertical.getPositions());

        vertical.addWaterPosition(new Position(2, 2));
        vertical.addWaterPosition(new Position(5, 5)); // nem a híd része: figyelmen kívül marad
        assertEquals(Set.of(new Position(2, 2)), vertical.getWaterPositions());
        assertThrows(UnsupportedOperationException.class, () -> vertical.getWaterPositions().clear());
    }

    @Test
    void testBridgeConnectionsHorizontal() {
        Bridge bridge = new Bridge(new Position(2, 2), Bridge.MIDDLE_LENGTH, true); // (2,2)-(4,2)
        assertTrue(bridge.canConnect(new Position(0, 0), new Position(1, 0)), "A hídtól független lépés szabad");
        assertTrue(bridge.canConnect(new Position(2, 2), new Position(3, 2)), "A hídon végig lehet haladni");
        assertTrue(bridge.canConnect(new Position(1, 2), new Position(2, 2)), "Felhajtás az elején");
        assertTrue(bridge.canConnect(new Position(4, 2), new Position(5, 2)), "Lehajtás a végén");
        assertFalse(bridge.canConnect(new Position(3, 1), new Position(3, 2)), "Oldalról nem lehet felhajtani");
        assertFalse(bridge.canConnect(new Position(2, 2), new Position(4, 2)), "Csak szomszédos mezőre lehet lépni");
    }

    @Test
    void testBridgeConnectionsVertical() {
        Bridge bridge = new Bridge(new Position(2, 2), Bridge.MIDDLE_LENGTH, false); // (2,2)-(2,4)
        assertTrue(bridge.canConnect(new Position(2, 1), new Position(2, 2)), "Felhajtás felülről");
        assertTrue(bridge.canConnect(new Position(2, 4), new Position(2, 5)), "Lehajtás alul");
        assertTrue(bridge.canConnect(new Position(2, 3), new Position(2, 2)));
        assertFalse(bridge.canConnect(new Position(1, 3), new Position(2, 3)), "Oldalról nem lehet felhajtani");
        assertFalse(bridge.canConnect(new Position(2, 2), new Position(3, 2)), "Az elejéről oldalra nem lehet lehajtani");
    }

    // ---------- Irány, járműtípus ----------

    @Test
    void testDirectionFromDelta() {
        assertEquals(Direction.UP, Direction.getDirection(0, -1));
        assertEquals(Direction.DOWN, Direction.getDirection(0, 1));
        assertEquals(Direction.LEFT, Direction.getDirection(-1, 0));
        assertEquals(Direction.RIGHT, Direction.getDirection(1, 0));
        assertNull(Direction.getDirection(1, 1), "Átlós lépésnek nincs iránya");
        assertNull(Direction.getDirection(0, 0));
    }

    @Test
    void testVehicleTypeCategories() {
        assertTrue(VehicleType.TAXI.isPassenger());
        assertTrue(VehicleType.BUS.isPassenger());
        assertFalse(VehicleType.VAN.isPassenger());
        assertFalse(VehicleType.TRUCK.isPassenger());
        assertTrue(VehicleType.TRUCK.validator.apply(Cargo.STEEL));
        assertFalse(VehicleType.TRUCK.validator.apply(Cargo.PASSENGER));
        assertFalse(VehicleType.BUS.validator.apply(Cargo.WOOD));
        for (VehicleType t : VehicleType.values()) {
            assertEquals(t.price * 2 / 100, t.getDailyUpkeep());
        }
    }

    // ---------- Garázs ----------

    @Test
    void testRestoredRepairFinishesAfterRemainingTicks() {
        Garage garage = new Garage(new Position(0, 0), "Garázs");
        Vehicle v = new Vehicle(new Position(0, 0), VehicleType.VAN);
        v.setUnderMaintenance(true);
        v.stopped = true;

        garage.restoreRepair(v, 48); // betöltés után 2 tick van hátra (50-ből)
        assertEquals(Map.of(v, 48), garage.getRepairProgress());
        garage.update();
        assertTrue(v.getUnderMaintenance());
        garage.update();
        assertFalse(v.getUnderMaintenance(), "A javítás végén a jármű újra forgalomba áll");
        assertFalse(v.stopped);
        assertTrue(garage.getRepairProgress().isEmpty());
    }

    // ---------- Termelő alapértelmezések ----------

    @Test
    void testProducerDefaultRates() {
        Producer producer = new Producer() {
            public Cargo getProducedCargo() { return Cargo.WOOD; }
            public int getStock() { return 0; }
            public int getMaxStock() { return 0; }
            public void produce(int amount) { }
            public int takeCargo(int maxAmount) { return 0; }
        };
        assertEquals(0.0, producer.getProductionRate());
        assertEquals(0.0, producer.getMaxProductionRate());
    }

    // ---------- Üzem ----------

    @Test
    void testIndustryFromRandomRecipe() {
        Industry industry = new Industry(List.of(new Position(1, 1)), new Random(42));
        assertTrue(Industry.RECIPES.stream().anyMatch(r -> r.name().equals(industry.getName())));
        assertTrue(industry.acceptsCargo(industry.getRawMaterial()));
        assertTrue(industry.acceptsCargo(Cargo.PASSENGER));
        assertNotNull(new Industry(List.of(new Position(2, 2))).getName());
    }

    @Test
    void testIndustryDescriptions() {
        assertEquals("Acélmű: acélt állít elő, ehhez munkásokra és vasércre van szükség.",
                new Industry(List.of(new Position(0, 0)), "Acélmű", Cargo.IRON, Cargo.STEEL).getDescription());
        assertEquals("Papírgyár: papírt állít elő, ehhez munkásokra és faanyagra van szükség.",
                new Industry(List.of(new Position(0, 0)), "Papírgyár", Cargo.WOOD, Cargo.PAPER).getDescription());
        assertEquals("Gépgyár: szerszámokat állít elő, ehhez munkásokra és acélra van szükség.",
                new Industry(List.of(new Position(0, 0)), "Gépgyár", Cargo.STEEL, Cargo.TOOLS).getDescription());
        assertEquals("Fűrésztelep: faanyagot állít elő, ehhez munkásokra és szerszámokra van szükség.",
                new Industry(List.of(new Position(0, 0)), "Fűrésztelep", Cargo.TOOLS, Cargo.WOOD).getDescription());
        assertEquals("Vasbánya: vasércet állít elő, ehhez munkásokra és szerszámokra van szükség.",
                new Industry(List.of(new Position(0, 0)), "Vasbánya", Cargo.TOOLS, Cargo.IRON).getDescription());
    }

    @Test
    void testIndustryProductionStatus() {
        Industry steel = new Industry(List.of(new Position(0, 0)), "Acélmű", Cargo.IRON, Cargo.STEEL);
        assertEquals("Aktív", steel.getProductionStatusText());
        assertTrue(steel.getProductionRate() > 0);
        assertEquals(steel.getMaxProductionRate(), steel.getProductionRate());

        steel.restoreState(0, 0, 0);
        assertEquals("Áll (nincs munkaerő és vasérc)", steel.getProductionStatusText());
        assertEquals(0.0, steel.getProductionRate());
        steel.restoreState(0, 0, 5);
        assertEquals("Áll (nincs munkaerő)", steel.getProductionStatusText());
        steel.restoreState(0, 5, 0);
        assertEquals("Áll (nincs vasérc)", steel.getProductionStatusText());
        steel.restoreState(steel.getMaxStock(), 5, 5);
        assertEquals("Áll (raktár megtelt)", steel.getProductionStatusText());
        assertFalse(steel.canProduce());

        Industry paper = new Industry(List.of(new Position(0, 0)), "Papírgyár", Cargo.WOOD, Cargo.PAPER);
        paper.restoreState(0, 5, 0);
        assertEquals("Áll (nincs faanyag)", paper.getProductionStatusText());
        Industry tools = new Industry(List.of(new Position(0, 0)), "Gépgyár", Cargo.STEEL, Cargo.TOOLS);
        tools.restoreState(0, 5, 0);
        assertEquals("Áll (nincs acél)", tools.getProductionStatusText());
        Industry mine = new Industry(List.of(new Position(0, 0)), "Vasbánya", Cargo.TOOLS, Cargo.IRON);
        mine.restoreState(0, 5, 0);
        assertEquals("Áll (nincs szerszám)", mine.getProductionStatusText());
    }

    @Test
    void testIndustryRejectsUnneededCargo() {
        Industry steel = new Industry(List.of(new Position(0, 0)), "Acélmű", Cargo.IRON, Cargo.STEEL);
        assertFalse(steel.acceptsCargo(Cargo.WOOD));
        assertEquals(0, steel.getDemand(Cargo.WOOD));
        assertEquals(0, steel.deliverCargo(Cargo.WOOD, 10));
        assertThrows(UnsupportedOperationException.class, () -> steel.getRequiredCargos().clear());
        assertEquals(Industry.DEFAULT_INPUT_CAPACITY, steel.getMaxCapacity(Cargo.IRON));
    }

    // ---------- Város ----------

    @Test
    void testCityCapacitiesAndAcceptedCargo() {
        GameMap map = new GameMap(5, 5);
        Position p = new Position(2, 2);
        map.setLevelItemAt(p, LevelItem.CITY);
        City city = new City(map, Map.of(p, LevelItem.CITY), Map.of(p, 1));

        assertEquals(City.DEFAULT_PASSENGER_CAPACITY, city.getMaxStock());
        assertEquals(City.DEFAULT_PASSENGER_CAPACITY, city.getMaxCapacity(Cargo.PASSENGER));
        assertEquals(City.DEFAULT_GOODS_CAPACITY, city.getMaxCapacity(Cargo.TOOLS));
        for (Cargo goods : City.CONSUMED_GOODS) {
            assertTrue(city.acceptsCargo(goods));
        }
        assertFalse(city.acceptsCargo(Cargo.IRON), "A város nem fogad nyersanyagot");
        assertEquals(0, city.getDemand(Cargo.IRON));
        assertEquals(0, city.deliverCargo(Cargo.IRON, 5));

        int before = city.getStock();
        assertEquals(3, city.deliverCargo(Cargo.PASSENGER, 3), "Érkező utasok a város utasai közé kerülnek");
        assertEquals(before + 3, city.getDelivered(Cargo.PASSENGER));
        int paperDemand = city.getDemand(Cargo.PAPER);
        assertEquals(paperDemand, city.deliverCargo(Cargo.PAPER, 1000), "Legfeljebb a kapacitásig fogad");
        assertEquals(City.DEFAULT_GOODS_CAPACITY, city.getDelivered(Cargo.PAPER));
        assertEquals(0, city.getDemand(Cargo.PAPER));
    }
}
