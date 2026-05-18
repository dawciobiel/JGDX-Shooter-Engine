package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.ecs.EntityRole;

/**
 * Stores internal metadata about an entity, such as its role and source prefab.
 * This is crucial for the Save/Load system to correctly reconstruct entities.
 */
public class MetadataComponent implements Component {
    public EntityRole role;
    public String prefabPath;

    public MetadataComponent() {}

    public MetadataComponent(EntityRole role, String prefabPath) {
        this.role = role;
        this.prefabPath = prefabPath;
    }
}
