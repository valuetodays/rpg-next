plugins { `java-library` }

dependencies {
    api(project(":engine-core"))
    api("com.badlogicgames.gdx:gdx:${property("gdxVersion")}")
}

java { toolchain { languageVersion.set(JavaLanguageVersion.of(25)) } }
