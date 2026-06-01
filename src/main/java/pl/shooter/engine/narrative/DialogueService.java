package pl.shooter.engine.narrative;

import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.models.dialogue.Dialogue;
import pl.shooter.engine.config.models.dialogue.DialogueCollection;
import pl.shooter.engine.logging.EngineLoggers;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages dialogue definitions and their lifecycle.
 */
public class DialogueService {
    private final Map<String, Dialogue> dialogues = new HashMap<>();
    private final ConfigService configService;
    private final I18nService i18nService;

    public DialogueService(ConfigService configService, I18nService i18nService) {
        this.configService = configService;
        this.i18nService = i18nService;
    }

    /**
     * Loads dialogues from a JSON file.
     * @param path Relative path to the dialogue file (from assets/).
     */
    public void loadDialogues(String path) {
        try {
            DialogueCollection collection = configService.loadAssetConfig(path, DialogueCollection.class);
            if (collection != null && collection.dialogues != null) {
                dialogues.putAll(collection.dialogues);
                EngineLoggers.ENGINE.info("Loaded {} dialogues from {}", collection.dialogues.size(), path);
            }
        } catch (Exception e) {
            EngineLoggers.ENGINE.error("Failed to load dialogues from {}: {}", path, e.getMessage());
        }
    }

    /**
     * Retrieves a dialogue by its ID.
     */
    public Dialogue getDialogue(String id) {
        return dialogues.get(id);
    }

    public I18nService getI18nService() {
        return i18nService;
    }
}
