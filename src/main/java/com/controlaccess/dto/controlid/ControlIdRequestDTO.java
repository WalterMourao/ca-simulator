package com.controlaccess.dto.controlid;

import lombok.Data;
import java.util.List;
import java.util.Map;
import jakarta.validation.constraints.NotBlank;

@Data
public class ControlIdRequestDTO {
    @NotBlank(message = "object cannot be empty or null")
    private String object;
    private List<Map<String, Object>> values;
    private Map<String, Object> where;
}
