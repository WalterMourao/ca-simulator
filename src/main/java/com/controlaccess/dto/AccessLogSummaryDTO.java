package com.controlaccess.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AccessLogSummaryDTO {
    private LocalDateTime timestamp;
    private String equipmentName;
    private String personName;
    private String status;
}
