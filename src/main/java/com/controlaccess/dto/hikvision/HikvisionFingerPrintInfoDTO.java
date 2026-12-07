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
public class HikvisionFingerPrintInfoDTO {

    @JsonProperty("FingerPrintInfo")
    private FingerPrintInfoData fingerPrintInfo;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FingerPrintInfoData {
        private String searchID;
        private String status;
        @JsonProperty("FingerPrintList")
        private List<FingerPrintItem> fingerPrintList;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FingerPrintItem {
        private Integer cardReaderNo;
        private Integer fingerPrintID;
        private String fingerType;
        private String fingerData;
        private List<Integer> leaderFP;
    }
}
