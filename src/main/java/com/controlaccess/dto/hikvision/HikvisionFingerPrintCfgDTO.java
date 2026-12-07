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
public class HikvisionFingerPrintCfgDTO {

    @JsonProperty("FingerPrintCfg")
    private FingerPrintCfgData fingerPrintCfg;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FingerPrintCfgData {
        private String employeeNo;
        private List<Integer> enableCardReader;
        private Integer fingerPrintID;
        @Builder.Default
        private String fingerType = "normalFP";
        private String fingerData;
        private List<Integer> leaderFP;
        private Boolean checkEmployeeNo;
    }
}
