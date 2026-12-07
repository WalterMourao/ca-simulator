package com.controlaccess.dto.hikvision;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HikvisionResponseStatusDTO {

    private String requestURL;
    private Integer statusCode;
    private String statusString;
    private String subStatusCode;
    private Integer errorCode;
    private String errorMsg;

    public static HikvisionResponseStatusDTO ok() {
        return ok(null);
    }

    public static HikvisionResponseStatusDTO ok(String requestURL) {
        return HikvisionResponseStatusDTO.builder()
                .requestURL(requestURL)
                .statusCode(1)
                .statusString("OK")
                .subStatusCode("ok")
                .build();
    }

    public static HikvisionResponseStatusDTO badParameters(String msg) {
        return HikvisionResponseStatusDTO.builder()
                .statusCode(4)
                .statusString("Invalid Operation")
                .subStatusCode("badParameters")
                .errorMsg(msg != null ? msg : "Parameter Error")
                .build();
    }

    public static HikvisionResponseStatusDTO notFound(String msg) {
        return HikvisionResponseStatusDTO.builder()
                .statusCode(4)
                .statusString("Invalid Operation")
                .subStatusCode("notFound")
                .errorMsg(msg != null ? msg : "Device or resource not found")
                .build();
    }
}
