package com.valuetodays.rpgnext.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.valuetodays.rpgnext.gdx.RpgNextGame;
import com.valuetodays.rpgnext.gdx.StoryGame;
import com.valuetodays.rpgnext.gdx.ContentInstallation;
import java.nio.file.Path;
import com.valuetodays.rpgnext.gdx.BlockoutMapPreviewGame;
import com.badlogic.gdx.graphics.glutils.HdpiMode;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;

/** Windows desktop entry point. */
public final class Lwjgl3Launcher {
    private Lwjgl3Launcher() {}

    public static void main(String[] args) throws java.io.IOException {
        if (isVerificationCommand(args)) {
            // A Windows GUI jpackage launcher may display a blocking "Failed to launch JVM"
            // dialog for an exception escaping main. Expected command failures must exit
            // explicitly and leave a diagnostic, without requiring a GUI interaction.
            try {
                launch(args);
            } catch (java.io.IOException | RuntimeException failure) {
                System.err.println("CONTENT_COMMAND_FAILED: " + failure.getMessage());
                failure.printStackTrace(System.err);
                System.err.flush();
                System.exit(2);
            }
        } else {
            launch(args);
        }
    }

    private static boolean isVerificationCommand(String[] args) {
        return java.util.Arrays.stream(args).anyMatch(arg ->
            arg.equals("--desktop-smoke") || arg.equals("--self-check") || arg.equals("--init-content")
                || arg.equals("--export-content") || arg.startsWith("--export-content=")
                || arg.equals("--install-content") || arg.startsWith("--install-content=")
                || arg.equals("--activate-content") || arg.startsWith("--activate-content="));
    }

    private static void launch(String[] args) throws java.io.IOException {
        var arguments = java.util.Arrays.asList(args);
        boolean selfCheck = arguments.contains("--self-check");
        boolean desktopSmoke = arguments.contains("--desktop-smoke");
        boolean mapPreview = arguments.contains("--map-preview");
        var contentDirectory = optionPath(arguments, "--content-dir=");
        var exportDirectory = optionPath(arguments, "--export-content=");
        var home = optionPath(arguments, "--content-home=");
        var install = optionPath(arguments, "--install-content=");
        var activate = optionValue(arguments, "--activate-content=");
        boolean initialize = arguments.contains("--init-content");
        if (home == null) {
            String packaged = System.getProperty("jpackage.app-path");
            if (packaged != null && !packaged.isBlank()) {
                home = Path.of(packaged).toAbsolutePath().getParent().resolve("game-content");
            }
        }
        int mutations = (initialize ? 1 : 0) + (install == null ? 0 : 1) + (activate == null ? 0 : 1);
        if (mutations > 0) {
            if (mutations != 1 || home == null || contentDirectory != null || exportDirectory != null
                || selfCheck || desktopSmoke || mapPreview || arguments.contains("--diagnostics")
                || arguments.stream().anyMatch(arg -> !arg.equals("--init-content")
                    && !arg.startsWith("--content-home=") && !arg.startsWith("--install-content=")
                    && !arg.startsWith("--activate-content="))) {
                throw new IllegalArgumentException("Choose one content operation and a content home");
            }
            if (initialize) {
                System.out.println("CONTENT_INIT_PASS revision=" + ContentInstallation.initialize(home));
            } else if (install != null) {
                System.out.println("CONTENT_INSTALL_PASS revision=" + ContentInstallation.install(home, install));
            } else {
                ContentInstallation.activate(home, activate);
                System.out.println("CONTENT_ACTIVATE_PASS revision=" + activate);
            }
            return;
        }
        if (exportDirectory != null) {
            if (arguments.size() != 1) {
                throw new IllegalArgumentException("Export must be used alone");
            }
            StoryGame.exportContent(exportDirectory);
            System.out.println("CONTENT_EXPORT_PASS " + exportDirectory.toAbsolutePath());
            return;
        }
        if (contentDirectory != null && optionPath(arguments, "--content-home=") != null) {
            throw new IllegalArgumentException("Choose direct content directory or installed content home");
        }
        if (contentDirectory == null && home != null && !mapPreview && !arguments.contains("--diagnostics")) {
            contentDirectory = ContentInstallation.resolve(home);
        }
        if (contentDirectory != null && (mapPreview || arguments.contains("--diagnostics"))) {
            throw new IllegalArgumentException("External content is supported in normal and smoke modes only");
        }
        if (mapPreview && (selfCheck || desktopSmoke || arguments.contains("--diagnostics"))) {
            throw new IllegalArgumentException("Map preview cannot be combined with another launch mode");
        }
        if (selfCheck && desktopSmoke) {
            throw new IllegalArgumentException("Choose one smoke mode");
        }
        if (selfCheck) {
            // Verify bundled content and native loading without requiring a window or audio device.
            com.badlogic.gdx.utils.GdxNativesLoader.load();
            String revision = contentDirectory == null
                ? StoryGame.verifyPackagedContent() : StoryGame.verifyContent(contentDirectory);
            String glfw = GLFW.glfwGetVersionString();
            if (glfw == null || glfw.isBlank()) {
                throw new IllegalStateException("Missing GLFW native library");
            }
            receipt("SELF_CHECK_PASS", revision, contentDirectory != null);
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
            var game = new StoryGame(Lwjgl3Launcher::contentScale, desktopSmoke, contentDirectory);
            new Lwjgl3Application(game, config);
            if (desktopSmoke) {
                if (!game.smokePassed()) {
                    throw new IllegalStateException("Desktop smoke did not reach and render exploration");
                }
                receipt("DESKTOP_SMOKE_PASS", game.smokeRevision(), contentDirectory != null,
                    "desktop.audio=" + game.smokeAudio() + "\n"
                        + "desktop.audio.storage=memory\n"
                        + "desktop.save=isolated-roundtrip-cleaned\n"
                        + "desktop.input=synthetic-key-actions\n"
                        + "desktop.framebuffer=nonuniform\n");
            }
        }
    }

    private static Path optionPath(java.util.List<String> args, String prefix) {
        String value = optionValue(args, prefix);
        return value == null ? null : Path.of(value);
    }

    private static String optionValue(java.util.List<String> args, String prefix) {
        var matches = args.stream().filter(arg -> arg.startsWith(prefix)).toList();
        if (args.contains(prefix.substring(0, prefix.length() - 1)) || matches.size() > 1) {
            throw new IllegalArgumentException("Expected exactly one " + prefix + "PATH");
        }
        if (matches.isEmpty()) {
            return null;
        }
        String path = matches.getFirst().substring(prefix.length());
        if (path.isBlank()) {
            throw new IllegalArgumentException("Missing path for " + prefix);
        }
        return path;
    }

    private static void receipt(String result, String revision, boolean external) throws java.io.IOException {
        receipt(result, revision, external, "");
    }

    private static void receipt(String result, String revision, boolean external, String details) throws java.io.IOException {
        String path = System.getenv("RPG_NEXT_SMOKE_RECEIPT");
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("RPG_NEXT_SMOKE_RECEIPT must be set for smoke mode");
        }
        java.nio.file.Files.writeString(java.nio.file.Path.of(path), result + "\n"
            + "java.version=" + System.getProperty("java.version") + "\n"
            + "java.home=" + System.getProperty("java.home") + "\n"
            + "os.arch=" + System.getProperty("os.arch") + "\n"
            + "content.source=" + (external ? "external" : "bundled") + "\n"
            + (revision == null ? "" : "content.revision=" + revision + "\n") + details);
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
