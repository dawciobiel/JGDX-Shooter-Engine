package pl.shooter.engine.config.models.hud;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * Base configuration for all HUD elements.
 * Uses Jackson polymorphic type handling for different element types.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type"
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = TextElementConfig.class, name = "text"),
    @JsonSubTypes.Type(value = TextGroupElementConfig.class, name = "text_group"),
    @JsonSubTypes.Type(value = BarElementConfig.class, name = "bar"),
    @JsonSubTypes.Type(value = PanelElementConfig.class, name = "panel"),
    @JsonSubTypes.Type(value = IconElementConfig.class, name = "icon"),
    @JsonSubTypes.Type(value = SlotListElementConfig.class, name = "slot_list")
})
public class HUDElementConfig {
    @JsonProperty("id")
    public String id;
    
    @JsonProperty("data_source")
    public String dataSource;
    
    @JsonProperty("position")
    public PositionConfig position = new PositionConfig();
    
    @JsonProperty("visible")
    public boolean visible = true;
    
    public static class PositionConfig {
        @JsonProperty("x")
        public Object x = 0;
        
        @JsonProperty("y")
        public Object y = 0;
        
        @JsonProperty("anchor")
        public String anchor = "top-left";
        
        @JsonProperty("offset_x")
        public float offsetX = 0;
        
        @JsonProperty("offset_y")
        public float offsetY = 0;
    }
}
