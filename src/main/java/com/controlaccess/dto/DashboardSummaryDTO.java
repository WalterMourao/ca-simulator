package com.controlaccess.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryDTO {
    private Integer totalEquipment;
    private Integer onlineEquipment;
    private Integer offlineEquipment;
    private List<AccessLogSummaryDTO> recentAccessLogs;
    private List<EquipmentSimulationStatusDTO> simulationStatuses;
}
