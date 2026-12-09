package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.model.Industry;
import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;

import java.awt.Image;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

public class IndustrySpriteManager {
    private final Map<Cargo, Image> industryImages = new EnumMap<>(Cargo.class);
    private Image fallbackImage;

    public IndustrySpriteManager() {
        loadSprite(Cargo.IRON, "industry/iron_mine.png");
        loadSprite(Cargo.WOOD, "industry/sawmill.png");
        loadSprite(Cargo.STEEL, "industry/steel_mill.png");
        loadSprite(Cargo.PAPER, "industry/paper_mill.png");
        loadSprite(Cargo.TOOLS, "industry/machine_factory.png");
        try {
            fallbackImage = ResourceLoader.loadImage("industry.png");
        } catch (IOException e) {
            fallbackImage = null;
        }
    }

    private void loadSprite(Cargo cargo, String resourcePath) {
        try {
            industryImages.put(cargo, ResourceLoader.loadImage(resourcePath));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public Image getIndustryImage(Industry industry) {
        if (industry == null) {
            return fallbackImage;
        }
        return getIndustryImage(industry.getProducedCargo());
    }

    public Image getIndustryImage(Cargo producedCargo) {
        if (producedCargo == null) {
            return fallbackImage;
        }
        Image img = industryImages.get(producedCargo);
        return img != null ? img : fallbackImage;
    }
}
