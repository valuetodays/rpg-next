package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.event.EventDefinition.Pose;
import java.util.HashMap;
import java.util.Map;

/** GPU owner of source-local actor images. Stable actor IDs select actual frame rectangles. */
final class ActorSpriteArt implements AutoCloseable {
    private final ActorSpriteAssets assets;
    private final StoryArtPlan plan;
    private final StoryArt fallback;
    private final Map<String, Texture> textures = new HashMap<>();

    ActorSpriteArt(ActorSpriteAssets assets, StoryArtPlan plan, StoryArt fallback) {
        this.assets = assets;
        this.plan = plan;
        this.fallback = fallback;
        try {
            for (var image : assets.images().values()) {
                byte[] bytes = image.png();
                var pixmap = new Pixmap(bytes, 0, bytes.length);
                try {
                    var texture = new Texture(pixmap);
                    textures.put(image.path(), texture);
                    texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                } finally {
                    pixmap.dispose();
                }
            }
        } catch (RuntimeException failure) {
            close();
            throw failure;
        }
    }

    void drawPerson(SpriteBatch batch, String actor, Direction facing, int frame, float x, float y, float size) {
        drawPerson(batch, actor, facing, frame, x, y, size, Pose.STANDING);
    }

    void drawPerson(SpriteBatch batch, String actor, Direction facing, int frame, float x, float y, float size, Pose pose) {
        var role = plan.role(actor);
        var selected = assets.frame(actor, role, facing, frame, pose);
        if (selected == null) {
            fallback.drawPerson(batch, role, facing, frame, x, y, size, pose);
            return;
        }
        var rect = selected.rect();
        StoryArt.drawPose(batch, textures.get(selected.image()), rect.x(), rect.y(), rect.width(), rect.height(),
            x, y, size, selected.transform());
    }

    @Override public void close() {
        textures.values().forEach(Texture::dispose);
        textures.clear();
    }
}
