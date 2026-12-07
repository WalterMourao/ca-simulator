package com.controlaccess.dto.controlid;

import lombok.Data;
import lombok.Builder;

@Data
@Builder
public class ControlIdSystemInfoDTO {
    private SystemInformation system_information;

    @Data
    @Builder
    public static class SystemInformation {
        private String device_name;
        private String mac;
        private String firmware_version;
    }
}
