// package pl.shooter.tools;

import com.badlogic.gdx.tools.texturepacker.TexturePacker;
import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Automates texture atlas creation.
 * Usage: java AtlasBuilder <path_to_entity_dir>
 */
public class AtlasBuilder {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: java AtlasBuilder <entity_directory>");
            System.exit(1);
        }

        Path entityPath = Paths.get(args[0]);
        String entityName = entityPath.getFileName().toString();

        File sourceDir = entityPath.resolve("sprites/raw").toFile();
        File outputDir = entityPath.resolve("sprites").toFile();

        if (!sourceDir.exists()) {
            System.err.println("Source directory not found: " + sourceDir.getAbsolutePath());
            System.exit(1);
        }

        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }

        System.out.println("Packing textures for: " + entityName);
        System.out.println("Source: " + sourceDir.getAbsolutePath());
        System.out.println("Output: " + outputDir.getAbsolutePath());

        TexturePacker.Settings settings = new TexturePacker.Settings();
        settings.maxWidth = 2048;
        settings.maxHeight = 2048;
        settings.combineSubdirectories = false;
        settings.stripWhitespaceX = true;
        settings.stripWhitespaceY = true;
        settings.flattenPaths = false;

        TexturePacker.process(settings, sourceDir.getAbsolutePath(), outputDir.getAbsolutePath(), entityName);
        
        System.out.println("Atlas generated successfully!");
    }
}
