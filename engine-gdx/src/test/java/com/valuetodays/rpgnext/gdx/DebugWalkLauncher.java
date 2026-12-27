package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.glutils.HdpiMode;
import com.valuetodays.rpgnext.core.MovementConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.IntPredicate;

/** Development classpath only. Chapter game rules and saves remain independent of the debug room. */
public final class DebugWalkLauncher {
    private static final MovementConfig QUICK = new MovementConfig(MovementConfig.NORMAL.secondsPerTile() / 2);

    private DebugWalkLauncher() {}

    static MovementConfig timing(IntPredicate pressed) {
        return pressed.test(Keys.SHIFT_LEFT) ? QUICK : null;
    }

    static MovementConfig sampleTiming() {
        return timing(Gdx.input::isKeyPressed);
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 1 || (args.length == 1 && args[0].isBlank())) {
            throw new IllegalArgumentException("Expected at most one content-pack directory");
        }
        Path pack = args.length == 0 ? null : Path.of(args[0]).toAbsolutePath().normalize();
        if (pack != null && !Files.isRegularFile(pack.resolve("content-pack.properties"))) {
            throw new IllegalArgumentException("Missing content-pack.properties in " + pack);
        }
        // Gradle JavaExec starts a separate JVM. Never resolve the real player's save directory.
        Path home = Files.createTempDirectory("rpg-next-debug-walk-");
        launch(pack, home, null);
    }

    static void launch(Path pack, Path home, com.valuetodays.rpgnext.core.content.GameSave point) {
        System.setProperty("user.home", home.toString());
        System.out.println("DEBUG_WALK_HOME=" + home);
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("RPG Next - Debug Walk (Left Shift x2) | V Events | G Grid");
        config.setWindowedMode(1280, 720);
        config.setResizable(true);
        config.useVsync(false);
        config.setForegroundFPS(60);
        config.setHdpiMode(HdpiMode.Pixels);
        new Lwjgl3Application(new PlaytestWindow(StoryGame.development(DebugRoomLauncher::contentScale, pack, null,
            DebugWalkLauncher::sampleTiming), point), config);
    }
}
