package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/** Validated, source-local atlas bytes and tile rectangles; no native or GL calls. */
final class TiledAtlasAssets {
    private static final int MAX_IMAGE_BYTES = 32 * 1024 * 1024;
    private static final int MAX_DIMENSION = 4096;

    record Rect(int x, int y, int width, int height) {}

    record Atlas(String path, int tileSize, int columns, int count, int width, int height, byte[] png) {
        Atlas {
            png = png.clone();
        }

        @Override public byte[] png() {
            return png.clone();
        }

        Rect rectangle(int index) {
            if (index < 0 || index >= count) {
                throw new IllegalArgumentException("Tile index outside atlas: " + path + "/" + index);
            }
            return new Rect(index % columns * tileSize, index / columns * tileSize, tileSize, tileSize);
        }
    }

    private final Map<String, Atlas> byMap;

    private TiledAtlasAssets(Map<String, Atlas> byMap) {
        this.byMap = Map.copyOf(byMap);
    }

    Map<String, Atlas> maps() {
        return byMap;
    }

    Atlas map(String id) {
        var atlas = byMap.get(id);
        if (atlas == null) {
            throw new IllegalArgumentException("Unknown map atlas: " + id);
        }
        return atlas;
    }

    static TiledAtlasAssets load(StoryContentBundle.Manifest manifest, StoryContentBundle.Source source,
                                  ChapterOneTiledMaps maps) throws IOException {
        var byMap = new HashMap<String, Atlas>();
        var byTileset = new HashMap<String, Atlas>();
        for (var entry : manifest.maps().entrySet()) {
            var map = maps.map(entry.getKey());
            String tsj = resolve(entry.getValue(), map.tilesetSource());
            requireAsset(manifest, tsj);
            var atlas = byTileset.get(tsj);
            if (atlas == null) {
                atlas = readAtlas(manifest, source, tsj);
                byTileset.put(tsj, atlas);
            }
            if (map.tileWidth() != atlas.tileSize()) {
                throw new IllegalArgumentException("Map and tileset tile sizes differ: " + map.id());
            }
            for (var layer : map.tileLayers()) {
                for (int gid : layer.data()) {
                    if (gid != 0) {
                        atlas.rectangle(gid - map.firstGid());
                    }
                }
            }
            byMap.put(map.id(), atlas);
        }
        return new TiledAtlasAssets(byMap);
    }

    private static Atlas readAtlas(StoryContentBundle.Manifest manifest, StoryContentBundle.Source source,
                                   String tsj) throws IOException {
        try (var reader = new InputStreamReader(source.open(tsj), StandardCharsets.UTF_8)) {
            var json = new JsonReader().parse(reader);
            int size = json.getInt("tilewidth");
            int width = json.getInt("imagewidth");
            int height = json.getInt("imageheight");
            int columns = json.getInt("columns");
            int count = json.getInt("tilecount");
            if (!"tileset".equals(json.getString("type")) || size < 1 || size != json.getInt("tileheight")
                || width < 1 || height < 1 || width > MAX_DIMENSION || height > MAX_DIMENSION
                || width % size != 0 || height % size != 0 || columns != width / size
                || count < 1 || count > columns * (height / size)
                || json.getInt("margin", 0) != 0 || json.getInt("spacing", 0) != 0
                || json.has("tiles")) {
                throw new IllegalArgumentException("Unsupported regular Tiled atlas: " + tsj);
            }
            String image = resolve(tsj, json.getString("image"));
            requireAsset(manifest, image);
            byte[] bytes = png(source, image, width, height);
            return new Atlas(image, size, columns, count, width, height, bytes);
        }
    }

    /** Validate complete PNG decode, including its dimensions, before native texture creation. */
    static byte[] png(StoryContentBundle.Source source, String path, int width, int height) throws IOException {
        if (!path.endsWith(".png") || width < 1 || height < 1
            || width > MAX_DIMENSION || height > MAX_DIMENSION) {
            throw new IllegalArgumentException("Invalid PNG contract: " + path);
        }
        byte[] bytes;
        try (var input = source.open(path)) {
            bytes = input.readNBytes(MAX_IMAGE_BYTES + 1);
        }
        if (bytes.length > MAX_IMAGE_BYTES) {
            throw new IOException("PNG exceeds size limit: " + path);
        }
        try (var imageInput = new javax.imageio.stream.MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) {
                throw new IOException("Invalid PNG: " + path);
            }
            var decoder = readers.next();
            try {
                decoder.setInput(imageInput, true, true);
                if (!decoder.getFormatName().equalsIgnoreCase("png") || decoder.getWidth(0) != width
                    || decoder.getHeight(0) != height) {
                    throw new IOException("PNG dimensions or format mismatch: " + path);
                }
                if (decoder.read(0) == null) {
                    throw new IOException("Cannot decode PNG: " + path);
                }
            } finally {
                decoder.dispose();
            }
        }
        return bytes;
    }

    static void requireAsset(StoryContentBundle.Manifest manifest, String path) {
        if (!manifest.assets().contains(path)) {
            throw new IllegalArgumentException("Unlisted content asset: " + path);
        }
    }

    /** Tiled relative references may go up directories, but never escape the pack. */
    static String resolve(String owner, String reference) {
        var segments = new ArrayList<>(java.util.List.of(owner.split("/", -1)));
        segments.removeLast();
        for (String part : reference.split("/", -1)) {
            if (part.equals("..")) {
                if (segments.isEmpty()) {
                    throw new IllegalArgumentException("Asset path escapes content root: " + reference);
                }
                segments.removeLast();
            } else if (part.equals(".")) {
                continue;
            } else {
                if (!part.matches("[A-Za-z0-9_.-]+")) {
                    throw new IllegalArgumentException("Invalid relative asset path: " + reference);
                }
                segments.add(part);
            }
        }
        if (segments.isEmpty()) {
            throw new IllegalArgumentException("Empty resolved asset path: " + reference);
        }
        return String.join("/", segments);
    }
}
