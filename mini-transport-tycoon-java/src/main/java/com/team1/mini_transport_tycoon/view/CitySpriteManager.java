package com.team1.mini_transport_tycoon.view;

import java.awt.Image;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class CitySpriteManager {
    private final Map<Integer, Image> buildingImages = new HashMap<>();

    public CitySpriteManager() {
        try {
            buildingImages.put(1, ResourceLoader.loadImage("building/building-skyscraper-a.png"));
            buildingImages.put(2, ResourceLoader.loadImage("building/building-skyscraper-b.png"));
            buildingImages.put(3, ResourceLoader.loadImage("building/building-skyscraper-c.png"));
            buildingImages.put(4, ResourceLoader.loadImage("building/building-skyscraper-d.png"));
            buildingImages.put(5, ResourceLoader.loadImage("building/building-l.png"));
            buildingImages.put(6, ResourceLoader.loadImage("building/building-m.png"));
            buildingImages.put(7, ResourceLoader.loadImage("building/building-n.png"));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public Image getBuildingImage(int type) {
        return buildingImages.get(type);
    }
}
