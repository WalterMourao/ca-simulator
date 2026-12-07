package com.controlaccess.models.hikvision;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HikvisionObjectRecord {

    private Long id;
    private String object;
    private String content;
}
