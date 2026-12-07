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
public class HikvisionUserInfoOutListDTO {

    @JsonProperty("UserInfoOutList")
    private UserInfoOutList userInfoOutList;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class UserInfoOutList {
        @JsonProperty("UserInfoOut")
        private List<UserInfoOutItem> userInfoOut;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class UserInfoOutItem {
        private String employeeNo;
        private Integer statusCode;
        private String statusString;
        private String subStatusCode;
        private Integer errorCode;
        private String errorMsg;
    }
}
