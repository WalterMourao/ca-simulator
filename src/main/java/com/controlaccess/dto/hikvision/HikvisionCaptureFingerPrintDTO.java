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
public class HikvisionCaptureFingerPrintDTO {

    @JsonProperty("CaptureFingerPrint")
    private CaptureFingerPrintData captureFingerPrint;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CaptureFingerPrintData {
        private String fingerData;
        private Integer fingerNo;
        private Integer fingerPrintQuality;
    }
}
