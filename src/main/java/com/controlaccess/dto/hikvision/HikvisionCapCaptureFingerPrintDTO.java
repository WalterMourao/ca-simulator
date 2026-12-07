package com.controlaccess.dto.hikvision;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HikvisionCapCaptureFingerPrintDTO {

    @JsonProperty("CaptureFingerPrint")
    private CaptureFingerPrintCapData captureFingerPrint;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CaptureFingerPrintCapData {
        @JsonProperty("CaptureFingerPrintCond")
        private Map<String, Object> captureFingerPrintCond;
        private Map<String, Integer> fingerData;
        private Map<String, Integer> fingerNo;
        private Map<String, Integer> fingerPrintQuality;
    }
}
