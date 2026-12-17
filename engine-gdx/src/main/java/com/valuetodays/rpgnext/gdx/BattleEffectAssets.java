package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.ActionRecord;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import javax.imageio.ImageIO;

/** Validated effect sheets and pure placement math. No GL or battle mutation. */
final class BattleEffectAssets {
    record Rect(int x, int y, int width, int height) {}
    record Point(float x, float y) {
        Point {
            if (!Float.isFinite(x) || !Float.isFinite(y)) {
                throw new IllegalArgumentException("Invalid effect anchor");
            }
        }
    }
    record Clip(String image, int width, int height, int x, int y, int frameWidth, int frameHeight,
                int frames, int drawWidth, int drawHeight) {
        Clip {
            if (width < 1 || width > 4096 || height < 1 || height > 4096
                || x < 0 || y < 0 || frameWidth < 1 || frameHeight < 1 || frames < 1 || frames > 64
                || (long) x + (long) frameWidth * frames > width || (long) y + frameHeight > height
                || drawWidth < 1 || drawWidth > 512 || drawHeight < 1 || drawHeight > 512) {
                throw new IllegalArgumentException("Invalid battle effect sheet: " + image);
            }
        }
        Rect frame(double progress) {
            if (!Double.isFinite(progress) || progress < 0 || progress > 1) {
                throw new IllegalArgumentException("Invalid effect progress");
            }
            int index = Math.min(frames - 1, (int) (progress * frames));
            return new Rect(x + index * frameWidth, y, frameWidth, frameHeight);
        }
    }
    record Image(String path, int width, int height, byte[] png) {
        Image { png = png.clone(); }
        @Override public byte[] png() { return png.clone(); }
    }
    record Draw(String image, Rect rect, Point center, int width, int height, boolean flipX) {}
    private final Map<String, Clip> clips;
    private final Map<String, Image> images;

    private BattleEffectAssets(Map<String, Clip> clips, Map<String, Image> images) {
        this.clips = Map.copyOf(clips);
        this.images = Map.copyOf(images);
    }

    static Map<String, Clip> parse(Properties p) {
        var clips = new HashMap<String, Clip>();
        Object list = p.remove("battleEffects");
        if (list == null) {
            return Map.of();
        }
        for (String id : list.toString().split(",", -1)) {
            if (!id.matches("[A-Za-z0-9_-]+") || clips.containsKey(id) || clips.size() >= 128) {
                throw new IllegalArgumentException("Invalid or duplicate battle effect ID: " + id);
            }
            String prefix = "battleEffect." + id + ".";
            String image = required(p, prefix + "image");
            int[] size = numbers(required(p, prefix + "size"), 2);
            int[] strip = numbers(required(p, prefix + "strip"), 5);
            int[] draw = numbers(required(p, prefix + "drawSize"), 2);
            clips.put(id, new Clip(image, size[0], size[1], strip[0], strip[1], strip[2], strip[3],
                strip[4], draw[0], draw[1]));
        }
        return Map.copyOf(clips);
    }

    private static String required(Properties p, String key) {
        Object value = p.remove(key);
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException("Missing battle effect key: " + key);
        }
        return value.toString();
    }

    private static int[] numbers(String value, int count) {
        String[] parts = value.split(",", -1);
        if (parts.length != count) {
            throw new IllegalArgumentException("Invalid battle effect dimensions: " + value);
        }
        var result = new int[count];
        for (int i = 0; i < count; i++) {
            result[i] = Integer.parseInt(parts[i]);
        }
        return result;
    }

    static BattleEffectAssets load(Map<String, Clip> clips, StoryContentBundle.Manifest manifest,
                                   StoryContentBundle.Source source) throws IOException {
        var images = new HashMap<String, Image>();
        long totalPixels = 0;
        for (var clip : clips.values()) {
            TiledAtlasAssets.requireAsset(manifest, clip.image());
            var image = images.get(clip.image());
            if (image == null) {
                totalPixels += (long) clip.width() * clip.height();
                if (totalPixels > 32L * 1024 * 1024) {
                    throw new IllegalArgumentException("Battle effect image budget exceeded");
                }
                byte[] png = TiledAtlasAssets.png(source, clip.image(), clip.width(), clip.height());
                var decoded = ImageIO.read(new ByteArrayInputStream(png));
                if (decoded == null || !decoded.getColorModel().hasAlpha()) {
                    throw new IOException("Battle effect PNG requires alpha: " + clip.image());
                }
                image = new Image(clip.image(), clip.width(), clip.height(), png);
                images.put(image.path(), image);
            } else if (image.width() != clip.width() || image.height() != clip.height()) {
                throw new IllegalArgumentException("Conflicting battle effect dimensions: " + clip.image());
            }
        }
        return new BattleEffectAssets(clips, images);
    }

    Map<String, Image> images() { return images; }

    /** One windup at caster; one travel/impact per actual resolved target. */
    List<Draw> draws(ActionRecord action, BattlePresentationPlan.Profile profile, BattlePlayback.Phase phase,
                     double progress, Map<String, Point> anchors) {
        if (phase == BattlePlayback.Phase.FINISHED) {
            return List.of();
        }
        String id = switch (phase) {
            case WINDUP -> profile.windupEffect();
            case TRAVEL -> profile.travelEffect();
            case RECOVERY -> profile.impactEffect();
            case FINISHED -> null;
        };
        if (id == null) {
            return List.of();
        }
        var clip = clips.get(id);
        if (clip == null) {
            throw new IllegalArgumentException("Unknown battle effect: " + id);
        }
        var origin = anchors.get(action.actorId());
        if (origin == null) {
            throw new IllegalArgumentException("Missing caster anchor: " + action.actorId());
        }
        var rect = clip.frame(progress);
        if (phase == BattlePlayback.Phase.WINDUP) {
            return List.of(new Draw(clip.image(), rect, origin, clip.drawWidth(), clip.drawHeight(), false));
        }
        var result = new ArrayList<Draw>();
        for (var impact : action.impacts()) {
            var target = anchors.get(impact.targetId());
            if (target == null) {
                throw new IllegalArgumentException("Missing target anchor: " + impact.targetId());
            }
            Point center = phase == BattlePlayback.Phase.TRAVEL
                ? new Point((float) (origin.x() + (target.x() - origin.x()) * progress),
                    (float) (origin.y() + (target.y() - origin.y()) * progress))
                : target;
            result.add(new Draw(clip.image(), rect, center, clip.drawWidth(), clip.drawHeight(),
                phase == BattlePlayback.Phase.TRAVEL && target.x() < origin.x()));
        }
        return List.copyOf(result);
    }
}
