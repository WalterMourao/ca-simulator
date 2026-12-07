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
public class HikvisionUserInfoSearchDTO {

    @JsonProperty("UserInfoSearch")
    private UserInfoSearch userInfoSearch;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class UserInfoSearch {
        private String searchID;
        private String responseStatusStrg;
        private Integer numOfMatches;
        private Integer totalMatches;

        @JsonProperty("UserInfo")
        private List<HikvisionUserInfoDTO> userInfo;
    }
}
