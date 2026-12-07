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
public class HikvisionFingerPrintCondDTO {

    @JsonProperty("FingerPrintCond")
    private FingerPrintCondData fingerPrintCond;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FingerPrintCondData {
        private String searchID;
        private String employeeNo;
        private Integer cardReaderNo;
        private Integer fingerPrintID;
    }
}
