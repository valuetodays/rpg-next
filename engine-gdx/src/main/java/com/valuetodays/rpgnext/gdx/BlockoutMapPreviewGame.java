package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.valuetodays.rpgnext.core.TilePosition;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Standalone visual preview for the five first-chapter Tiled blockout maps. */
public final class BlockoutMapPreviewGame extends ApplicationAdapter {
    private static final List<String> MAP_PATHS = List.of(
        "/maps/chapter-01/m01-qingxi-village.tmj",
        "/maps/chapter-01/m02-linxi-inn.tmj",
        "/maps/chapter-01/m03-pharmacy.tmj",
        "/maps/chapter-01/m04-east-bank.tmj",
        "/maps/chapter-01/m05-old-warehouse.tmj"
    );

    private static final Color COLLISION_TINT = new Color(0.8f, 0.12f, 0.08f, 0.42f);
    private static final Color SPAWN_TINT = new Color(0.15f, 0.82f, 0.92f, 0.9f);
    private static final Color ACTOR_TINT = new Color(0.95f, 0.78f, 0.18f, 0.9f);
    private static final Color TRIGGER_TINT = new Color(0.95f, 0.45f, 0.12f, 0.82f);

    private final List<TiledBlockoutMap> maps = new ArrayList<>();
    private SpriteBatch batch;
    private BitmapFont font;
    private BlockoutArt art;
    private FitViewport viewport;
    private int selectedMap;
    private boolean showCollision;
    private boolean showMarkers = true;

    public static void verifyPackagedMaps() throws IOException {
        try (InputStream tileset = BlockoutMapPreviewGame.class.getResourceAsStream("/tilesets/chapter-01-blockout.tsj");
             InputStream image = BlockoutMapPreviewGame.class.getResourceAsStream("/tilesets/chapter-01-blockout.png")) {
            if (tileset == null || image == null) {
                throw new IOException("Missing shared Tiled blockout tileset or atlas image");
            }
        }
        for (String path : MAP_PATHS) {
            try (InputStream input = BlockoutMapPreviewGame.class.getResourceAsStream(path)) {
                if (input == null) {
                    throw new IOException("Missing packaged Tiled map: " + path);
                }
                TiledBlockoutMap.load(input);
            }
        }
    }

    @Override
    public void create() {
        batch = new SpriteBatch();
        font = new BitmapFont();
        art = new BlockoutArt();
        try {
            for (String path : MAP_PATHS) {
                try (InputStream input = BlockoutMapPreviewGame.class.getResourceAsStream(path)) {
                    if (input == null) {
                        throw new IOException("Missing packaged Tiled map: " + path);
                    }
                    maps.add(TiledBlockoutMap.load(input));
                }
            }
            selectMap(0);
        } catch (IOException | RuntimeException failure) {
            Gdx.app.error("BlockoutMapPreview", "Unable to load Tiled blockout maps", failure);
            throw new IllegalStateException("Unable to load Tiled blockout maps", failure);
        }
    }

    private void selectMap(int index) {
        selectedMap = index;
        var map = maps.get(selectedMap);
        viewport = new FitViewport(map.width() * map.tileWidth(), map.height() * map.tileWidth());
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    @Override
    public void resize(int width, int height) {
        if (viewport != null && width > 0 && height > 0) {
            viewport.update(width, height, true);
        }
    }

    private void updateInput() {
        if (Gdx.input.isKeyJustPressed(Keys.NUM_1)) {
            selectMap(0);
        } else if (Gdx.input.isKeyJustPressed(Keys.NUM_2)) {
            selectMap(1);
        } else if (Gdx.input.isKeyJustPressed(Keys.NUM_3)) {
            selectMap(2);
        } else if (Gdx.input.isKeyJustPressed(Keys.NUM_4)) {
            selectMap(3);
        } else if (Gdx.input.isKeyJustPressed(Keys.NUM_5)) {
            selectMap(4);
        }
        if (Gdx.input.isKeyJustPressed(Keys.C)) {
            showCollision = !showCollision;
        }
        if (Gdx.input.isKeyJustPressed(Keys.O)) {
            showMarkers = !showMarkers;
        }
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            Gdx.app.exit();
        }
    }

    @Override
    public void render() {
        updateInput();
        var map = maps.get(selectedMap);
        float tile = map.tileWidth();
        float worldHeight = map.height() * tile;
        Gdx.gl.glClearColor(0.055f, 0.075f, 0.075f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        for (var layer : map.tileLayers()) {
            int[] data = layer.data();
            for (int row = 0; row < map.height(); row++) {
                int y = map.height() - 1 - row;
                for (int x = 0; x < map.width(); x++) {
                    int gid = data[row * map.width() + x];
                    if (gid > 0) {
                        art.drawTile(batch, gid, map.firstGid(), x * tile, y * tile, tile, tile);
                    }
                }
            }
        }
        if (showCollision) {
            for (TilePosition blocked : map.collision().blocked()) {
                art.drawOverlay(batch, blocked.x() * tile, blocked.y() * tile, tile, tile,
                    COLLISION_TINT);
            }
        }
        if (showMarkers) {
            drawMarkers(map, tile);
        }
        font.setColor(Color.WHITE);
        font.draw(batch, map.id() + " / " + map.width() + "x" + map.height(),
            8, worldHeight - 10);
        font.draw(batch, "1-5 maps | C collision | O markers | Esc exit", 8, 18);
        batch.end();
    }

    private void drawMarkers(TiledBlockoutMap map, float tile) {
        for (var entry : map.spawns().entrySet()) {
            TilePosition position = entry.getValue();
            art.drawOverlay(batch, position.x() * tile + tile * 0.25f, position.y() * tile + tile * 0.25f,
                tile * 0.5f, tile * 0.5f, SPAWN_TINT);
        }
        for (var entry : map.actors().entrySet()) {
            TilePosition position = entry.getValue();
            art.drawOverlay(batch, position.x() * tile + tile * 0.3f, position.y() * tile + tile * 0.3f,
                tile * 0.4f, tile * 0.4f, ACTOR_TINT);
        }
        for (var region : map.regions().values()) {
            for (TilePosition position : region.tiles()) {
                art.drawOverlay(batch, position.x() * tile + tile * 0.35f, position.y() * tile + tile * 0.35f,
                    tile * 0.3f, tile * 0.3f, TRIGGER_TINT);
            }
        }
    }

    @Override
    public void dispose() {
        if (batch != null) {
            batch.dispose();
        }
        if (font != null) {
            font.dispose();
        }
        if (art != null) {
            art.close();
        }
    }
}
