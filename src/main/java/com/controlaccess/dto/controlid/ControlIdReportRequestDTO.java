package com.controlaccess.dto.controlid;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ControlIdReportRequestDTO {

    @NotBlank(message = "object cannot be empty or null")
    private String object;

    private String file_name;
    private String delimiter;
    private String header;
    private String line_break;
    private List<String> order;
    private Map<String, Object> where;
    private String join;
    private List<ReportColumnDTO> columns;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ReportColumnDTO {
        private String type;
        private String object;
        private String field;
        private String fixed;
        private ReportCounterDTO counter;
        private ReportColumnFormatDTO format;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ReportCounterDTO {
        @Builder.Default
        private Integer offset = 0;
        @Builder.Default
        private Integer step = 1;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ReportColumnFormatDTO {
        private Object adjustment;
        private String fill;
        private String format;
        private Integer width;
    }
}
