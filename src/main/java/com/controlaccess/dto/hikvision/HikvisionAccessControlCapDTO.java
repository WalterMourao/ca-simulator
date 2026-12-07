package com.controlaccess.dto.hikvision;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HikvisionAccessControlCapDTO {

    @JsonProperty("AccessControlCap")
    private AccessControlCap accessControlCap;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AccessControlCap {
        @Builder.Default
        private Integer maxPeopleRecordNum = 6000;
        @Builder.Default
        private Integer maxCardRecordNum = 10000;
        @Builder.Default
        private Integer maxFaceRecordNum = 6000;

        @JsonProperty("employeeNo")
        private Map<String, Object> employeeNo;

        @JsonProperty("name")
        private Map<String, Object> name;

        @JsonProperty("userType")
        private Map<String, Object> userType;
    }

    public static HikvisionAccessControlCapDTO defaultCapabilities() {
        return HikvisionAccessControlCapDTO.builder()
                .accessControlCap(AccessControlCap.builder()
                        .maxPeopleRecordNum(6000)
                        .maxCardRecordNum(10000)
                        .maxFaceRecordNum(6000)
                        .employeeNo(Map.of("@min", 1, "@max", 32))
                        .name(Map.of("@min", 1, "@max", 32))
                        .userType(Map.of("@opt", "normal,visitor,blackList"))
                        .build())
                .build();
    }
}
