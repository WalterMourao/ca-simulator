package com.controlaccess.dto.hikvision;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HikvisionFaceInfoSearchCondDTO {

    @JsonProperty("FaceInfoSearchCond")
    private FaceInfoSearchCondItem faceInfoSearchCond;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FaceInfoSearchCondItem {
        private String searchID;
        @Builder.Default
        private int searchResultPosition = 0;
        @Builder.Default
        private int maxResults = 30;
        @JsonProperty("FPID")
        private String fpid;
        private String faceLibType;
    }
}
