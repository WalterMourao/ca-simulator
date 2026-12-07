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
public class HikvisionCardInfoSearchCondDTO {

    @JsonProperty("CardInfoSearchCond")
    private CardInfoSearchCondItem cardInfoSearchCond;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CardInfoSearchCondItem {
        private String searchID;
        private Integer searchResultPosition;
        private Integer maxResults;

        @JsonProperty("EmployeeNoList")
        private List<HikvisionCardInfoDelCondDTO.EmployeeNoItem> employeeNoList;

        @JsonProperty("CardNoList")
        private List<HikvisionCardInfoDelCondDTO.CardNoItem> cardNoList;
    }
}
