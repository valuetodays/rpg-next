package com.valuetodays.rpgnext.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.valuetodays.rpgnext.gdx.RpgNextGame;
import com.badlogic.gdx.graphics.glutils.HdpiMode;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;

/** Windows desktop entry point. */
public final class Lwjgl3Launcher {
    private Lwjgl3Launcher() {}

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("RPG Next");
        config.setWindowedMode(1280, 720);
        config.setResizable(true);
        config.useVsync(false);
        config.setForegroundFPS(60);
        config.setHdpiMode(HdpiMode.Pixels);
        new Lwjgl3Application(new RpgNextGame(Lwjgl3Launcher::contentScale), config);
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
