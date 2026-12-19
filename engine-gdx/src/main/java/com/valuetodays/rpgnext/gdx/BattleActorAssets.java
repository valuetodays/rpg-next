package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.View;
import com.valuetodays.rpgnext.core.content.ContentPack;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import javax.imageio.ImageIO;

/** Independent battle-only actor clips; no GL calls or game-rule mutation. */
final class BattleActorAssets {
    enum Action { IDLE, ATTACK, CAST, HIT, GUARD, DOWN, ITEM, ESCAPE }
    record Key(String actor, Action action) {}
    record Frame(int x, int y, int width, int height, int durationMs) {}
    record Clip(String image, int width, int height, List<Frame> frames,
                int drawWidth, int drawHeight, int anchorX, int anchorY, boolean loop) {
        Clip {
            frames = List.copyOf(frames);
            if (width < 1 || height < 1 || width > 4096 || height > 4096
                || frames.isEmpty() || frames.size() > 64
                || drawWidth < 1 || drawWidth > 512 || drawHeight < 1 || drawHeight > 512
                || anchorX < 0 || anchorX > drawWidth || anchorY < 0 || anchorY > drawHeight) {
                throw new IllegalArgumentException("Invalid battle actor clip: " + image);
            }
            for (var frame : frames) {
                if (frame.x() < 0 || frame.y() < 0 || frame.width() < 1 || frame.height() < 1
                    || (long) frame.x() + frame.width() > width || (long) frame.y() + frame.height() > height
                    || frame.durationMs() < 1 || frame.durationMs() > 5000) {
                    throw new IllegalArgumentException("Invalid battle actor frame: " + image);
                }
            }
        }

        Frame frame(double seconds) {
            if (!Double.isFinite(seconds) || seconds < 0) {
                throw new IllegalArgumentException("Invalid battle actor time");
            }
            int totalMs = 0;
            for (var frame : frames) {
                totalMs += frame.durationMs();
            }
            double elapsedMs = loop ? (seconds % (totalMs / 1000.0)) * 1000.0 : seconds * 1000.0;
            for (var frame : frames) {
                if (elapsedMs + 1e-7 < frame.durationMs()) {
                    return frame;
                }
                elapsedMs -= frame.durationMs();
            }
            return loop ? frames.getFirst() : frames.getLast();
        }
    }
    record State(Action action, double seconds) {}
    record Draw(String image, Frame frame, float x, float y, int width, int height, boolean flipX) {}

    private final Map<Key, Clip> clips;
    private final Map<String, ActorSpriteAssets.Image> images;

    private BattleActorAssets(Map<Key, Clip> clips, Map<String, ActorSpriteAssets.Image> images) {
        this.clips = Map.copyOf(clips);
        this.images = Map.copyOf(images);
    }

    static Map<Key, Clip> parse(Properties p, ContentPack pack) {
        var known = new HashSet<String>();
        known.add(pack.battle().heroGrowth().id());
        pack.battle().companions().forEach(member -> known.add(member.growth().id()));
        pack.battle().encounters().values().forEach(encounter ->
            encounter.enemies().forEach(enemy -> known.add(enemy.definition().id())));
        var clips = new HashMap<Key, Clip>();
        for (String actor : known) {
            for (var action : Action.values()) {
                String prefix = "battleActor." + actor + "." + action.name() + ".";
                if (p.stringPropertyNames().stream().noneMatch(key -> key.startsWith(prefix))) {
                    continue;
                }
                String image = required(p, prefix + "image");
                int[] size = numbers(required(p, prefix + "size"), 2);
                int[] draw = numbers(required(p, prefix + "drawSize"), 2);
                int[] anchor = numbers(required(p, prefix + "anchor"), 2);
                String loop = required(p, prefix + "loop");
                if (!loop.equals("true") && !loop.equals("false")) {
                    throw new IllegalArgumentException("Invalid battle actor loop: " + prefix);
                }
                var frames = new ArrayList<Frame>();
                for (String value : required(p, prefix + "frames").split(";", -1)) {
                    int[] n = numbers(value, 5);
                    frames.add(new Frame(n[0], n[1], n[2], n[3], n[4]));
                }
                clips.put(new Key(actor, action), new Clip(image, size[0], size[1], frames,
                    draw[0], draw[1], anchor[0], anchor[1], Boolean.parseBoolean(loop)));
            }
        }
        // Unknown actor/action/field keys remain for StoryArtPlan's strict rejection.
        return Map.copyOf(clips);
    }

