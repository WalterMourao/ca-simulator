package com.controlaccess.dto.hikvision;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HikvisionRemoteControlDoorDTO {

    @JsonProperty("RemoteControlDoor")
    private RemoteControlDoorData remoteControlDoor;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RemoteControlDoorData {
        private String cmd; // "open", "close", "alwaysOpen", "alwaysClose"
    }
}
