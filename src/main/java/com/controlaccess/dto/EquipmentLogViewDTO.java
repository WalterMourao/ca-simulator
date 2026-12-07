package com.controlaccess.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentLogViewDTO {
    private Long equipmentId;
    private String equipmentName;
    private String brand;
    private boolean simulationRunning;
    private List<String> logLines;
    private int totalLinesCount;
    private String logFileName;
    private boolean autoRefreshEnabled;
}
