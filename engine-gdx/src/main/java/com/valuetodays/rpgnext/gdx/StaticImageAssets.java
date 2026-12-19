package com.valuetodays.rpgnext.gdx;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import javax.imageio.ImageIO;

/** Source-local, validated static image regions, independent of gameplay IDs and GL. */
final class StaticImageAssets {
    enum Sampling { NEAREST, LINEAR }
    record Rect(int x, int y, int width, int height) {}
    record Image(String path, int width, int height, Sampling sampling, byte[] png) {
        Image {
            png = png.clone();
        }
        @Override public byte[] png() {
            return png.clone();
        }
    }
    record Definition(String path, int width, int height, Rect region,
                      int drawWidth, int drawHeight, int anchorX, int anchorY, Sampling sampling) {
        Definition {
            if (width < 1 || height < 1 || width > 4096 || height > 4096
                || region.x() < 0 || region.y() < 0 || region.width() < 1 || region.height() < 1
                || (long) region.x() + region.width() > width || (long) region.y() + region.height() > height
                || drawWidth < 1 || drawHeight < 1 || drawWidth > 4096 || drawHeight > 4096
                || anchorX < 0 || anchorY < 0 || anchorX > drawWidth || anchorY > drawHeight
                || sampling == null) {
                throw new IllegalArgumentException("Invalid static image definition: " + path);
            }
        }
    }
    record Draw(String path, Rect region, float x, float y, float width, float height) {}

    private final Map<String, Definition> definitions;
    private final Map<String, Image> images;

    private StaticImageAssets(Map<String, Definition> definitions, Map<String, Image> images) {
        this.definitions = Map.copyOf(definitions);
        this.images = Map.copyOf(images);
    }

    static Map<String, Definition> parse(Properties p) {
        Object list = p.remove("staticImages");
        if (list == null) {
            return Map.of();
        }
        var definitions = new HashMap<String, Definition>();
        for (String id : list.toString().split(",", -1)) {
            if (!id.matches("[A-Za-z0-9_-]+") || definitions.containsKey(id) || definitions.size() >= 4096) {
                throw new IllegalArgumentException("Invalid or duplicate static image ID: " + id);
            }
            String prefix = "staticImage." + id + ".";
            String path = required(p, prefix + "image");
            int[] size = numbers(required(p, prefix + "size"), 2);
            int[] rect = numbers(required(p, prefix + "region"), 4);
            int[] draw = numbers(required(p, prefix + "drawSize"), 2);
            int[] anchor = numbers(required(p, prefix + "anchor"), 2);
            Object filter = p.remove(prefix + "sampling");
            Sampling sampling = filter == null ? Sampling.NEAREST : Sampling.valueOf(filter.toString());
            definitions.put(id, new Definition(path, size[0], size[1],
                new Rect(rect[0], rect[1], rect[2], rect[3]), draw[0], draw[1], anchor[0], anchor[1], sampling));
        }
        return Map.copyOf(definitions);
    }

    private static String required(Properties p, String key) {
        Object value = p.remove(key);
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException("Missing static image key: " + key);
        }
        return value.toString();
    }

    private static int[] numbers(String value, int count) {
        String[] fields = value.split(",", -1);
        if (fields.length != count) {
            throw new IllegalArgumentException("Invalid static image dimensions: " + value);
        }
        var result = new int[count];
        for (int i = 0; i < count; i++) {
            result[i] = Integer.parseInt(fields[i]);
        }
        return result;
    }

    static StaticImageAssets load(Map<String, Definition> definitions, StoryContentBundle.Manifest manifest,
                                  StoryContentBundle.Source source) throws IOException {
        var images = new HashMap<String, Image>();
        long totalPixels = 0;
        long totalEncodedBytes = 0;
        for (var definition : definitions.values()) {
            TiledAtlasAssets.requireAsset(manifest, definition.path());
            var previous = images.get(definition.path());
            if (previous != null) {
                if (previous.width() != definition.width() || previous.height() != definition.height()
                    || previous.sampling() != definition.sampling()) {
                    throw new IllegalArgumentException("Conflicting static image metadata: " + definition.path());
                }
                continue;
            }
            totalPixels += (long) definition.width() * definition.height();
            if (totalPixels > 32L * 1024 * 1024) {
                throw new IllegalArgumentException("Static image pixel budget exceeded");
            }
            byte[] png = TiledAtlasAssets.png(source, definition.path(), definition.width(), definition.height());
            totalEncodedBytes += png.length;
            if (totalEncodedBytes > 64L * 1024 * 1024) {
                throw new IllegalArgumentException("Static image byte budget exceeded");
            }
            var decoded = ImageIO.read(new ByteArrayInputStream(png));
            if (decoded == null || !decoded.getColorModel().hasAlpha()) {
                throw new IOException("Static image requires PNG alpha: " + definition.path());
            }
            images.put(definition.path(), new Image(definition.path(), definition.width(),
                definition.height(), definition.sampling(), png));
        }
        return new StaticImageAssets(definitions, images);
    }

    Map<String, Image> images() { return images; }
    Map<String, Definition> definitions() { return definitions; }

    /** Explicit unknown references are invalid. An absent optional binding is represented by null. */
    Definition require(String id) {
        var result = id == null ? null : definitions.get(id);
        if (result == null) {
            throw new IllegalArgumentException("Unknown static image ID: " + id);
        }
        return result;
    }

    /** Anchor is measured in logical draw units, from the bottom-left. */
    Draw anchored(String id, float x, float y) {
        if (!Float.isFinite(x) || !Float.isFinite(y)) {
            throw new IllegalArgumentException("Invalid static image anchor point");
        }
        var def = require(id);
        return new Draw(def.path(), def.region(), x - def.anchorX(), y - def.anchorY(),
            def.drawWidth(), def.drawHeight());
    }

    /** Contain without distortion; use source aspect ratio, not the nominal scene draw size. */
    Draw contain(String id, float x, float y, float width, float height) {
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(width) || !Float.isFinite(height)
            || width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Invalid static image destination");
        }
        var def = require(id);
        var region = def.region();
        float scale = Math.min(width / region.width(), height / region.height());
        float w = region.width() * scale;
        float h = region.height() * scale;
        return new Draw(def.path(), region, x + (width - w) / 2, y + (height - h) / 2, w, h);
    }
}
