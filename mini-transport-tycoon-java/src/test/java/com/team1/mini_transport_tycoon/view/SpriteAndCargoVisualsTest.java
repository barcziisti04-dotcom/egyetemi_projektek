package com.team1.mini_transport_tycoon.view;

import com.team1.mini_transport_tycoon.model.Budget;
import com.team1.mini_transport_tycoon.model.Game;
import com.team1.mini_transport_tycoon.model.GameLevel;
import com.team1.mini_transport_tycoon.model.GameMap;
import com.team1.mini_transport_tycoon.model.Garage;
import com.team1.mini_transport_tycoon.model.Industry;
import com.team1.mini_transport_tycoon.model.LevelItem;
import com.team1.mini_transport_tycoon.model.Position;
import com.team1.mini_transport_tycoon.model.vehicle.Cargobay.Cargo;
import com.team1.mini_transport_tycoon.persistence.Database;
import org.junit.jupiter.api.Test;

import javax.swing.Icon;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class SpriteAndCargoVisualsTest {

    @Test
    void testIndustrySpriteManagerLoadsDistinctSpritesForAllRecipes() {
        IndustrySpriteManager manager = new IndustrySpriteManager();
        Set<Image> uniqueImages = new HashSet<>();
        for (Industry.IndustryRecipe recipe : Industry.RECIPES) {
            Image img = manager.getIndustryImage(recipe.producedCargo());
            assertNotNull(img, "Hiányzó ipari kép ehhez: " + recipe.name());
            uniqueImages.add(img);
        }
        assertEquals(Industry.RECIPES.size(), uniqueImages.size(),
                "Minden ipartípusnak egyedi képet kell kapnia");
    }

    @Test
    void testGarageSpriteHasTransparentCorners() throws IOException {
        Image loaded = ResourceLoader.loadImage("garage.png");
        assertNotNull(loaded);
        assertInstanceOf(BufferedImage.class, loaded);
        BufferedImage img = (BufferedImage) loaded;
        int w = img.getWidth();
        int h = img.getHeight();
        assertTrue(w > 0 && h > 0);
        assertEquals(0, (img.getRGB(0, 0) >>> 24) & 0xFF);
        assertEquals(0, (img.getRGB(w - 1, 0) >>> 24) & 0xFF);
        assertEquals(0, (img.getRGB(0, h - 1) >>> 24) & 0xFF);
        assertEquals(0, (img.getRGB(w - 1, h - 1) >>> 24) & 0xFF);
    }

    @Test
    void testCargoVisualsCreateIconForAllCargosHeadless() {
        for (Cargo cargo : Cargo.values()) {
            Icon icon = CargoVisuals.createIcon(cargo, 16);
            assertNotNull(icon, "Hiányzó ikon: " + cargo);
            assertEquals(16, icon.getIconWidth());
            assertEquals(16, icon.getIconHeight());
            assertFalse(CargoVisuals.getDisplayName(cargo).isBlank());
            assertFalse(CargoVisuals.getConsumerDisplayName(cargo).isBlank());
        }
    }

    @Test
    void testTallStructurePixelHitTestingTopToBottom() throws IOException {
        Database db = new Database("jdbc:sqlite::memory:");
        Game game = new Game(db);
        GameMap map = new GameMap(10, 10);

        List<Position> indPos = List.of(
                new Position(2, 3), new Position(3, 3),
                new Position(2, 4), new Position(3, 4)
        );
        for (Position p : indPos) {
            map.setLevelItemAt(p, LevelItem.INDUSTRY);
        }
        Industry ind = new Industry(indPos, "Acélmű", Cargo.IRON, Cargo.STEEL);

        Position garagePos = new Position(2, 5);
        map.setLevelItemAt(garagePos, LevelItem.GARAGE);
        Garage garage = new Garage(garagePos, "Garázs #1");

        GameLevel level = new GameLevel(map, new Budget(1000), List.of(ind, garage), List.of(), List.of(), List.of());
        game.gameLevel = level;
        try {
            Board board = new Board(game);
            board.setScale(1.0);
            BufferedImage canvas = new BufferedImage(320, 320, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();
            board.paint(g);
            g.dispose();

            // A magasabb gyár tetőterülete (3. sor felett, a kéményen át y=88, x=87) az üzemet találja el
            Optional<Object> roofHit = board.getStructureAtPixel(87, 3 * 32 - 8);
            assertTrue(roofHit.isPresent());
            assertSame(ind, roofHit.get());

            // A kémény melletti átlátszó égbolt (x=98, y=88) viszont ne találja el a gyárat
            assertTrue(board.getStructureAtPixel(98, 3 * 32 - 8).isEmpty());

            // A garázs (5. sor) az előtérben van, így átfedésnél a garázs nyer az üzem előtt
            Optional<Object> frontHit = board.getStructureAtPixel(2 * 32 + 16, 5 * 32 - 6);
            assertTrue(frontHit.isPresent());
            assertSame(garage, frontHit.get());
        } finally {
            level.dispose();
            db.close();
        }
    }
}
