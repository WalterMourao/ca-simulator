package com.controlaccess.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScriptExecutionResultDTO {

    private Long scriptId;
    private String scriptName;
    private String status; // SUCCESS or FAILURE
    private LocalDateTime executionTime;
    private Long durationMs;
    private String output;
    private String errorMessage;
}
