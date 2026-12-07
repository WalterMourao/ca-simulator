package com.controlaccess.models.controlId;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ControlIdObjectFieldDefinition {
    private String name;
    private String label;
    private String type; // "string", "integer", "boolean", "long"
    private boolean required;
    private String description;
}
