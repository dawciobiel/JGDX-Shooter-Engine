package pl.shooter.engine.config.loader;

import com.badlogic.gdx.files.FileHandle;

public interface ConfigParser {
    ConfigNode parse(FileHandle file) throws Exception;
    boolean supports(String extension);
}
