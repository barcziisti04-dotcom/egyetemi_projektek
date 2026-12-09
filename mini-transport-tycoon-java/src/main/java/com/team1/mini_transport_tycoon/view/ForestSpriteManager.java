package com.team1.mini_transport_tycoon.view;

import java.awt.Image;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class ForestSpriteManager {
    private final Map<Integer, Image> treeImages = new HashMap<>();

    public ForestSpriteManager() {
        try {
            treeImages.put(1, ResourceLoader.loadImage("tree/16-hjm_tree_200317_8c.png"));
            treeImages.put(2, ResourceLoader.loadImage("tree/2004-hjm_tree_200317_39a.png"));
            treeImages.put(3, ResourceLoader.loadImage("tree/22-hjm_tree_200317_3b.png"));
            treeImages.put(4, ResourceLoader.loadImage("tree/24-hjm_tree_200317_4b.png"));
            treeImages.put(5, ResourceLoader.loadImage("tree/27-hjm_tree_200317_6a.png"));
            treeImages.put(6, ResourceLoader.loadImage("tree/42-hjm_tree_200317_13b.png"));
            treeImages.put(7, ResourceLoader.loadImage("tree/64-hjm_tree_200317_24b.png"));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public Image getTreeImage(int type) {
        return treeImages.get(type);
    }
}
