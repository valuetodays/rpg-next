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

// CI-only driver. Resolve product classes exclusively from the frozen app image.
val e05Driver by tasks.registering(Jar::class) {
    archiveFileName.set("e05-driver.jar")
    destinationDirectory.set(layout.buildDirectory.dir("e05"))
    from(sourceSets.test.get().output.classesDirs)
    include("**/E05Acceptance*.class", "**/ChapterOnePlaythroughTest*.class")
}
val e05Tools by tasks.registering(Copy::class) {
    dependsOn(e05Driver)
    from(configurations.testRuntimeClasspath) {
        include("junit-*.jar", "opentest4j-*.jar", "apiguardian-*.jar")
    }
    into(layout.buildDirectory.dir("e05/deps"))
}
tasks.named("build") { dependsOn(e05Tools) }

// Validate the actual native E05 rule fixture in the normal test task, without copying it into product resources.
tasks.processTestResources {
    from(rootProject.file("tools/e05")) {
        include("rules.json", "art.properties")
        into("e05")
    }
}
