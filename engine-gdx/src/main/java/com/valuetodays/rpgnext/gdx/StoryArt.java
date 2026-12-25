package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.event.EventDefinition.Pose;
import com.valuetodays.rpgnext.core.event.EventDefinition.PropStyle;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import static com.valuetodays.rpgnext.gdx.StoryArtPlan.*;

/** Original procedural pixel-art textures, created on the GL thread and disposed with the game. */
final class StoryArt implements AutoCloseable {
    private final Map<Theme, Texture[]> tiles = new EnumMap<>(Theme.class);
    private final Map<SpriteKey, Texture> sprites = new HashMap<>();
    private final Map<PropStyle, Texture> props = new EnumMap<>(PropStyle.class);
    private Texture chest;
    private Texture openedChest;
    private Texture portal;

    StoryArt() {
        try {
            for (var theme : Theme.values()) {
                var group = new Texture[3];
                tiles.put(theme, group);
                for (int i = 0; i < group.length; i++) {
                    final int index = i;
                    group[i] = create(32, 32, p -> tile(p, theme, index));
                }
            }
            for (var role : Role.values()) {
                for (var direction : Direction.values()) {
                    for (int frame = 0; frame < 3; frame++) {
                        var key = new SpriteKey(role, direction, frame);
                        sprites.put(key, create(32, 64, p -> person(p, key)));
                    }
                }
            }
            for (var style : PropStyle.values()) {
                props.put(style, create(64, 64, p -> paintProp(p, style)));
            }
            chest = create(32, 32, StoryArt::chest);
            openedChest = create(32, 32, StoryArt::openedChest);
            portal = create(64, 64, StoryArt::portal);
        } catch (RuntimeException failure) {
            close();
            throw failure;
        }
    }

    private static Texture create(int w, int h, java.util.function.Consumer<Pixmap> paint) {
        var p = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        try {
            p.setColor(0, 0, 0, 0);
            p.fill();
            paint.accept(p);
            var texture = new Texture(p);
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return texture;
        } finally {
            p.dispose();
        }
    }

    private static void fill(Pixmap p, int rgba, int x, int y, int w, int h) {
        p.setColor(rgba);
        p.fillRectangle(x, y, w, h);
    }

    private static void oval(Pixmap p, int rgba, int x, int y, int radius) {
        p.setColor(rgba);
        p.fillCircle(x, y, radius);
    }

    private static void tile(Pixmap p, Theme theme, int variant) {
        boolean blocked = variant == 2;
        int ground = switch (theme) {
            case VILLAGE -> 0xa7a578ff;
            case TRAIL -> 0x758c60ff;
            case COURTYARD -> 0x96918aff;
            case SHRINE -> 0x656c70ff;
        };
        int shade = switch (theme) {
            case VILLAGE -> 0x93926aff;
            case TRAIL -> 0x657b53ff;
            case COURTYARD -> 0x807a72ff;
            case SHRINE -> 0x565e64ff;
        };
        fill(p, ground, 0, 0, 32, 32);
        if (theme == Theme.VILLAGE || theme == Theme.TRAIL) {
            for (int i = 0; i < 12; i++) {
                int x = (i * 13 + variant * 7) % 30;
                int y = (i * 19 + variant * 11) % 30;
                fill(p, shade, x, y, 2, 1);
            }
            if (blocked) {
                fill(p, 0x5a4835ff, 13, 13, 6, 19);
                oval(p, 0x2f4e3eff, 16, 15, 14);
                oval(p, 0x436c48ff, 12, 11, 10);
                oval(p, 0x537d4fff, 19, 8, 8);
                fill(p, 0x6f935bff, 9, 6, 5, 3);
            }
        } else {
            fill(p, shade, 0, 0, 32, 1);
            fill(p, shade, 0, 16, 32, 1);
            fill(p, shade, variant == 0 ? 8 : 23, 0, 1, 16);
            fill(p, shade, variant == 0 ? 23 : 8, 16, 1, 16);
            if (blocked) {
                fill(p, 0x454b49ff, 0, 2, 32, 30);
                fill(p, 0x777a70ff, 0, 0, 32, 6);
                fill(p, 0xa4a394ff, 0, 0, 32, 2);
                fill(p, 0x363c3dff, 0, 25, 32, 7);
                fill(p, 0x303638ff, 15, 7, 2, 18);
                fill(p, 0x62655bff, 0, 16, 32, 2);
            }
        }
    }

