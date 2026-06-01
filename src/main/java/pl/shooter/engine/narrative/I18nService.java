package pl.shooter.engine.narrative;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.logging.EngineLoggers;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Handles localization and text translation.
 */
public class I18nService {
    private final Map<String, String> translations = new HashMap<>();
    private String currentLanguage = "en";
    private final ObjectMapper mapper;

    public I18nService() {
        this.mapper = JsonService.getMapper();
    }

    /**
     * Loads a translation file and merges it into the current translations.
     * @param langCode The language code (e.g., "pl", "en").
     * @param langFilePath Path to the JSON translation file.
     */
    public void loadLanguage(String langCode, String langFilePath) {
        try {
            File file = new File(langFilePath);
            if (!file.exists()) {
                // Try classpath/assets
                Map<String, String> newTranslations = mapper.readValue(
                    pl.shooter.engine.util.JsonService.class.getResourceAsStream("/" + langFilePath), 
                    new TypeReference<Map<String, String>>() {}
                );
                translations.putAll(newTranslations);
            } else {
                Map<String, String> newTranslations = mapper.readValue(file, new TypeReference<Map<String, String>>() {});
                translations.putAll(newTranslations);
            }
            currentLanguage = langCode;
            EngineLoggers.ENGINE.info("Loaded language: {} from {}", langCode, langFilePath);
        } catch (IOException e) {
            EngineLoggers.ENGINE.error("Failed to load language {}: {}", langCode, e.getMessage());
        }
    }

    /**
     * Translates a key. Returns the key itself if no translation is found.
     */
    public String get(String key) {
        return translations.getOrDefault(key, key);
    }

    /**
     * Translates a key and formats it with arguments.
     */
    public String get(String key, Object... args) {
        String text = get(key);
        try {
            return String.format(text, args);
        } catch (Exception e) {
            EngineLoggers.ENGINE.error("Error formatting translation for key {}: {}", key, e.getMessage());
            return text;
        }
    }

    public String getCurrentLanguage() {
        return currentLanguage;
    }
}
