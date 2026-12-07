package com.controlaccess.dto.hikvision;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HikvisionFaceInfoDelCondDTO {

    @JsonProperty("FaceInfoDelCond")
    private FaceInfoDelCondItem faceInfoDelCond;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FaceInfoDelCondItem {
        private String faceLibType;

        @JsonProperty("EmployeeNoList")
        private List<EmployeeNoItem> employeeNoList;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EmployeeNoItem {
        private String employeeNo;
    }
}
