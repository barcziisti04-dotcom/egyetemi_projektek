package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.model.vehicle.Direction;
import com.team1.mini_transport_tycoon.model.vehicle.Vehicle;
import com.team1.mini_transport_tycoon.model.vehicle.VehicleType;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class VehicleSpriteManager {
    
    private final Map<Direction, BufferedImage> yellowCache = new HashMap<>();
    private final Map<Direction, BufferedImage> purpleCache = new HashMap<>();
    private final Map<Direction, BufferedImage> blueCache = new HashMap<>();
    private final Map<Direction, BufferedImage> greenCache = new HashMap<>();
    private final Map<Direction, BufferedImage> whiteCache = new HashMap<>();

    public VehicleSpriteManager() {
        try {
            BufferedImage yellowSprite = (BufferedImage) ResourceLoader.loadImage("Isometric_vehicles2/yellow.png");
            yellowCache.put(Direction.LEFT, yellowSprite.getSubimage(64*2, 0, 64, 64));
            yellowCache.put(Direction.UP, yellowSprite.getSubimage(64*6, 0, 64, 64));
            yellowCache.put(Direction.RIGHT, yellowSprite.getSubimage(64*10, 0, 64, 64));
            yellowCache.put(Direction.DOWN, yellowSprite.getSubimage(64*14, 0, 64, 64));
            
            BufferedImage fullPurple = (BufferedImage) ResourceLoader.loadImage("Isometric_vehicles2/purple.png");
            purpleCache.put(Direction.LEFT, fullPurple.getSubimage(64*2, 0, 64, 64));
            purpleCache.put(Direction.UP, fullPurple.getSubimage(64*6, 0, 64, 64));
            purpleCache.put(Direction.RIGHT, fullPurple.getSubimage(64*10, 0, 64, 64));
            purpleCache.put(Direction.DOWN, fullPurple.getSubimage(64*14, 0, 64, 64));

            BufferedImage fullBlue = (BufferedImage) ResourceLoader.loadImage("Isometric_vehicles2/light_blue.png");
            blueCache.put(Direction.LEFT, fullBlue.getSubimage(64*2, 64 * 8, 64, 64));
            blueCache.put(Direction.UP, fullBlue.getSubimage(64*6, 64 * 8, 64, 64));
            blueCache.put(Direction.RIGHT, fullBlue.getSubimage(64*10, 64 * 8, 64, 64));
            blueCache.put(Direction.DOWN, fullBlue.getSubimage(64*14, 64 * 8, 64, 64));

            BufferedImage fullGreen = (BufferedImage) ResourceLoader.loadImage("Isometric_vehicles2/green.png");
            greenCache.put(Direction.LEFT, fullGreen.getSubimage(64*2, 64*10, 64, 64));
            greenCache.put(Direction.UP, fullGreen.getSubimage(64*6, 64*10, 64, 64));
            greenCache.put(Direction.RIGHT, fullGreen.getSubimage(64*10, 64*10, 64, 64));
            greenCache.put(Direction.DOWN, fullGreen.getSubimage(64*14, 64*10, 64, 64));

            BufferedImage fullWhite = (BufferedImage) ResourceLoader.loadImage("Isometric_vehicles2/white.png");
            whiteCache.put(Direction.LEFT, fullWhite.getSubimage(64*2, 64*9, 64, 64));
            whiteCache.put(Direction.UP, fullWhite.getSubimage(64*6, 64*9, 64, 64));
            whiteCache.put(Direction.RIGHT, fullWhite.getSubimage(64*10, 64*9, 64, 64));
            whiteCache.put(Direction.DOWN, fullWhite.getSubimage(64*14, 64*9, 64, 64));

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public Image getVehicleImage(Vehicle v, boolean isSelected) {
        return getVehicleImage(v, v.direction, isSelected);
    }

    public Image getVehicleImage(Vehicle v, Direction direction, boolean isSelected) {
        Direction resolved = direction != null ? direction : Direction.RIGHT;
        switch (v.type) {
            case TAXI:
                return yellowCache.get(resolved);
            case BUS:
                return blueCache.get(resolved);
            case VAN:
                return greenCache.get(resolved);
            case TRUCK:
                return whiteCache.get(resolved);
            default:
                return purpleCache.get(resolved);
        }
    }
}
