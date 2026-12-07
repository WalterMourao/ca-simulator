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
public class HikvisionUserInfoSearchCondDTO {

    @JsonProperty("UserInfoSearchCond")
    private UserInfoSearchCond userInfoSearchCond;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class UserInfoSearchCond {
        private String searchID;
        private Integer searchResultPosition;
        private Integer maxResults;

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
