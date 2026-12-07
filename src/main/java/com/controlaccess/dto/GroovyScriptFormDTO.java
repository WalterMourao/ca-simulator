package com.controlaccess.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroovyScriptFormDTO {

    private Long id;

    @NotBlank(message = "O nome do script é obrigatório.")
    private String name;

    private String description;

    @NotBlank(message = "O código Groovy é obrigatório.")
    private String code;

    @Builder.Default
    private boolean enabled = true;

    private boolean periodicExecution;

    private Integer periodicitySeconds;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endDate;
}
