package com.controlaccess.dto.controlid;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ControlIdUserSuggestionDTO {

    private Long id;
    private String name;
    private String document;
}
