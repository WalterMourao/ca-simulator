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
public class HikvisionCapFingerPrintDeleteDTO {

    @JsonProperty("FingerPrintDelete")
    private FingerPrintDeleteCapData fingerPrintDelete;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FingerPrintDeleteCapData {
        private Map<String, String> mode;
    }
}
