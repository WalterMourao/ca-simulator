package com.controlaccess.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentImportSummary {
    private int totalProcessed;
    private int successCount;
    private int errorCount;
    
    @Builder.Default
    private List<String> errors = new ArrayList<>();

    public boolean isSuccess() {
        return errorCount == 0 && successCount > 0;
    }
}
