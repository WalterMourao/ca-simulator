package com.controlaccess.models.controlId;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccessRule {

    private Long id;
    private String name;
    @Builder.Default
    private Integer type = 0;
    @Builder.Default
    private Integer priority = 0;
    private String apiPayload;
}
