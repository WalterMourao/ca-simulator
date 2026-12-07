package com.controlaccess.dto.controlid;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ControlIdRemoteUserAuthorizationDTO {

    @NotNull(message = "event cannot be null")
    private Integer event;

    @JsonProperty("user_id")
    private Long userId;

    @JsonProperty("user_name")
    private String userName;

    @JsonProperty("user_image")
    private Boolean userImage;

    @JsonProperty("portal_id")
    private Object portalId;

    private List<ControlIdActionRequestDTO.ActionItem> actions;
}
