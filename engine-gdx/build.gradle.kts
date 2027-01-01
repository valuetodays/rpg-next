import java.util.zip.ZipFile

plugins { `java-library` }

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    // Debug Room launcher exists only on the development/test classpath.
    testImplementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:${property("gdxVersion")}")
    testRuntimeOnly("com.badlogicgames.gdx:gdx-platform:${property("gdxVersion")}:natives-desktop")
    testRuntimeOnly("com.badlogicgames.gdx:gdx-freetype-platform:${property("gdxVersion")}:natives-desktop")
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
    from(rootProject.file("engine-core/src/main/java/com/valuetodays/rpgnext/core/battle/BattleEngine.java")) {
        into("damage-contract")
    }
    from(rootProject.file("tools/e05")) {
        include("rules.json", "art.properties")
        into("e05")
    }
}

tasks.register<JavaExec>("debugRoom") {
    group = "development"
    description = "Launch the isolated Debug Room with the real StoryGame presentation."
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.valuetodays.rpgnext.gdx.DebugRoomLauncher")
    javaLauncher.set(javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(25))
    })
}

tasks.register<JavaExec>("debugWalk") {
    group = "development"
    description = "Play the chapter with isolated saves and Left Shift fast walking."
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.valuetodays.rpgnext.gdx.DebugWalkLauncher")
    javaLauncher.set(javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(25))
    })
}

tasks.register<JavaExec>("playtest") {
    group = "development"
    description = "Assemble the latest isolated chapter with local art and launch Debug Walk."
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.valuetodays.rpgnext.gdx.IntegratedPlaytest")
    workingDir(rootProject.projectDir)
    javaLauncher.set(javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(25))
    })
}

// Check the actual production archive, independently of the test runtime classpath.
val verifyPlaytestIsolation by tasks.registering {
    group = "verification"
    val archive = tasks.named<Jar>("jar").flatMap { it.archiveFile }
    inputs.file(archive)
    doLast {
        val tools = setOf("IsolatedDamageEngine", "DamagePairTest", "DamageStressTest", "DamageHorizonTest", "BattleTempoTest", "BossTempoTest", "PartyTempoTest", "EnemyTempoTest", "EnduranceTest", "DamageResearchTest", "IntegratedPlaytest", "PlaytestEntry", "PlaytestWindow", "PlaytestOverlay",
            "BattleSimulation", "BattleSimulationTest", "BattleObservations", "BattleObservationsTest", "BattleSim", "BattleSimTest", "StoryDiff", "StorySegments", "StorySegmentsTest", "StoryCompose", "StoryComposeTest", "StoryBindings", "StoryCompatibility", "StoryVerificationTest", "StoryDiagnosis", "StoryInteraction", "StoryInteractionTest", "SceneRecoveryTest", "WarehouseDialogueTest", "StoryReplay", "StoryTimeline", "StoryAuthorTest", "StoryPreview", "StoryIndex", "StoryAudit", "StoryAccess", "StoryCleanup", "StoryCoverage", "StoryBrowser", "EventInspector", "GridInspector", "PlaytestAudit", "ChapterOnePlaythroughTest",
            "DebugWalkLauncher", "DebugRoomLauncher")
        ZipFile(archive.get().asFile).use { jar ->
            val leaks = jar.entries().asSequence().map { it.name }.filter { path ->
                path.startsWith("damage-contract/") || path.startsWith("f13/") || path.startsWith("story-browser/") || path.startsWith("playtest/") || path.startsWith("debug-room/") ||
                    (path.endsWith(".class") && path.substringAfterLast('/').removeSuffix(".class")
                        .substringBefore('$') in tools)
            }.toList()
            check(leaks.isEmpty()) { "Development content in product JAR: $leaks" }
            println("PLAYTEST_ISOLATION_PASS")
        }
    }
}
tasks.named("check") { dependsOn(verifyPlaytestIsolation) }

// Only the test task consumes the reference and parser source.
tasks.processTestResources {
    from(rootProject.file("docs/design/engine-instruction-reference.md")) { into("instruction-contract") }
    from(rootProject.file("engine-core/src/main/java/com/valuetodays/rpgnext/core/content/ContentLoader.java")) { into("instruction-contract") }
}

tasks.register<JavaExec>("storyAudit") {
    group = "verification"
    description = "Inspect story conditions, provenance, continuations and risks in a selected chapter."
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.valuetodays.rpgnext.gdx.StoryAudit")
    workingDir(rootProject.projectDir)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(25)) })
}

tasks.register<JavaExec>("storyBrowser") {
    group = "development"
    description = "Generate an offline story explorer and measured bundled chapter coverage."
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.valuetodays.rpgnext.gdx.StoryBrowser")
    workingDir(rootProject.projectDir)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(25)) })
}

tasks.register<JavaExec>("storyDiff") {
    group = "development"
    description = "Compare two validated content packs and inspect dialogue bindings."
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.valuetodays.rpgnext.gdx.StoryDiff")
    workingDir(rootProject.projectDir)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(25)) })
}

tasks.register<JavaExec>("storyCompose") {
    group = "development"
    description = "Extract shared story blocks or expand an edited draft into a temporary pack."
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.valuetodays.rpgnext.gdx.StoryCompose")
    workingDir(rootProject.projectDir)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(25)) })
}

tasks.register<JavaExec>("storyCompatibility") {
    group = "development"
    description = "Verify generated save slots across isolated chapter revisions."
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.valuetodays.rpgnext.gdx.StoryCompatibility")
    workingDir(rootProject.projectDir)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(25)) })
}

tasks.register<JavaExec>("storyReplay") {
    group = "development"
    description = "Replay a UTF-8 story test against bundled chapter content."
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.valuetodays.rpgnext.gdx.StoryReplay")
    workingDir(rootProject.projectDir)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(25)) })
}

tasks.register<JavaExec>("battleSim") {
    group = "development"
    description = "Export repeatable battle samples from observed chapter routes."
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.valuetodays.rpgnext.gdx.BattleSim")
    workingDir(rootProject.projectDir)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(25)) })
}
