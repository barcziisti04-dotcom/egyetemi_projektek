package com.team1.mini_transport_tycoon.model.vehicle;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CargobayTest {

    @Test
    public void testPassengerLoadingWithValidation() {
        Cargobay bay = new Cargobay(2, cargo -> cargo == Cargo.PASSENGER);
        List<Cargo> depot = List.of(Cargo.PASSENGER, Cargo.IRON, Cargo.PASSENGER, Cargo.PASSENGER);

        bay.load(depot);
        Map<Cargo, Integer> currentCargo = bay.getCargos();

        assertTrue(currentCargo.containsKey(Cargo.PASSENGER), "Tartalmaznia kell utast.");
        assertFalse(currentCargo.containsKey(Cargo.IRON), "A vas nem kerülhetett be (validátor hiba).");
        assertEquals(2, currentCargo.get(Cargo.PASSENGER), "Pontosan 2 utas férhetett be (kapacitás korlát).");
    }

    @Test
    public void testUnloading() {
        Cargobay bay = new Cargobay(10, cargo -> cargo != Cargo.PASSENGER);
        bay.load(List.of(Cargo.WOOD, Cargo.WOOD, Cargo.WOOD)); // 3 fát berakunk

        List<Cargo> unloaded = bay.unload(Cargo.WOOD, 2);

        assertEquals(2, unloaded.size(), "Pontosan 2 fát kellett kirakni.");
        assertEquals(Cargo.WOOD, unloaded.get(0), "A kirakott áru fa kell legyen.");
        assertEquals(1, bay.getCargos().get(Cargo.WOOD), "1 fának kellett a raktérben maradnia.");
    }

    @Test
    public void testRestoreWithEmptyMap() {
        Cargobay bay = new Cargobay(2, cargo -> cargo == Cargo.WOOD);
        bay.load(List.of(Cargo.WOOD, Cargo.WOOD));
        bay.restore(new HashMap<Cargo, Integer>());
        assertEquals(0, bay.getCargos().size(), "A raktérnek üresnek kell lennie, ha üres mentett állást állítunk vissza.");
    }
    @Test
    public void testRestoreWithPassengers() {
        Cargobay bay = new Cargobay(10, cargo -> cargo != Cargo.PASSENGER);
        HashMap<Cargo, Integer> passengers = new HashMap<>();
        passengers.put(Cargo.PASSENGER, 2);
        bay.restore(passengers);
        assertEquals(1, bay.getCargos().size(), "A raktérnek egy fajta rakományt kell tartalmaznia, ha csak utasokat próbálunk visszaállítani.");
        assertEquals(2, bay.getCargos().get(Cargo.PASSENGER), "A raktérnek 2 utast kell tartalmaznia a visszaállítás után.");
    }
}