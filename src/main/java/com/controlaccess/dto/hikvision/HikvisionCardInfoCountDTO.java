package com.controlaccess.dto.hikvision;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HikvisionCardInfoCountDTO {

    @JsonProperty("CardInfoCount")
    private CardInfoCountItem cardInfoCount;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CardInfoCountItem {
        private Integer cardNumber;
    }

    public static HikvisionCardInfoCountDTO of(int count) {
        return HikvisionCardInfoCountDTO.builder()
                .cardInfoCount(new CardInfoCountItem(count))
                .build();
    }
}
