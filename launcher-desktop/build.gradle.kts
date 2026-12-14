plugins { application }

dependencies {
    implementation(project(":engine-gdx"))
    implementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:${property("gdxVersion")}")
    runtimeOnly("com.badlogicgames.gdx:gdx-platform:${property("gdxVersion")}:natives-desktop")
    runtimeOnly("com.badlogicgames.gdx:gdx-freetype-platform:${property("gdxVersion")}:natives-desktop")
}

java { toolchain { languageVersion.set(JavaLanguageVersion.of(25)) } }

application {
    mainClass.set("com.valuetodays.rpgnext.desktop.Lwjgl3Launcher")
}
