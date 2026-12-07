package com.controlaccess.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentLogSession {
    private Long equipmentId;
    private String brand;
    private String startTimestamp;
    private String logFileName;
    private boolean active;
}
