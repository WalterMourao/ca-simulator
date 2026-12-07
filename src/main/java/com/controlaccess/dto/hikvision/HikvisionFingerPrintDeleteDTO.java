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
public class HikvisionFingerPrintDeleteDTO {

    @JsonProperty("FingerPrintDelete")
    private FingerPrintDeleteData fingerPrintDelete;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FingerPrintDeleteData {
        private String mode;
        @JsonProperty("EmployeeNoDetail")
        private EmployeeNoDetailData employeeNoDetail;
        @JsonProperty("CardReaderDetail")
        private CardReaderDetailData cardReaderDetail;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EmployeeNoDetailData {
        private String employeeNo;
        private List<Integer> enableCardReader;
        private List<Integer> fingerPrintID;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CardReaderDetailData {
        private Integer cardReaderNo;
        private Boolean clearAllCardReader;
    }
}