    private static String required(Properties p, String key) {
        Object value = p.remove(key);
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException("Missing battle actor key: " + key);
        }
        return value.toString();
    }

    private static int[] numbers(String value, int count) {
        String[] parts = value.split(",", -1);
        if (parts.length != count) {
            throw new IllegalArgumentException("Invalid battle actor dimensions: " + value);
        }
        int[] result = new int[count];
        for (int i = 0; i < count; i++) {
            result[i] = Integer.parseInt(parts[i]);
        }
        return result;
    }

    static BattleActorAssets load(Map<Key, Clip> clips, StoryContentBundle.Manifest manifest,
                                  StoryContentBundle.Source source) throws IOException {
        var images = new HashMap<String, ActorSpriteAssets.Image>();
        long totalPixels = 0;
        for (var clip : clips.values()) {
            TiledAtlasAssets.requireAsset(manifest, clip.image());
            var image = images.get(clip.image());
            if (image == null) {
                totalPixels += (long) clip.width() * clip.height();
                if (totalPixels > 32L * 1024 * 1024) {
                    throw new IllegalArgumentException("Battle actor image budget exceeded");
                }
                byte[] png = TiledAtlasAssets.png(source, clip.image(), clip.width(), clip.height());
                var decoded = ImageIO.read(new ByteArrayInputStream(png));
                if (decoded == null || !decoded.getColorModel().hasAlpha()) {
                    throw new IOException("Battle actor PNG requires alpha: " + clip.image());
                }
                images.put(clip.image(), new ActorSpriteAssets.Image(clip.image(), clip.width(), clip.height(), png));
            } else if (image.width() != clip.width() || image.height() != clip.height()) {
                throw new IllegalArgumentException("Conflicting battle actor PNG dimensions: " + clip.image());
            }
        }
        return new BattleActorAssets(clips, images);
    }

    Map<String, ActorSpriteAssets.Image> images() { return images; }

    static State state(View view, BattlePlayback playback, double idleSeconds) {
        String actor = view.definition().id();
        boolean playing = playback != null && !playback.finished();
        boolean damaged = playing && playback.impacted() && playback.hpDelta(actor) < 0;
        if (view.hp() == 0) {
            return new State(Action.DOWN, damaged ? playback.recoveryElapsed() : idleSeconds);
        }
        if (damaged) {
            return new State(Action.HIT, playback.recoveryElapsed());
        }
        if (playing && playback.active().actorId().equals(actor)) {
            Action action = switch (playback.active().outcome()) {
                case ATTACK -> Action.ATTACK;
                case SKILL -> Action.CAST;
                case ITEM -> Action.ITEM;
                case DEFEND -> Action.GUARD;
                case ESCAPE_SUCCEEDED, ESCAPE_FAILED -> Action.ESCAPE;
                default -> Action.IDLE;
            };
            if (action != Action.IDLE) {
                return new State(action, playback.actionElapsed());
            }
        }
        return new State(Action.IDLE, idleSeconds);
    }

    /** Anchor is measured in draw pixels from the bottom-left of right-facing art. */
    Draw draw(String actor, State state, float footX, float footY, boolean facingLeft) {
        var clip = clips.get(new Key(actor, state.action()));
        if (clip == null) {
            return null;
        }
        int anchorX = facingLeft ? clip.drawWidth() - clip.anchorX() : clip.anchorX();
        return new Draw(clip.image(), clip.frame(state.seconds()), footX - anchorX, footY - clip.anchorY(),
            clip.drawWidth(), clip.drawHeight(), facingLeft);
    }
}
