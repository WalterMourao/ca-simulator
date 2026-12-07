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
public class HikvisionEventNotificationAlertDTO {

    @JsonProperty("EventNotificationAlert")
    private EventNotificationAlertData eventNotificationAlert;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EventNotificationAlertData {
        private String channelID;
        private String dateTime;
        private String dataTime; // Hikvision heartbeat format variant
        private Integer activePostCount;
        private String eventType; // "heartBeat", "AccessControllerEvent", "devStatusChanged"
        private String eventState; // "active", "inactive"
        private String eventDescription;
        private String devIndex;
        private String channelName;
        private String status; // "online", "offline" for devStatusChanged

        @JsonProperty("AccessControllerEvent")
        private AccessControllerEventData accessControllerEvent;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AccessControllerEventData {
        private String deviceName;
        private Integer majorEventType;
        private Integer subEventType;
        private String cardNo;
        private String employeeNoString;
        private String netUser;
        private String remoteHostAddr;
    }
}
