package com.controlaccess.dto.controlid;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ControlIdRemoteAuthManualRequestDTO {

    /**
     * Modo de envio: "JSON", "USER_ID" ou "USER_NAME"
     */
    private String mode;

    private Long userId;

    private String userName;

    private String jsonPayload;
}
