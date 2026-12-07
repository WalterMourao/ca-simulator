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
public class HikvisionAuthResponseStatus {

    private String requestURL;

    @Builder.Default
    private int statusCode = 4;

    @Builder.Default
    private String statusString = "Invalid Operation";

    @Builder.Default
    private String subStatusCode = "badAuthorization";

    @Builder.Default
    private long errorCode = 0x40000003L;

    @Builder.Default
    private String errorMsg = "authentication failed";

    @Builder.Default
    private String lockStatus = "unlock";

    private Integer retryTimes;

    private Integer resLockTime;
}
