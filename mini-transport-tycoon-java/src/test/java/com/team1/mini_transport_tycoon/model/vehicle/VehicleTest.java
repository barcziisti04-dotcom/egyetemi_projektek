package com.team1.mini_transport_tycoon.model.vehicle;

import com.team1.mini_transport_tycoon.model.Position;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


public class VehicleTest {
    @Test
    public void testVehicleCreation() {
        Vehicle vehicle = new Vehicle(new Position(1, 1));
        assertEquals(1, vehicle.getPosition().x);
        assertEquals(1, vehicle.getPosition().y);
        assertEquals(VehicleType.TAXI, vehicle.getType(), "Vehicle initialize to Taxi by default.");
    }
    @Test
    public void testVehicleCreationWithType(){
        Vehicle vehicle = new Vehicle(new Position(1, 1), VehicleType.BUS);
        assertEquals(VehicleType.BUS, vehicle.getType());
    }
    @Test
    public void testUpdatePosition(){
        Vehicle vehicle = new Vehicle(new Position(1, 1));
        for (int i = 0; i < 10; i++) {
            vehicle.updatePosition(new Position(vehicle.getPosition().x + 1, vehicle.getPosition().y));
        }
        assertEquals(11, vehicle.getPosition().x);
        assertEquals(10, vehicle.getMileage());
        assertEquals(Direction.RIGHT, vehicle.direction);
    }

    @Test
    public void testReturnConsumption() {
        Vehicle vehicle = new Vehicle(new Position(0, 0), VehicleType.BUS);
        for (int i = 0; i < 99; i++) {
            vehicle.updatePosition(new Position(vehicle.getPosition().x + 1, vehicle.getPosition().y));
        }
        assertEquals(99, vehicle.getMileage());
        assertEquals(0, vehicle.returnConsumption());
        vehicle.updatePosition(new Position(vehicle.getPosition().x + 1, vehicle.getPosition().y));
        assertEquals(VehicleType.BUS.consumption, vehicle.returnConsumption());
    }
    @Test
    public void getMoveProgressTest() {
        Vehicle vehicle = new Vehicle(new Position(0, 0), VehicleType.BUS);
        assertEquals(0.0, vehicle.getMoveProgress());
        vehicle.canMoveThisTick();
        assertTrue(vehicle.getMoveProgress() > 0.0);
    }
}
