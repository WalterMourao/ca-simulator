package com.controlaccess.models.hikvision;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HikvisionDoorState {

    private Integer doorId;
    private String doorName;
    /**
     * 1 - sleepy (repouso)
     * 2 - remain open (sempre aberta)
     * 3 - remain closed (sempre fechada)
     * 4 - open or closed (normal/em controle)
     */
    private Integer status;
    private String lastCommand;
    private LocalDateTime updatedAt;
}
