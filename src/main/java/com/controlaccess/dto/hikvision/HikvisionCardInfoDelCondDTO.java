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
public class HikvisionCardInfoDelCondDTO {

    @JsonProperty("CardInfoDelCond")
    private CardInfoDelCondItem cardInfoDelCond;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CardInfoDelCondItem {
        @JsonProperty("EmployeeNoList")
        private List<EmployeeNoItem> employeeNoList;

        @JsonProperty("CardNoList")
        private List<CardNoItem> cardNoList;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmployeeNoItem {
        private String employeeNo;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CardNoItem {
        private String cardNo;
    }
}
