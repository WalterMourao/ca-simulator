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
public class HikvisionCapFingerPrintCfgDTO {

    @JsonProperty("FingerPrintCfg")
    private FingerPrintCfgCapData fingerPrintCfg;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FingerPrintCfgCapData {
        private Map<String, Integer> fingerPrintID;
        private Map<String, String> fingerType;
        private Map<String, Integer> leaderFP;
        private String checkEmployeeNo;
    }
}
