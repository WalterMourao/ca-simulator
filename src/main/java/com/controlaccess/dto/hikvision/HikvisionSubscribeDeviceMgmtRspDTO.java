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
public class HikvisionSubscribeDeviceMgmtRspDTO {

    @JsonProperty("SubscribeDeviceMgmtRsp")
    private SubscribeDeviceMgmtRspData subscribeDeviceMgmtRsp;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubscribeDeviceMgmtRspData {
        private Long id;
    }
}
