package com.controlaccess.dto.hikvision;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HikvisionUserInfoDTO {

    private String employeeNo;
    private String name;
    private String userType;

    @JsonProperty("Valid")
    private ValidPeriod valid;

    private String doorRight;
    private String password;
    private Boolean localUIRight;
    private String gender;
    private Integer numOfFace;
    private Integer numOfFP;
    private Integer numOfCard;

    @JsonProperty("RightPlan")
    private List<Map<String, Object>> rightPlan;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ValidPeriod {
        private Boolean enable;
        private String beginTime;
        private String endTime;
        private String timeType;
    }
}
