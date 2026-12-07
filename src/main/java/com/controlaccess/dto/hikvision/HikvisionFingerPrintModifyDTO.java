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
public class HikvisionFingerPrintModifyDTO {

    @JsonProperty("FingerPrintModify")
    private FingerPrintModifyData fingerPrintModify;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FingerPrintModifyData {
        private String employeeNo;
        private Integer cardReaderNo;
        private Integer fingerPrintID;
        private String fingerType;
        private List<Integer> leaderFP;
    }
}
