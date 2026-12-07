package com.controlaccess.dto.controlid;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ControlIdActionRequestDTO {

    @NotEmpty(message = "actions cannot be empty or null")
    @Valid
    private List<ActionItem> actions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActionItem {

        @NotBlank(message = "action cannot be empty or null")
        private String action;

        private Object parameters;

        /**
         * Retorna os parâmetros como string de forma segura, seja recebido como
         * String, Map ou valor nulo.
         */
        public String getParametersAsString() {
            if (parameters == null) {
                return "";
            }
            return parameters.toString();
        }
    }
}