    private static void person(Pixmap p, SpriteKey key) {
        int cloth = switch (key.role()) {
            case SWORD -> 0x426a86ff;
            case HEALER -> 0x679c87ff;
            case GUARD -> 0x95754eff;
            case ELDER -> 0x9d8e78ff;
            case MERCHANT -> 0x906c50ff;
            case WATCHER -> 0x545b69ff;
            case CHILD -> 0xb5a26bff;
            case ENEMY -> 0x8a5147ff;
            case BOSS -> 0x713d52ff;
        };
        int outline = 0x303436ff;
        int skin = 0xd8b18bff;
        int light = 0xe4d8baff;
        int footA = key.frame() == 1 ? 2 : key.frame() == 2 ? -2 : 0;
        int footB = -footA;
        int bob = key.frame() == 0 ? 0 : 1;
        // Foot anchor at bottom centre; transparent upper margin and soft pixel shadow.
        fill(p, 0x17252165, 5, 59, 22, 3);
        fill(p, outline, 9, 48 + footA, 5, 11);
        fill(p, outline, 18, 48 + footB, 5, 11);
        fill(p, 0x202b30ff, 8, 57 + Math.min(0, footA), 7, 3);
        fill(p, 0x202b30ff, 18, 57 + Math.min(0, footB), 7, 3);
        p.setColor(outline);
        p.fillTriangle(6, 53 - bob, 26, 53 - bob, 16, 24 - bob);
        fill(p, cloth, 8, 26 - bob, 16, 24);
        p.setColor(cloth);
        p.fillTriangle(7, 50 - bob, 25, 50 - bob, 16, 29 - bob);
        fill(p, outline, 7, 27 - bob, 4, 19);
        fill(p, cloth, 8, 28 - bob, 4, 15);
        fill(p, outline, 21, 27 - bob, 4, 19);
        fill(p, cloth, 20, 28 - bob, 4, 15);
        fill(p, skin, 8, 42 - bob, 3, 5);
        fill(p, skin, 21, 42 - bob, 3, 5);
        fill(p, 0x493e38ff, 8, 40 - bob, 16, 4);
        if (key.direction() != Direction.UP) {
            fill(p, light, 13, 26 - bob, 3, 11);
            fill(p, light, 16, 26 - bob, 3, 6);
        }
        oval(p, outline, 16, 16 - bob, 11);
        oval(p, skin, 16, 18 - bob, 8);
        fill(p, outline, 7, 8 - bob, 18, 7);
        if (key.direction() == Direction.UP) {
            oval(p, outline, 16, 17 - bob, 9);
        } else if (key.direction() == Direction.DOWN) {
            fill(p, outline, 12, 17 - bob, 2, 2);
            fill(p, outline, 18, 17 - bob, 2, 2);
        } else {
            int eye = key.direction() == Direction.LEFT ? 11 : 20;
            fill(p, outline, eye, 17 - bob, 2, 2);
            fill(p, skin, key.direction() == Direction.LEFT ? 7 : 24, 19 - bob, 2, 3);
        }
        if (key.role() == Role.SWORD || key.role() == Role.BOSS) {
            fill(p, 0xabb7b9ff, 26, 21 - bob, 2, 26);
            fill(p, 0xbb965bff, 24, 44 - bob, 6, 2);
        } else if (key.role() == Role.GUARD) {
            fill(p, 0x98734cff, 27, 13 - bob, 2, 42);
            fill(p, 0xb7c0bdff, 26, 5 - bob, 4, 10);
        } else if (key.role() == Role.HEALER) {
            fill(p, 0xa9824fff, 22, 37 - bob, 6, 9);
            fill(p, light, 24, 39 - bob, 2, 5);
        }
    }

