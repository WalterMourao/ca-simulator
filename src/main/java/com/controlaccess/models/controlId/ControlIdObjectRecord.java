package com.controlaccess.models.controlId;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ControlIdObjectRecord {

    private Long id;
    private Long objectId;
    private String object;
    private String content;

    public Long resolveObjectId() {
        return objectId != null ? objectId : id;
    }
}
