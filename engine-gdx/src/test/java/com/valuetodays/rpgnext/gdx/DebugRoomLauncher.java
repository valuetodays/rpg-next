package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.glutils.HdpiMode;
import java.io.IOException;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;
import java.util.HashSet;
import java.util.Set;

/** Explicit Gradle-only entry point, never part of the product JAR or exported content. */
public final class DebugRoomLauncher {
    private DebugRoomLauncher() {}

    static StoryContentBundle content() throws IOException {
        var loader = DebugRoomLauncher.class.getClassLoader();
        var bundled = StoryContentBundle.bundled(loader);
        var manifest = StoryContentBundle.manifest(bundled);
        // Only immutable shared rule metadata and existing placeholder assets may be reused.
        // The debug manifest, chapter, maps, art and opening must come from the debug prefix.
        var shared = new HashSet<String>(manifest.rules().values());
        shared.add(manifest.base());
        shared.addAll(manifest.assets());
        Set<String> sharedFiles = Set.copyOf(shared);
        var debug = StoryContentBundle.load(path -> sharedFiles.contains(path)
            ? bundled.open(path) : bundled.open("debug-room/" + path));
        if (!debug.manifest().revision().equals("debug-room-f10-09b")
            || !debug.chapter().catalog().maps().keySet().equals(Set.of("DEBUG_ROOM"))) {
            throw new IOException("Unexpected Debug Room identity");
        }
        return debug;
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 0) {
            throw new IllegalArgumentException("Debug Room accepts no content or save overrides");
        }
        try (var run = new IsolatedStoryRun(content())) {
            System.out.println("DEBUG_ROOM_SAVE_DIR=" + run.saveDirectory());
            var config = new Lwjgl3ApplicationConfiguration();
            config.setTitle("RPG Next - Debug Room (isolated) | V Events | G Grid");
            config.setWindowedMode(1280, 720);
            config.setResizable(true);
            config.useVsync(false);
            config.setForegroundFPS(60);
            config.setHdpiMode(HdpiMode.Pixels);
            new Lwjgl3Application(new PlaytestWindow(StoryGame.development(DebugRoomLauncher::contentScale, null, run,
                DebugWalkLauncher::sampleTiming), null), config);
        }
    }
    /** Same GLFW logical content scale as the normal desktop launcher. */
    static double contentScale() {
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
