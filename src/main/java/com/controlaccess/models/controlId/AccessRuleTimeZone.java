package com.controlaccess.models.controlId;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccessRuleTimeZone {

    private Long id;
    private Long accessRuleId;
    private Long timeZoneId;
}
