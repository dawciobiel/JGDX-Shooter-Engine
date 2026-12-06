import io.github.fourlastor.construo.Target

plugins {
    id("java")
    application
    id("com.gradleup.shadow") version "9.0.0"
    id("io.github.fourlastor.construo") version "2.4.0"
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

    // LibGDX (Updated to the latest stable version with memory fixes)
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

    inputs.files(
        fileTree("assets") {
            include("entities/**/*.json", "world/maps/*/data/*.json", "data/configs/**")
        },
        fileTree("docs/schemas") { include("*.json") },
    )
        .withPropertyName("dataFilesReadByTests")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

construo {
    name.set("JGDX-Shooter-Engine")
    humanName.set("JGDX Shooter Engine")

    jlink {
        guessModulesFromJar.set(false)
        modules.addAll(
            "java.base",
            "java.desktop",
            "java.logging",
            "java.management",
            "java.naming",
            "java.sql",
            "java.xml",
            "jdk.unsupported"
        )
    }

    roast {
        vmArgs.addAll("-Xms512m", "-Xmx2G")
    }

    packageFiles.put("README.md", project.layout.projectDirectory.file("README.md"))
    packageFiles.put("LICENSE", project.layout.projectDirectory.file("LICENSE"))

    targets {
        val adoptiumApi = listOf(
            "https:/",
            "api.adoptium.net",
            "v3",
            "binary",
            "latest",
            "21",
            "ga"
        ).joinToString("/")

        val correttoBase = listOf(
            "https:/",
            "corretto.aws",
            "downloads",
            "latest"
        ).joinToString("/")

        create<Target.Linux>("linuxX64") {
            architecture.set(Target.Architecture.X86_64)
            jdkUrl.set("$adoptiumApi/linux/x64/jdk/hotspot/normal/eclipse")
            packagingToolJdk.set(Target.PackagingToolJdk.TARGET_JDK)
        }

        create<Target.Windows>("winX64") {
            architecture.set(Target.Architecture.X86_64)
            jdkUrl.set("$correttoBase/amazon-corretto-21-x64-windows-jdk.zip")
        }

        create<Target.MacOs>("macX64") {
            architecture.set(Target.Architecture.X86_64)
            jdkUrl.set("$correttoBase/amazon-corretto-21-x64-macos-jdk.tar.gz")
            identifier.set("io.github.dawciobiel.jgdxshooter")
            roast {
                // Required for LWJGL3/GLFW on macOS
                vmArgs.add("-XstartOnFirstThread")
            }
        }

        create<Target.MacOs>("macM1") {
            architecture.set(Target.Architecture.AARCH64)
            jdkUrl.set("$correttoBase/amazon-corretto-21-aarch64-macos-jdk.tar.gz")
            identifier.set("io.github.dawciobiel.jgdxshooter")
            roast {
                // Required for LWJGL3/GLFW on macOS
                vmArgs.add("-XstartOnFirstThread")
            }
        }

    }

}

// Automatically bundle assets/ and scripts/ directories while preserving +x permissions
val construoTargets = setOf("packageLinuxX64", "packageWinX64", "packageMacX64", "packageMacM1")

tasks.matching { it.name in construoTargets }.configureEach {
    doLast {
        val targetName = name.removePrefix("package").replaceFirstChar { it.lowercase() }
        val zipFile = layout.buildDirectory.file("construo/dist/JGDX-Shooter-Engine-$targetName.zip").get().asFile
        if (zipFile.exists()) {
            val tempDir = layout.buildDirectory.dir("tmp/construo-repack-$targetName").get().asFile
            tempDir.deleteRecursively()
            copy {
                from(zipTree(zipFile))
                into(tempDir)
            }

            // On macOS, application resources must be placed inside the .app/Contents/Resources bundle
            val isMac = name.startsWith("packageMac")
            val targetBaseDir = if (isMac) {
                File(tempDir, "JGDX Shooter Engine.app/Contents/Resources")
            } else {
                tempDir
            }

            copy {
                from("assets") { into("assets") }
                from("scripts") { into("scripts") }
                into(targetBaseDir)
            }

            ant.withGroovyBuilder {
                "zip"("destfile" to zipFile) {
                    "zipfileset"(
                        "dir" to tempDir,
                        "excludes" to "JGDX-Shooter-Engine,scripts/**,runtime/bin/**,**/*.app/Contents/MacOS/**,**/*.app/Contents/runtime/**/bin/**"
                    )
                    "zipfileset"(
                        "dir" to tempDir,
                        "includes" to "JGDX-Shooter-Engine,scripts/**,runtime/bin/**,**/*.app/Contents/MacOS/**,**/*.app/Contents/runtime/**/bin/**",
                        "filemode" to "755"
                    )
                }
            }
        }
    }
}
