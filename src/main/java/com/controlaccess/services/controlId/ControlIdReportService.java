package com.controlaccess.services.controlId;

import com.controlaccess.dto.controlid.ControlIdReportRequestDTO;
import com.controlaccess.dto.controlid.ControlIdReportRequestDTO.ReportColumnDTO;
import com.controlaccess.dto.controlid.ControlIdReportRequestDTO.ReportColumnFormatDTO;
import com.controlaccess.dto.controlid.ControlIdReportRequestDTO.ReportCounterDTO;
import com.controlaccess.models.Equipment;
import com.controlaccess.repositories.controlId.ControlIdObjectSchemaRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ControlIdReportService {

    private final ControlIdObjectSchemaRepository objectSchemaRepository;

    public ControlIdReportService(ControlIdObjectSchemaRepository objectSchemaRepository) {
        this.objectSchemaRepository = objectSchemaRepository;
    }

    public String generateReport(Equipment equipment, ControlIdReportRequestDTO request) {
        if (request == null || request.getObject() == null || request.getObject().trim().isEmpty()) {
            throw new IllegalArgumentException("object cannot be empty or null");
        }

        String objectType = request.getObject().trim();
        List<Map<String, Object>> records = new ArrayList<>(
                objectSchemaRepository.findWithFilter(equipment, objectType, request.getWhere())
        );

        // Ordenação
        applyOrdering(records, request.getOrder());

        String delimiter = request.getDelimiter() != null ? request.getDelimiter() : ";";
        String lineBreak = normalizeLineBreak(request.getLine_break());

        StringBuilder sb = new StringBuilder();

        // Cabeçalho
        if (request.getHeader() != null && !request.getHeader().isEmpty()) {
            sb.append(request.getHeader()).append(lineBreak);
        }

        List<ReportColumnDTO> columns = request.getColumns();
        if (columns == null || columns.isEmpty()) {
            // Caso sem colunas definidas explicitamente: gerar linhas básicas com id e nome/content
            for (Map<String, Object> record : records) {
                List<String> values = new ArrayList<>();
                for (Object v : record.values()) {
                    values.add(v != null ? v.toString() : "");
                }
                sb.append(String.join(delimiter, values)).append(lineBreak);
            }
            return sb.toString();
        }

        // Inicializar contadores por coluna
        Map<Integer, Integer> counters = new HashMap<>();
        for (int i = 0; i < columns.size(); i++) {
            ReportColumnDTO col = columns.get(i);
            if ("counter".equalsIgnoreCase(col.getType())) {
                ReportCounterDTO counterDto = col.getCounter();
                int offset = (counterDto != null && counterDto.getOffset() != null) ? counterDto.getOffset() : 0;
                counters.put(i, offset);
            }
        }

        // Processamento das linhas
        for (Map<String, Object> record : records) {
            List<String> rowValues = new ArrayList<>();

            for (int colIndex = 0; colIndex < columns.size(); colIndex++) {
                ReportColumnDTO col = columns.get(colIndex);
                String rawValue = "";

                String type = col.getType() != null ? col.getType().toLowerCase() : "object_field";
                if ("object_field".equals(type)) {
                    String field = col.getField();
                    if (field != null && record.containsKey(field)) {
                        Object val = record.get(field);
                        rawValue = val != null ? val.toString() : "";
                    }
                } else if ("counter".equals(type)) {
                    int currentCount = counters.getOrDefault(colIndex, 0);
                    rawValue = String.valueOf(currentCount);

                    ReportCounterDTO counterDto = col.getCounter();
                    int step = (counterDto != null && counterDto.getStep() != null) ? counterDto.getStep() : 1;
                    counters.put(colIndex, currentCount + step);
                } else if ("fixed".equals(type)) {
                    rawValue = col.getFixed() != null ? col.getFixed() : "";
                }

                String formattedValue = applyColumnFormat(rawValue, col.getFormat(), type);
                rowValues.add(formattedValue);
            }

            sb.append(String.join(delimiter, rowValues)).append(lineBreak);
        }

        return sb.toString();
    }

    private String applyColumnFormat(String rawValue, ReportColumnFormatDTO format, String columnType) {
        if (format == null) {
            return rawValue;
        }

        String formatted = rawValue;

        // Máscara format (%s, %d, etc.)
        if (format.getFormat() != null && !format.getFormat().trim().isEmpty()) {
            try {
                String mask = format.getFormat();
                if (mask.contains("%d") || mask.contains("%o") || mask.contains("%x")) {
                    long num = 0;
                    try {
                        num = Long.parseLong(rawValue.trim());
                    } catch (Exception ignored) {}
                    formatted = String.format(mask, num);
                } else {
                    formatted = String.format(mask, rawValue);
                }
            } catch (Exception ignored) {}
        }

        // Ajuste de largura (width), preenchimento (fill) e alinhamento (adjustment)
        if (format.getWidth() != null && format.getWidth() > 0) {
            int targetWidth = format.getWidth();
            char fillChar = (format.getFill() != null && !format.getFill().isEmpty())
                    ? format.getFill().charAt(0) : ' ';

            String adjStr = format.getAdjustment() != null ? format.getAdjustment().toString().trim() : "0";
            if ("1".equals(adjStr)) {
                // Alinhamento à esquerda (preencher à direita)
                if (formatted.length() > targetWidth) {
                    formatted = formatted.substring(0, targetWidth);
                } else if (formatted.length() < targetWidth) {
                    StringBuilder pad = new StringBuilder(formatted);
                    while (pad.length() < targetWidth) {
                        pad.append(fillChar);
                    }
                    formatted = pad.toString();
                }
            } else if ("2".equals(adjStr)) {
                // Alinhamento à direita (preencher à esquerda)
                if (formatted.length() > targetWidth) {
                    formatted = formatted.substring(formatted.length() - targetWidth);
                } else if (formatted.length() < targetWidth) {
                    StringBuilder pad = new StringBuilder();
                    while (pad.length() + formatted.length() < targetWidth) {
                        pad.append(fillChar);
                    }
                    pad.append(formatted);
                    formatted = pad.toString();
                }
            }
        }

        return formatted;
    }

    private void applyOrdering(List<Map<String, Object>> records, List<String> order) {
        if (order == null || order.size() < 2) return;

        String direction = order.get(0).toLowerCase();
        String field = order.get(1);

        boolean ascending = !"descending".equalsIgnoreCase(direction);

        records.sort((m1, m2) -> {
            Object v1 = m1.get(field);
            Object v2 = m2.get(field);

            if (v1 == null && v2 == null) return 0;
            if (v1 == null) return ascending ? -1 : 1;
            if (v2 == null) return ascending ? 1 : -1;

            int cmp;
            if (v1 instanceof Number n1 && v2 instanceof Number n2) {
                cmp = Double.compare(n1.doubleValue(), n2.doubleValue());
            } else {
                cmp = v1.toString().compareToIgnoreCase(v2.toString());
            }

            return ascending ? cmp : -cmp;
        });
    }

    private String normalizeLineBreak(String lb) {
        if (lb == null || lb.isEmpty()) return "\r\n";
        if ("\\r\\n".equals(lb)) return "\r\n";
        if ("\\n".equals(lb)) return "\n";
        return lb;
    }
}
