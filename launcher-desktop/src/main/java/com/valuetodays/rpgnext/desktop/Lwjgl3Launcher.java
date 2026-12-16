package com.valuetodays.rpgnext.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.valuetodays.rpgnext.gdx.RpgNextGame;
import com.valuetodays.rpgnext.gdx.StoryGame;
import com.valuetodays.rpgnext.gdx.BlockoutMapPreviewGame;
import com.badlogic.gdx.graphics.glutils.HdpiMode;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;

/** Windows desktop entry point. */
public final class Lwjgl3Launcher {
    private Lwjgl3Launcher() {}

    public static void main(String[] args) throws java.io.IOException {
        var arguments = java.util.Arrays.asList(args);
        boolean selfCheck = arguments.contains("--self-check");
        boolean desktopSmoke = arguments.contains("--desktop-smoke");
        boolean mapPreview = arguments.contains("--map-preview");
        if (mapPreview && (selfCheck || desktopSmoke || arguments.contains("--diagnostics"))) {
            throw new IllegalArgumentException("Map preview cannot be combined with another launch mode");
        }
        if (selfCheck && desktopSmoke) {
            throw new IllegalArgumentException("Choose one smoke mode");
        }
        if (selfCheck) {
            // Verify bundled content and native loading without requiring a window or audio device.
            com.badlogic.gdx.utils.GdxNativesLoader.load();
            StoryGame.verifyPackagedContent();
            BlockoutMapPreviewGame.verifyPackagedMaps();
            String glfw = GLFW.glfwGetVersionString();
            if (glfw == null || glfw.isBlank()) {
                throw new IllegalStateException("Missing GLFW native library");
            }
            receipt("SELF_CHECK_PASS");
            return;
        }
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("RPG Next");
        config.setWindowedMode(1280, 720);
        config.setResizable(true);
        config.useVsync(false);
        config.setForegroundFPS(60);
        config.setHdpiMode(HdpiMode.Pixels);
        if (mapPreview) {
            config.setTitle("RPG Next - Tiled Blockout Preview");
            new Lwjgl3Application(new BlockoutMapPreviewGame(), config);
            return;
        }
        if (arguments.contains("--diagnostics") && !desktopSmoke) {
            new Lwjgl3Application(new RpgNextGame(Lwjgl3Launcher::contentScale), config);
        } else {
            var game = new StoryGame(Lwjgl3Launcher::contentScale, desktopSmoke);
            new Lwjgl3Application(game, config);
            if (desktopSmoke) {
                if (!game.smokePassed()) {
                    throw new IllegalStateException("Desktop smoke did not reach and render exploration");
                }
                receipt("DESKTOP_SMOKE_PASS");
            }
        }
    }

    private static void receipt(String result) throws java.io.IOException {
        String path = System.getenv("RPG_NEXT_SMOKE_RECEIPT");
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("RPG_NEXT_SMOKE_RECEIPT must be set for smoke mode");
        }
        java.nio.file.Files.writeString(java.nio.file.Path.of(path), result + "\n"
            + "java.version=" + System.getProperty("java.version") + "\n"
            + "java.home=" + System.getProperty("java.home") + "\n"
            + "os.arch=" + System.getProperty("os.arch") + "\n");
    }
    /** GLFW content scale, not framebuffer/window ratio or physical monitor PPI. */
    private static double contentScale() {
        long handle = GLFW.glfwGetCurrentContext();
        if (handle == 0L) {
            return 1;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var x = stack.mallocFloat(1);
            var y = stack.mallocFloat(1);
            GLFW.glfwGetWindowContentScale(handle, x, y);
            return Math.max(x.get(0), y.get(0));
        }
    }
}
