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
    // Config
    implementation("com.electronwill.night-config:json:3.6.7")
    implementation("com.electronwill.night-config:toml:3.6.7")

    // JSON
    implementation("com.fasterxml.jackson.core:jackson-databind:2.15.2")

    // LibGDX
    implementation("com.badlogicgames.gdx:gdx:1.14.0")
    implementation("com.badlogicgames.gdx:gdx-ai:1.8.2")
    implementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:1.14.0")
    implementation("com.badlogicgames.gdx:gdx-freetype:1.14.0")
    implementation("com.badlogicgames.gdx:gdx-freetype-platform:1.14.0:natives-desktop")
    implementation("com.badlogicgames.gdx:gdx-platform:1.14.0:natives-desktop")

    // Logging
    implementation("ch.qos.logback:logback-classic:1.4.11")
    implementation("org.slf4j:slf4j-api:2.0.9")

    // Test
    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.mockito:mockito-core:5.11.0")
    testImplementation("org.mockito:mockito-junit-jupiter:5.11.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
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
}

tasks.named("run") {
    dependsOn("cleanLogs")
}

tasks.named<JavaExec>("run") {
    environment("ALSOFT_DRIVERS", "pulse,alsa")
}
