package com.controlaccess.dto.hikvision;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HikvisionHttpHostNotificationListDTO {

    @JsonProperty("HttpHostNotificationList")
    @Builder.Default
    private List<HttpHostNotificationItem> httpHostNotificationList = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class HttpHostNotificationItem {
        @JsonProperty("HttpHostNotification")
        private HttpHostNotificationData httpHostNotification;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class HttpHostNotificationData {
        private String id;
        private String url;
        private String protocolType; // "HTTP", "HTTPS"
        private String addressingFormatType; // "ipaddress", "hostname"
        private String hostName;
        private String ipAddress;
        private Integer portNo;
        private Boolean enable;

        @JsonProperty("SubscribeEvent")
        private SubscribeEventData subscribeEvent;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SubscribeEventData {
        @Builder.Default
        private Integer heartbeat = 30; // default 30s
        @Builder.Default
        private String eventMode = "all"; // "all" or "list"
        private String minorEvent; // comma-separated e.g. "1,38,75"
    }
}
