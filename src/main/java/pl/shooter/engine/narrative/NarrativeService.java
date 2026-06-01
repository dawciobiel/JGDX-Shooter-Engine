package pl.shooter.engine.narrative;

import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.logging.EngineLoggers;

/**
 * Main facade for the narrative and localization system.
 */
public class NarrativeService {
    private final I18nService i18nService;
    private final DialogueService dialogueService;

    public NarrativeService(ConfigService configService) {
        this.i18nService = new I18nService();
        this.dialogueService = new DialogueService(configService, i18nService);
    }

    public void initialize(String defaultLang, String langPath, String dialoguePath) {
        i18nService.loadLanguage(defaultLang, langPath);
        dialogueService.loadDialogues(dialoguePath);
        EngineLoggers.ENGINE.info("Narrative system initialized with language: {}", defaultLang);
    }

    public I18nService getI18n() {
        return i18nService;
    }

    public DialogueService getDialogues() {
        return dialogueService;
    }
}
