package com.valuetodays.rpgnext.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.valuetodays.rpgnext.gdx.RpgNextGame;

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
        new Lwjgl3Application(new RpgNextGame(), config);
    }
}
