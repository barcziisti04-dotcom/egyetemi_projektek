package com.team1.mini_transport_tycoon.model;

import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;
import com.team1.mini_transport_tycoon.timer.GameTimer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

public class IndustryTest {

    @Test
    void testIndustryCreationAndRecipe() {
        List<Position> posList = List.of(new Position(10, 10), new Position(11, 10));
        Industry industry = new Industry(posList, "Teszt Acélmű", Cargo.IRON, Cargo.STEEL);

        assertEquals("Teszt Acélmű", industry.getName());
        assertEquals(Cargo.STEEL, industry.getProducedCargo());
        assertEquals(Cargo.IRON, industry.getRawMaterial());
        assertEquals(5, industry.getStock());
        assertEquals(2, industry.getPositions().size());
    }

    @Test
    void testConsumerAcceptanceAndDelivery() {
        List<Position> posList = List.of(new Position(5, 5));
        Industry industry = new Industry(posList, "Papírgyár", Cargo.WOOD, Cargo.PAPER);

        assertTrue(industry.acceptsCargo(Cargo.PASSENGER));
        assertTrue(industry.acceptsCargo(Cargo.WOOD));
        assertFalse(industry.acceptsCargo(Cargo.IRON));

        int deliveredPass = industry.deliverCargo(Cargo.PASSENGER, 10);
        assertEquals(10, deliveredPass);
        assertEquals(15, industry.getDelivered(Cargo.PASSENGER)); // 5 kezdő + 10 szállított

        int deliveredWood = industry.deliverCargo(Cargo.WOOD, 5);
        assertEquals(5, deliveredWood);
        assertEquals(15, industry.getDelivered(Cargo.WOOD)); // 10 kezdő + 5 szállított

        assertEquals(0, industry.deliverCargo(Cargo.IRON, 10));
    }

    @Test
    void testProductionRequiresBothPassengerAndRaw() {
        List<Position> posList = List.of(new Position(5, 5));
        Industry industry = new Industry(posList, "Acélmű", Cargo.IRON, Cargo.STEEL);
        // Kiürítjük a kezdeti raktárakat a teszthez
        industry.restoreState(0, 0, 0);

        // Nincs munkaerő és nincs nyersanyag -> nem termel
        for (int i = 0; i < 50; i++) {
            industry.update();
        }
        assertEquals(0, industry.getStock());

        // Csak nyersanyag érkezik -> még nem termel munkaerő nélkül
        industry.deliverCargo(Cargo.IRON, 10);
        for (int i = 0; i < 50; i++) {
            industry.update();
        }
        assertEquals(0, industry.getStock());

        // Munkaerő is érkezik -> most már termelni fog az update során
        industry.deliverCargo(Cargo.PASSENGER, 10);
        for (int i = 0; i < 100; i++) {
            industry.update();
        }
        assertTrue(industry.getStock() > 0, "Termelésnek el kellett indulnia, miután van utas és alapanyag is");

        int taken = industry.takeCargo(2);
        assertTrue(taken > 0);
    }

    @Test
    void testRandomConstructor() {
        List<Position> posList = List.of(new Position(1, 1));
        Random rand = new Random(42);
        Industry ind1 = new Industry(posList, rand);

        assertNotNull(ind1.getName());
        assertNotNull(ind1.getProducedCargo());
        assertNotNull(ind1.getRawMaterial());
        assertTrue(ind1.acceptsCargo(Cargo.PASSENGER));
        assertTrue(ind1.acceptsCargo(ind1.getRawMaterial()));
    }

    @Test
    void testDescriptionsForAllRecipes() {
        List<Position> pos = List.of(new Position(1, 1));
        Industry sawmill = new Industry(pos, "Fűrésztelep", Cargo.TOOLS, Cargo.WOOD);
        assertEquals("Fűrésztelep: faanyagot állít elő, ehhez munkásokra és szerszámokra van szükség.",
                sawmill.getDescription());

        for (Industry.IndustryRecipe recipe : Industry.RECIPES) {
            Industry ind = new Industry(pos, recipe.name(), recipe.rawMaterial(), recipe.producedCargo());
            String desc = ind.getDescription();
            assertTrue(desc.startsWith(recipe.name() + ": "));
            assertTrue(desc.contains("munkásokra"));
            assertTrue(desc.endsWith("van szükség."));
        }
    }

    @Test
    void testProductionRateAndStatusStates() {
        List<Position> pos = List.of(new Position(2, 2));
        Industry ind = new Industry(pos, "Acélmű", Cargo.IRON, Cargo.STEEL);

        // Kezdeti készlet: 5 stock, 5 utas, 10 nyersanyag -> aktív
        assertTrue(ind.canProduce());
        double expectedRate = Industry.PRODUCTION_CHANCE_PER_TICK * GameTimer.TICKS_PER_SECOND;
        assertEquals(expectedRate, ind.getProductionRate(), 1e-6);
        assertEquals(expectedRate, ind.getMaxProductionRate(), 1e-6);
        assertEquals("Aktív", ind.getProductionStatusText());

        // Nincs munkaerő
        ind.restoreState(5, 0, 10);
        assertFalse(ind.canProduce());
        assertEquals(0.0, ind.getProductionRate(), 1e-6);
        assertEquals("Áll (nincs munkaerő)", ind.getProductionStatusText());

        // Nincs nyersanyag
        ind.restoreState(5, 5, 0);
        assertFalse(ind.canProduce());
        assertEquals(0.0, ind.getProductionRate(), 1e-6);
        assertEquals("Áll (nincs vasérc)", ind.getProductionStatusText());

        // Egyik sincs
        ind.restoreState(5, 0, 0);
        assertEquals(0.0, ind.getProductionRate(), 1e-6);
        assertEquals("Áll (nincs munkaerő és vasérc)", ind.getProductionStatusText());

        // Raktár megtelt
        ind.restoreState(Industry.DEFAULT_MAX_STOCK, 5, 10);
        assertFalse(ind.canProduce());
        assertEquals(0.0, ind.getProductionRate(), 1e-6);
        assertEquals("Áll (raktár megtelt)", ind.getProductionStatusText());
    }
}
