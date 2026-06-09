package pl.shooter.engine.ecs.components.ai;

import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.fasterxml.jackson.annotation.JsonIgnore;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ecs.Component;

/**
 * Component that attaches a Behavior Tree to an entity.
 */
public class BehaviorTreeComponent implements Component {
    
    /** Path to the .tree file */
    public String treePath;

    /** The actual parsed and running tree */
    @JsonIgnore
    public BehaviorTree<AIBlackboard> tree;

    public BehaviorTreeComponent() {}
    public BehaviorTreeComponent(String treePath) {
        this.treePath = treePath;
    }
}
