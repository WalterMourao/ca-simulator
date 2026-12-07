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
public class HikvisionFaceInfoSearchDTO {

    @JsonProperty("FaceInfoSearch")
    private FaceInfoSearchItem faceInfoSearch;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FaceInfoSearchItem {
        private String responseStatusStrg;
        private int numOfMatches;
        private int totalMatches;

        @JsonProperty("MatchList")
        private List<MatchItem> matchList;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class MatchItem {
        @JsonProperty("faceURL")
        private String faceUrl;
        @JsonProperty("FPID")
        private String fpid;
    }
}
