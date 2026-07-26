package pl.shooter.engine.config.models;

import com.badlogic.gdx.Input;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Configuration for all input mappings.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class InputConfig {
    @JsonProperty("moveUpKeys")
    public int[] moveUpKeys = {Input.Keys.W, Input.Keys.UP};
    
    @JsonProperty("moveDownKeys")
    public int[] moveDownKeys = {Input.Keys.S, Input.Keys.DOWN};
    
    @JsonProperty("moveLeftKeys")
    public int[] moveLeftKeys = {Input.Keys.A, Input.Keys.LEFT};
    
    @JsonProperty("moveRightKeys")
    public int[] moveRightKeys = {Input.Keys.D, Input.Keys.RIGHT};
    
    @JsonProperty("prevWeaponKeys")
    public int[] prevWeaponKeys = {Input.Keys.Q};
    
    @JsonProperty("nextWeaponKeys")
    public int[] nextWeaponKeys = {Input.Keys.E};
    
    @JsonProperty("reloadKeys")
    public int[] reloadKeys = {Input.Keys.R};
    
    @JsonProperty("interactKeys")
    public int[] interactKeys = {Input.Keys.F};

    @JsonProperty("pickupItemKeys")
    public int[] pickupItemKeys = {Input.Keys.G};

    @JsonProperty("dropItemKeys")
    public int[] dropItemKeys = {Input.Keys.H};

    @JsonProperty("useItemKeys")
    public int[] useItemKeys = {Input.Keys.C};

    @JsonProperty("itemNextKeys")
    public int[] itemNextKeys = {Input.Keys.X};

    @JsonProperty("detonateKeys")
    public int[] detonateKeys = {Input.Keys.J};

    @JsonProperty("pauseKeys")
    public int[] pauseKeys = {Input.Keys.ESCAPE};
    
    @JsonProperty("restartKeys")
    public int[] restartKeys = {Input.Keys.SPACE};

    @JsonProperty("quickSaveKeys")
    public int[] quickSaveKeys = {Input.Keys.F5};

    @JsonProperty("helpKeys")
    public int[] helpKeys = {Input.Keys.F1};

    @JsonProperty("quickLoadKeys")
    public int[] quickLoadKeys = {Input.Keys.F9};
    
    @JsonProperty("weapon1Keys")
    public int[] weapon1Keys = {Input.Keys.NUM_1};
    
    @JsonProperty("weapon2Keys")
    public int[] weapon2Keys = {Input.Keys.NUM_2};
    
    @JsonProperty("weapon3Keys")
    public int[] weapon3Keys = {Input.Keys.NUM_3};
    
    @JsonProperty("weapon4Keys")
    public int[] weapon4Keys = {Input.Keys.NUM_4};
    
    @JsonProperty("weapon5Keys")
    public int[] weapon5Keys = {Input.Keys.NUM_5};
    
    @JsonProperty("weapon6Keys")
    public int[] weapon6Keys = {Input.Keys.NUM_6};
    
    @JsonProperty("weapon7Keys")
    public int[] weapon7Keys = {Input.Keys.NUM_7};
    
    @JsonProperty("weapon8Keys")
    public int[] weapon8Keys = {Input.Keys.NUM_8};
    
    @JsonProperty("weapon9Keys")
    public int[] weapon9Keys = {Input.Keys.NUM_9};
    
    @JsonProperty("weapon0Keys")
    public int[] weapon0Keys = {Input.Keys.NUM_0};
    
    @JsonProperty("shootButtons")
    public int[] shootButtons = {Input.Buttons.LEFT};
}
