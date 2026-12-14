plugins { `java-library` }

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    api(project(":engine-core"))
    api("com.badlogicgames.gdx:gdx:${property("gdxVersion")}")
    implementation("com.badlogicgames.gdx:gdx-freetype:${property("gdxVersion")}")
}

java { toolchain { languageVersion.set(JavaLanguageVersion.of(25)) } }
