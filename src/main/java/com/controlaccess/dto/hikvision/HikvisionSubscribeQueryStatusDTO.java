package com.controlaccess.dto.hikvision;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HikvisionSubscribeQueryStatusDTO {

    @JsonProperty("SubscribeQueryStatusList")
    private List<QueryStatusItem> subscribeQueryStatusList;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class QueryStatusItem {
        @JsonProperty("Dev")
        private DevData dev;

        // Backward compatibility
        private Long id;
        private String status;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DevData {
        private String devIndex;
        private String status; // "continue", "abnormalLink", "fail"
    }
}