    private static void chest(Pixmap p) {
        fill(p, 0x392c25ff, 3, 9, 26, 21);
        fill(p, 0xa97747ff, 4, 10, 24, 17);
        fill(p, 0xc69a61ff, 4, 10, 24, 6);
        fill(p, 0x60452fff, 4, 17, 24, 2);
        fill(p, 0xe3bb69ff, 7, 10, 3, 17);
        fill(p, 0xe3bb69ff, 22, 10, 3, 17);
        fill(p, 0xe3bb69ff, 14, 16, 4, 6);
    }

    // Deliberately temporary empty-box silhouette, distinct from a closed lid.
    private static void openedChest(Pixmap p) {
        fill(p, 0x392c25ff, 3, 4, 26, 26);
        fill(p, 0xa97747ff, 4, 5, 24, 8);
        fill(p, 0x60452fff, 6, 7, 20, 5);
        fill(p, 0xc69a61ff, 4, 13, 24, 4);
        fill(p, 0x241f1aff, 6, 15, 20, 6);
        fill(p, 0xa97747ff, 4, 21, 24, 8);
        fill(p, 0xe3bb69ff, 7, 21, 3, 8);
        fill(p, 0xe3bb69ff, 22, 21, 3, 8);
    }

    private static void portal(Pixmap p) {
        // Two equilateral triangle outlines, with a dark edge for ground contrast.
        for (int[] triangle : new int[][] {{32, 5, 8, 46, 56, 46}, {32, 59, 8, 18, 56, 18}}) {
            p.setColor(0x17282cff);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    triangleOutline(p, triangle, dx, dy);
                }
            }
        }
        p.setColor(Color.WHITE);
        for (int[] triangle : new int[][] {{32, 5, 8, 46, 56, 46}, {32, 59, 8, 18, 56, 18}}) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    triangleOutline(p, triangle, dx, dy);
                }
            }
        }
    }

    private static void triangleOutline(Pixmap p, int[] v, int dx, int dy) {
        p.drawLine(v[0] + dx, v[1] + dy, v[2] + dx, v[3] + dy);
        p.drawLine(v[2] + dx, v[3] + dy, v[4] + dx, v[5] + dy);
        p.drawLine(v[4] + dx, v[5] + dy, v[0] + dx, v[1] + dy);
    }

    void drawTile(SpriteBatch batch, Theme theme, boolean blocked, int x, int y, float left, float bottom, float size) {
        batch.draw(tiles.get(theme)[blocked ? 2 : Math.floorMod(x * 17 + y * 31, 2)],
            left, bottom, size, size);
    }

    void drawPerson(SpriteBatch batch, Role role, Direction facing, int frame, float x, float y, float size) {
        batch.draw(sprites.get(new SpriteKey(role, facing, frame)), x - size / 2, y, size, size * 2);
    }

    /** Interim visual poses using the existing sprite; no collision or animation clock change. */
    void drawPerson(SpriteBatch batch, Role role, Direction facing, int frame, float x, float y, float size, Pose pose) {
        var texture = sprites.get(new SpriteKey(role, facing, frame));
        drawPose(batch, texture, 0, 0, texture.getWidth(), texture.getHeight(), x, y, size, pose);
    }

    /** Same foot anchor and pose transforms for a standalone image or an atlas region. */
    static void drawPose(SpriteBatch batch, Texture texture, int sx, int sy, int sw, int sh,
                         float x, float y, float size, Pose pose) {
        switch (pose) {
            case STANDING -> batch.draw(texture, x - size / 2, y, size, size * 2, sx, sy, sw, sh, false, false);
            case WOUNDED -> batch.draw(texture, x - size / 2, y, size / 2, 0, size, size * 2,
                1, .9f, -10, sx, sy, sw, sh, false, false);
            case COLLAPSED -> batch.draw(texture, x - size / 2, y, size / 2, size / 2,
                size, size * 2, .8f, .8f, -90, sx, sy, sw, sh, false, false);
            case RESTING -> batch.draw(texture, x - size / 2, y, size, size * 1.25f, sx, sy, sw, sh, false, false);
            case TREATING, OFFERING -> {
                batch.draw(texture, x - size / 2, y, size / 2, 0, size, size * 1.65f,
                    1, 1, pose == Pose.TREATING ? -14 : 10, sx, sy, sw, sh, false, false);
            }
        }
    }

    private static void paintProp(Pixmap p, PropStyle style) {
        switch (style) {
            case PAPER -> {
                fill(p, 0x8c6944ff, 10, 5, 44, 54);
                fill(p, 0xe8d6a4ff, 12, 7, 40, 50);
                for (int y = 15; y < 44; y += 7) {
                    fill(p, 0x76634fff, 18, y, 26, 2);
                }
                fill(p, 0x9b443aff, 38, 44, 8, 8);
            }
            case TOKEN -> {
                oval(p, 0x79512eff, 32, 32, 24);
                oval(p, 0xc18a4eff, 32, 32, 20);
                oval(p, 0x79512eff, 32, 32, 14);
                fill(p, 0xd4a168ff, 28, 23, 8, 18);
                fill(p, 0xd4a168ff, 23, 28, 18, 8);
            }
            case PARCEL -> {
                fill(p, 0x725334ff, 9, 15, 46, 38);
                fill(p, 0xba985dff, 11, 17, 42, 34);
                fill(p, 0xe4c693ff, 29, 17, 6, 34);
                fill(p, 0xe4c693ff, 11, 31, 42, 6);
            }
            case KITE -> {
                p.setColor(0xc48652ff);
                p.fillTriangle(32, 5, 9, 28, 32, 49);
                p.setColor(0x4d8585ff);
                p.fillTriangle(32, 5, 55, 28, 32, 49);
                p.setColor(0xe8d8aaff);
                p.drawLine(32, 5, 32, 49);
                p.drawLine(9, 28, 55, 28);
                p.drawLine(32, 49, 38, 57);
                p.drawLine(38, 57, 29, 62);
            }
        }
    }

    void drawProp(SpriteBatch batch, PropStyle style, float x, float y, float size) {
        batch.draw(props.get(style), x, y, size, size);
    }

    void drawChest(SpriteBatch batch, float x, float y, float size) {
        batch.draw(chest, x, y, size, size);
    }

    void drawOpenedChest(SpriteBatch batch, float x, float y, float size) {
        batch.draw(openedChest, x, y, size, size);
    }

    void drawPortal(SpriteBatch batch, float x, float y, float size, float angle, boolean ending) {
        batch.setColor(ending ? 1f : .50f, ending ? .79f : .95f, ending ? .28f : 1f, 1f);
        batch.draw(portal, x, y, size / 2, size / 2, size, size, 1f, 1f, angle,
            0, 0, portal.getWidth(), portal.getHeight(), false, false);
        batch.setColor(Color.WHITE);
    }

    @Override public void close() {
        for (var group : tiles.values()) {
            for (var texture : group) {
                if (texture != null) {
                    texture.dispose();
                }
            }
        }
        tiles.clear();
        sprites.values().forEach(Texture::dispose);
        sprites.clear();
        props.values().forEach(Texture::dispose);
        props.clear();
        if (chest != null) {
            chest.dispose();
            chest = null;
        }
        if (openedChest != null) {
            openedChest.dispose();
            openedChest = null;
        }
        if (portal != null) {
            portal.dispose();
            portal = null;
        }
    }
}
