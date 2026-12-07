package com.controlaccess.dto.controlid;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ControlIdResponseDTO {
    private List<Long> ids;
    private Integer changes;
    private List<Object> users;
    private List<Object> groups;
    private List<Object> user_groups;
    private List<Object> access_rules;
    private List<Object> group_access_rules;
    private List<Object> time_zones;
    private List<Object> time_spans;
    private List<Object> access_rule_time_zones;

    @Builder.Default
    private Map<String, Object> dynamicProperties = new HashMap<>();

    @JsonAnyGetter
    public Map<String, Object> getDynamicProperties() {
        return dynamicProperties;
    }

    @JsonAnySetter
    public void setDynamicProperty(String name, Object value) {
        if (dynamicProperties == null) {
            dynamicProperties = new HashMap<>();
        }
        dynamicProperties.put(name, value);
    }
}
