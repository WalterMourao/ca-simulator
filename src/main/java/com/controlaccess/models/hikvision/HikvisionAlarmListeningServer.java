package com.controlaccess.models.hikvision;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HikvisionAlarmListeningServer {

    private String id;
    private Long equipmentId;
    private String url;
    private String protocolType; // "HTTP", "HTTPS"
    private String addressingFormatType; // "ipaddress", "hostname"
    private String hostName;
    private String ipAddress;
    private Integer portNo;
    private Boolean enable;

    @Builder.Default
    private Integer heartbeat = 30; // seconds

    @Builder.Default
    private String eventMode = "all"; // "all" or "list"

    private String minorEvent; // comma-separated e.g. "1,38,75"

    private LocalDateTime lastHeartbeatSent;
    private LocalDateTime updatedAt;

    public String getTargetUrl() {
        String protocol = (protocolType != null && protocolType.equalsIgnoreCase("HTTPS")) ? "https" : "http";
        String host = ("hostname".equalsIgnoreCase(addressingFormatType) && hostName != null && !hostName.trim().isEmpty())
                ? hostName.trim()
                : (ipAddress != null ? ipAddress.trim() : "127.0.0.1");
        int port = (portNo != null && portNo > 0) ? portNo : 80;
        String path = (url != null && !url.trim().isEmpty()) ? url.trim() : "/";
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        return protocol + "://" + host + ":" + port + path;
    }
}
