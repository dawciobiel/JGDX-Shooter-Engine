plugins {
    id("java")
    application
    id("com.gradleup.shadow") version "9.4.1"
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
    // LibGDX Core
    implementation("com.badlogicgames.gdx:gdx:1.14.0")

    // LibGDX Desktop Backend (LWJGL3)
    implementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:1.14.0")
    implementation("com.badlogicgames.gdx:gdx-platform:1.14.0:natives-desktop")

    // LibGDX AI
    implementation("com.badlogicgames.gdx:gdx-ai:1.8.2")

    // LibGDX FreeType for TTF support
    implementation("com.badlogicgames.gdx:gdx-freetype:1.14.0")
    implementation("com.badlogicgames.gdx:gdx-freetype-platform:1.14.0:natives-desktop")

    // JSON support
    implementation("com.fasterxml.jackson.core:jackson-databind:2.15.2")

    // night-config for unified TOML/JSON configuration
    implementation("com.electronwill.night-config:toml:3.6.7")
    implementation("com.electronwill.night-config:json:3.6.7")

    // Logging
    implementation("org.slf4j:slf4j-api:2.0.9")
    implementation("ch.qos.logback:logback-classic:1.4.11")

    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.mockito:mockito-core:5.11.0")
    testImplementation("org.mockito:mockito-junit-jupiter:5.11.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass.set("pl.shooter.game.DesktopLauncher")
}

tasks.register("cleanLogs") {
    group = "cleanup"
    description = "Removes crash and engine log files."
    doLast {
        val logsDir = file("logs")
        if (logsDir.exists() && logsDir.isDirectory()) {
            logsDir.listFiles()?.forEach { f ->
                val fileName = f.name
                if (fileName.startsWith("crash") || fileName.startsWith("engine")) {
                    f.delete()
                }
            }
        }
    }
}

tasks.shadowJar {
    archiveFileName.set("JGDX-Shooter-Engine.jar")
}

tasks.named("run") {
    dependsOn("cleanLogs")
}

tasks.named<JavaExec>("run") {
    environment("ALSOFT_DRIVERS", "pulse,alsa")
}

tasks.test {
    useJUnitPlatform()
}
