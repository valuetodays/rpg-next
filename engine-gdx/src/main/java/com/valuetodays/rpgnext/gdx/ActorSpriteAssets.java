package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.event.EventDefinition.Pose;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import javax.imageio.ImageIO;

/** Content-side sprite definitions and validated PNG snapshots; no GL/native calls. */
final class ActorSpriteAssets {
    record Rect(int x, int y, int width, int height) {}
    record Grid(int x, int y, int width, int height) {
        Grid {
            if (x < 0 || y < 0 || width < 1 || height < 1) {
                throw new IllegalArgumentException("Invalid sprite grid");
            }
        }
        Rect frame(Direction direction, int frame) {
            if (frame < 0 || frame > 2) {
                throw new IllegalArgumentException("Invalid sprite frame: " + frame);
            }
            int row = switch (direction) {
                case DOWN -> 0;
                case LEFT -> 1;
                case RIGHT -> 2;
                case UP -> 3;
            };
            return new Rect(x + frame * width, y + row * height, width, height);
        }
        void validate(int imageWidth, int imageHeight) {
            if ((long) x + 3L * width > imageWidth || (long) y + 4L * height > imageHeight) {
                throw new IllegalArgumentException("Sprite grid outside image");
            }
        }
    }
    record Definition(String image, int width, int height, Grid standing, Map<Pose, Grid> poses) {
        Definition {
            if (width < 1 || height < 1 || width > 4096 || height > 4096) {
                throw new IllegalArgumentException("Invalid actor PNG dimensions: " + image);
            }
            standing.validate(width, height);
            poses = Map.copyOf(poses);
            poses.values().forEach(grid -> grid.validate(width, height));
        }
        Grid grid(Pose pose) {
            return poses.getOrDefault(pose, standing);
        }
    }
    record Plan(Map<String, Definition> definitions, Map<String, String> actorSprites,
                Map<StoryArtPlan.Role, String> roleSprites) {
        Plan {
            definitions = Map.copyOf(definitions);
            actorSprites = Map.copyOf(actorSprites);
            roleSprites = Map.copyOf(roleSprites);
        }
        static Plan parse(Properties p, Map<String, StoryArtPlan.Role> roles) {
            var definitions = new HashMap<String, Definition>();
            var actors = new HashMap<String, String>();
            var templates = new EnumMap<StoryArtPlan.Role, String>(StoryArtPlan.Role.class);
            Object ids = p.remove("sprites");
            if (ids != null) {
                for (String id : ids.toString().split(",", -1)) {
                    if (!id.matches("[A-Za-z0-9_-]+") || definitions.containsKey(id)) {
                        throw new IllegalArgumentException("Invalid or duplicate sprite ID: " + id);
                    }
                    String prefix = "sprite." + id + ".";
                    String image = required(p, prefix + "image");
                    int[] size = numbers(required(p, prefix + "size"), 2);
                    Grid standing = grid(required(p, prefix + "standing"));
                    var poses = new EnumMap<Pose, Grid>(Pose.class);
                    for (Pose pose : Pose.values()) {
                        if (pose == Pose.STANDING) {
                            continue;
                        }
                        Object value = p.remove(prefix + "pose." + pose.name());
                        if (value != null) {
                            poses.put(pose, grid(value.toString()));
                        }
                    }
                    definitions.put(id, new Definition(image, size[0], size[1], standing, poses));
                }
            }
            for (String actor : roles.keySet()) {
                Object value = p.remove("actorSprite." + actor);
                if (value != null) {
                    actors.put(actor, reference(definitions, value.toString()));
                }
            }
            for (var role : StoryArtPlan.Role.values()) {
                Object value = p.remove("roleSprite." + role.name());
                if (value != null) {
                    templates.put(role, reference(definitions, value.toString()));
                }
            }
            return new Plan(definitions, actors, templates);
        }
        private static String required(Properties p, String key) {
            Object value = p.remove(key);
            if (value == null || value.toString().isBlank()) {
                throw new IllegalArgumentException("Missing actor sprite key: " + key);
            }
            return value.toString();
        }
        private static String reference(Map<String, Definition> definitions, String id) {
            if (!definitions.containsKey(id)) {
                throw new IllegalArgumentException("Unknown actor sprite ID: " + id);
            }
            return id;
        }
        private static int[] numbers(String text, int count) {
            String[] parts = text.split(",", -1);
            if (parts.length != count) {
                throw new IllegalArgumentException("Invalid actor sprite dimensions: " + text);
            }
            var result = new int[count];
            for (int i = 0; i < count; i++) {
                result[i] = Integer.parseInt(parts[i]);
            }
            return result;
        }
        private static Grid grid(String text) {
            int[] n = numbers(text, 4);
            return new Grid(n[0], n[1], n[2], n[3]);
        }
        String sprite(String actor, StoryArtPlan.Role role) {
            return actorSprites.getOrDefault(actor, roleSprites.get(role));
        }
    }
    record Image(String path, int width, int height, byte[] png) {
        Image {
            png = png.clone();
        }
        @Override public byte[] png() {
            return png.clone();
        }
    }
    record Frame(String image, Rect rect, Pose transform) {}

    private final Plan plan;
    private final Map<String, Image> images;
    private ActorSpriteAssets(Plan plan, Map<String, Image> images) {
        this.plan = plan;
        this.images = Map.copyOf(images);
    }

    static ActorSpriteAssets load(Plan plan, StoryContentBundle.Manifest manifest,
                                  StoryContentBundle.Source source) throws IOException {
        var images = new HashMap<String, Image>();
        for (var definition : plan.definitions().values()) {
            TiledAtlasAssets.requireAsset(manifest, definition.image());
            var image = images.get(definition.image());
            if (image == null) {
                byte[] bytes = TiledAtlasAssets.png(source, definition.image(), definition.width(), definition.height());
                var decoded = ImageIO.read(new ByteArrayInputStream(bytes));
                if (decoded == null || !decoded.getColorModel().hasAlpha()) {
                    throw new IOException("Actor sprite PNG requires alpha: " + definition.image());
                }
                image = new Image(definition.image(), definition.width(), definition.height(), bytes);
                images.put(image.path(), image);
            } else if (image.width() != definition.width() || image.height() != definition.height()) {
                throw new IllegalArgumentException("Conflicting actor sprite PNG dimensions: " + image.path());
            }
        }
        return new ActorSpriteAssets(plan, images);
    }

    Map<String, Image> images() { return images; }

    /** Treatment without an authored pose stays upright; rotating the whole standing sprite is not treatment. */
    static Pose fallbackTransform(Pose pose) {
        return pose == Pose.TREATING ? Pose.STANDING : pose;
    }

    /** A missing optional pose uses the same actor's standing image and the visual fallback policy. */
    Frame frame(String actor, StoryArtPlan.Role role, Direction direction, int index, Pose pose) {
        String id = plan.sprite(actor, role);
        if (id == null) {
            return null;
        }
        var definition = plan.definitions().get(id);
        Pose transform = definition.poses().containsKey(pose) ? Pose.STANDING : fallbackTransform(pose);
        return new Frame(definition.image(), definition.grid(pose).frame(direction, index), transform);
    }
}
