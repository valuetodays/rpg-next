plugins { `java-library` }

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}

java { toolchain { languageVersion.set(JavaLanguageVersion.of(25)) } }
