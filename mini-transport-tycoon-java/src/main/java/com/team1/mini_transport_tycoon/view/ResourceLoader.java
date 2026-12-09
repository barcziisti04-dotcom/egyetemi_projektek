package com.team1.mini_transport_tycoon.view;

import java.awt.Image;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import javax.imageio.ImageIO;

public class ResourceLoader {
    public static InputStream loadResource(String resName){
        String normalized = normalizePath(resName);
        return ResourceLoader.class.getClassLoader().getResourceAsStream(normalized);
    }
    
    public static Image loadImage(String resName) throws IOException{
        String normalized = normalizePath(resName);
        URL url = ResourceLoader.class.getClassLoader().getResource(normalized);
        if (url == null) {
            throw new IOException("Missing resource: " + normalized);
        }
        return ImageIO.read(url);
    }

    private static String normalizePath(String resName) {
        String normalized = resName.startsWith("/") ? resName.substring(1) : resName;
        if (normalized.startsWith("src/main/resources/")) {
            normalized = normalized.substring("src/main/resources/".length());
        }
        if (normalized.startsWith("res/")) {
            normalized = normalized.substring("res/".length());
        }
        return normalized;
    }
}
