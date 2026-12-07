package com.controlaccess.dto.hikvision;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HikvisionSubscribeDevEventDTO {

    @JsonProperty("SubscribeDevEvent")
    private SubscribeDevEventData subscribeDevEvent;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SubscribeDevEventData {
        private String devIndex;
        private String uploadMode; // "all", etc.
    }
}
