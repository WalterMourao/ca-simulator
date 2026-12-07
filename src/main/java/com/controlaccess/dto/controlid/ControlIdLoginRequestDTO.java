package com.controlaccess.dto.controlid;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ControlIdLoginRequestDTO {
    @NotBlank(message = "login is required")
    private String login;
    
    @NotBlank(message = "password is required")
    private String password;
}
