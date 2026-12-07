package com.controlaccess.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentCsvRecord {
    private int lineNumber;
    private String name;
    private Integer port;
    private String type;
    private String brand;
}
