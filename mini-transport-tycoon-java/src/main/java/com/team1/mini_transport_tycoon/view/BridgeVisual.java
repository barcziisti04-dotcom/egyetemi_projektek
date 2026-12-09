package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.model.Bridge;
import com.team1.mini_transport_tycoon.model.Position;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

public class BridgeVisual {

    private final Map<String, BufferedImage> builtCache = new HashMap<>();
    private final Map<String, BufferedImage> shadowCache = new HashMap<>();

    public Image getBridgeImage(Bridge bridge, int tileW, int tileH) {
        return getBridgeImage(bridge.getLength(), bridge.isHorizontal(), tileW, tileH, false);
    }

    public Image getShadowBridgeImage(int length, boolean horizontal, int tileW, int tileH) {
        return getBridgeImage(length, horizontal, tileW, tileH, true);
    }

    public Image getBridgeImage(int length, boolean horizontal, int tileW, int tileH, boolean isShadow) {
        String key = length + "_" + horizontal + "_" + tileW + "_" + tileH;
        Map<String, BufferedImage> cache = isShadow ? shadowCache : builtCache;
        return cache.computeIfAbsent(key, k -> renderBridgeSprite(length, horizontal, tileW, tileH, isShadow));
    }

    public void drawBridge(Graphics2D gr, Bridge bridge, int tileW, int tileH) {
        Position start = bridge.getStartPosition();
        Image img = getBridgeImage(bridge, tileW, tileH);
        gr.drawImage(img, start.x * tileW, start.y * tileH, null);
    }

    public void drawShadowBridge(Graphics2D gr, Position startPos, int length, boolean horizontal, int tileW, int tileH) {
        if (startPos == null) return;
        Image img = getShadowBridgeImage(length, horizontal, tileW, tileH);
        gr.drawImage(img, startPos.x * tileW, startPos.y * tileH, null);
    }

    private BufferedImage renderBridgeSprite(int length, boolean horizontal, int tileW, int tileH, boolean isShadow) {
        int width = horizontal ? length * tileW : tileW;
        int height = horizontal ? tileH : length * tileH;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gr = image.createGraphics();
        gr.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int rw = (tileW * 3) / 8;
        int lw = Math.max(1, tileW / 32);
        int borderThickness = Math.max(2, tileW / 10);
        int colW = Math.max(4, tileW / 5);
        int colH = Math.max(4, tileH / 5);

        Color deckColor = isShadow ? new Color(255, 255, 0, 110) : new Color(65, 65, 65);
        Color lineColor = new Color(240, 240, 240);
        Color borderColor = isShadow ? new Color(230, 185, 0, 190) : new Color(120, 85, 45);
        Color columnColor = isShadow ? new Color(230, 185, 0, 210) : new Color(180, 180, 185);

        // 1. Úttest és szegélyek kirajzolása mezőnként
        for (int i = 0; i < length; i++) {
            int drawX = horizontal ? i * tileW : 0;
            int drawY = horizontal ? 0 : i * tileH;
            int cx = drawX + tileW / 2;
            int cy = drawY + tileH / 2;

            gr.setColor(deckColor);
            if (horizontal) {
                gr.fillRect(drawX, cy - rw, tileW, rw * 2);
                if (!isShadow) {
                    gr.setColor(lineColor);
                    gr.fillRect(drawX, cy - lw, tileW / 4, lw * 2);
                    gr.fillRect(cx + tileW / 4, cy - lw, tileW / 4, lw * 2);
                }
                gr.setColor(borderColor);
                gr.fillRect(drawX, cy - rw - borderThickness, tileW, borderThickness);
                gr.fillRect(drawX, cy + rw, tileW, borderThickness);
            } else {
                gr.fillRect(cx - rw, drawY, rw * 2, tileH);
                if (!isShadow) {
                    gr.setColor(lineColor);
                    gr.fillRect(cx - lw, drawY, lw * 2, tileH / 4);
                    gr.fillRect(cx - lw, cy + tileH / 4, lw * 2, tileH / 4);
                }
                gr.setColor(borderColor);
                gr.fillRect(cx - rw - borderThickness, drawY, borderThickness, tileH);
                gr.fillRect(cx + rw, drawY, borderThickness, tileH);
            }
        }

        // 2. Kis oszlopok az út-mezők találkozásánál
        for (int i = 1; i < length; i++) {
            int drawX = horizontal ? i * tileW : 0;
            int drawY = horizontal ? 0 : i * tileH;
            int cx = drawX + tileW / 2;
            int cy = drawY + tileH / 2;

            if (horizontal) {
                int jointX = drawX - colW / 2;
                int topY = cy - rw - borderThickness - colH / 3;
                int botY = cy + rw + borderThickness - (2 * colH) / 3;
                gr.setColor(columnColor);
                gr.fillRect(jointX, topY, colW, colH);
                gr.fillRect(jointX, botY, colW, colH);
                if (!isShadow) {
                    gr.setColor(Color.DARK_GRAY);
                    gr.drawRect(jointX, topY, colW, colH);
                    gr.drawRect(jointX, botY, colW, colH);
                }
            } else {
                int jointY = drawY - colH / 2;
                int leftX = cx - rw - borderThickness - colW / 3;
                int rightX = cx + rw + borderThickness - (2 * colW) / 3;
                gr.setColor(columnColor);
                gr.fillRect(leftX, jointY, colW, colH);
                gr.fillRect(rightX, jointY, colW, colH);
                if (!isShadow) {
                    gr.setColor(Color.DARK_GRAY);
                    gr.drawRect(leftX, jointY, colW, colH);
                    gr.drawRect(rightX, jointY, colW, colH);
                }
            }
        }

        gr.dispose();
        return image;
    }
}
