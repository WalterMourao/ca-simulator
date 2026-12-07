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
public class HikvisionSubscribeDeviceMgmtDTO {

    @JsonProperty("SubscribeDeviceMgmt")
    private SubscribeDeviceMgmtData subscribeDeviceMgmt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubscribeDeviceMgmtData {
        private String eventMode; // "all", etc.
        private String defenceMode; // "all", etc.
    }
}
