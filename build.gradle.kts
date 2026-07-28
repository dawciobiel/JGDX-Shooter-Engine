plugins {
    id("java")
    application
    id("com.gradleup.shadow") version "9.0.0" // Najnowsza stabilna wersja dla Gradle 8+
}

group = "io.github.dawciobiel"
version = "1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
}

dependencies {
    // Config
    implementation("com.electronwill.night-config:json:3.8.1")
    implementation("com.electronwill.night-config:toml:3.8.1")

    // JSON
    implementation("com.fasterxml.jackson.core:jackson-databind:2.18.2")

    // LibGDX (Aktualizacja do najnowszej stabilnej wersji z poprawkami pamięci)
    implementation("com.badlogicgames.gdx:gdx:1.14.2")
    implementation("com.badlogicgames.gdx:gdx-ai:1.8.2")
    implementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:1.14.2")
    implementation("com.badlogicgames.gdx:gdx-freetype:1.14.2")
    implementation("com.badlogicgames.gdx:gdx-freetype-platform:1.14.2:natives-desktop")
    implementation("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-desktop")

    // Logging
    implementation("ch.qos.logback:logback-classic:1.5.16")
    implementation("org.slf4j:slf4j-api:2.0.16")

    // Test
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.mockito:mockito-core:5.15.2")
    testImplementation("org.mockito:mockito-junit-jupiter:5.15.2")
}

application {
    mainClass.set("pl.shooter.game.DesktopLauncher")
}

tasks.named("build") {
    dependsOn("packageDistTar")
}

tasks.register("cleanLogs") {
    group = "cleanup"
    description = "Removes crash and engine log files."
    doLast {
        val logsDir = file("logs")
        if (logsDir.exists() && logsDir.isDirectory()) {
            logsDir.listFiles()?.forEach { f ->
                if (f.name.startsWith("crash") || f.name.startsWith("engine")) {
                    f.delete()
                }
            }
        }
    }
}

tasks.register<Tar>("packageDistTar") {
    group = "distribution"
    description = "Builds a distributable TAR.GZ package with JAR, assets, scripts, README and LICENSE."
    dependsOn(tasks.shadowJar)

    archiveFileName.set("JGDX-Shooter-Engine-${project.version}.tar.gz")
    compression = Compression.GZIP
    destinationDirectory.set(layout.buildDirectory.dir("dist"))

    from(tasks.shadowJar.get().archiveFile)
    from("assets") { into("assets") }
    from("scripts") {
        into("scripts")
        filePermissions { unix("755") }
    }
    from("README.md")
    from("LICENSE")
}

tasks.shadowJar {
    archiveFileName.set("JGDX-Shooter-Engine.jar")
}

tasks.test {
    useJUnitPlatform()

    // Some tests read data files instead of only exercising code: AssetReferenceConsistencyTest
    // walks the prefabs, map configs and asset tree, and SchemaFilesParseTest reads docs/schemas.
    // Without declaring those as inputs Gradle calls the task up-to-date after editing them, so the
    // guards would quietly stop running locally — exactly the silent failure they exist to prevent.
    // Only the small text files are declared; hashing the whole assets tree (tens of MB of audio and
    // textures) on every build would not be worth it.
    inputs.files(
        fileTree("assets") {
            include("entities/**/*.json", "world/maps/*/data/*.json", "data/configs/**")
        },
        fileTree("docs/schemas") { include("*.json") },
    )
        .withPropertyName("dataFilesReadByTests")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

tasks.named("run") {
    dependsOn("cleanLogs")
}

tasks.named<JavaExec>("run") {
    // 1. Zmienne środowiskowe dla audio
    environment("ALSOFT_DRIVERS", "pulse,alsa")

    // 2. Optymalizacja Garbage Collectora (Generational ZGC)
    jvmArgs("-XX:+UseZGC", "-XX:+ZGenerational")

    // 3. Zarządzanie pamięcią RAM
    jvmArgs("-Xms512m", "-Xmx2g")

    // 4. Optymalizacja JIT
    jvmArgs("-XX:+TieredCompilation")
}
