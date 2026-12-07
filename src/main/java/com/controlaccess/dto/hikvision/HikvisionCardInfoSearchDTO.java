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
public class HikvisionCardInfoSearchDTO {

    @JsonProperty("CardInfoSearch")
    private CardInfoSearchItem cardInfoSearch;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CardInfoSearchItem {
        private String searchID;
        private String responseStatusStrg;
        private Integer numOfMatches;
        private Integer totalMatches;

        @JsonProperty("CardInfo")
        private List<HikvisionCardInfoDTO.CardInfoItem> cardInfo;
    }
}
