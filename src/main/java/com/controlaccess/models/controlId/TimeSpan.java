package com.controlaccess.models.controlId;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimeSpan {

    private Long id;
    private Long timeZoneId;
    private Integer start;
    private Integer end;
    private Integer sun;
    private Integer mon;
    private Integer tue;
    private Integer wed;
    private Integer thu;
    private Integer fri;
    private Integer sat;
    private Integer hol1;
    private Integer hol2;
    private Integer hol3;
}
