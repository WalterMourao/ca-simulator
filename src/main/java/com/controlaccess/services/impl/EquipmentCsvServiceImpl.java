package com.controlaccess.services.impl;

import com.controlaccess.dto.EquipmentImportSummary;
import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.EquipmentCsvService;
import com.controlaccess.services.EquipmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class EquipmentCsvServiceImpl implements EquipmentCsvService {

    private final EquipmentRepository equipmentRepository;
    private final EquipmentService equipmentService;

    @Override
    public void exportEquipmentsToCsv(OutputStream outputStream) {
        List<Equipment> equipments = equipmentService.findAllActive();
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8))) {
            writer.write("name,port,type,brand");
            writer.newLine();

            for (Equipment eq : equipments) {
                String safeName = escapeCsv(eq.getName());
                String port = String.valueOf(eq.getPort());
                String type = eq.getType() != null ? eq.getType().name() : "";
                String brand = eq.getBrand() != null ? eq.getBrand().name() : "";

                writer.write(String.format("%s,%s,%s,%s", safeName, port, type, brand));
                writer.newLine();
            }
            writer.flush();
        } catch (IOException e) {
            log.error("Erro ao exportar equipamentos para CSV", e);
            throw new RuntimeException("Erro ao gerar arquivo CSV", e);
        }
    }

    @Override
    public EquipmentImportSummary importEquipmentsFromCsv(InputStream inputStream) {
        EquipmentImportSummary summary = new EquipmentImportSummary();
        List<String> errorMessages = new ArrayList<>();
        summary.setErrors(errorMessages);

        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    lines.add(line);
                }
            }
        } catch (IOException e) {
            log.error("Erro ao ler arquivo CSV de entrada", e);
            errorMessages.add("Falha ao ler o conteúdo do arquivo CSV.");
            summary.setErrorCount(1);
            return summary;
        }

        if (lines.isEmpty()) {
            errorMessages.add("O arquivo CSV está vazio.");
            summary.setErrorCount(1);
            return summary;
        }

        String headerLine = lines.get(0);
        String delimiter = detectDelimiter(headerLine);
        List<String> headers = parseCsvLine(headerLine, delimiter);

        int nameIdx = findHeaderIndex(headers, "name", "nome");
        int portIdx = findHeaderIndex(headers, "port", "porta");
        int typeIdx = findHeaderIndex(headers, "type", "tipo");
        int brandIdx = findHeaderIndex(headers, "brand", "marca");

        if (nameIdx == -1 || portIdx == -1 || typeIdx == -1 || brandIdx == -1) {
            errorMessages.add("Cabeçalho CSV inválido. Colunas esperadas: name, port, type, brand");
            summary.setErrorCount(1);
            return summary;
        }

        if (lines.size() == 1) {
            errorMessages.add("O arquivo CSV contém apenas a linha de cabeçalho, sem registros de dados.");
            summary.setErrorCount(1);
            return summary;
        }

        Set<Integer> portsInCurrentBatch = new HashSet<>();
        List<Equipment> validEquipmentsToSave = new ArrayList<>();

        int totalDataLines = lines.size() - 1;
        summary.setTotalProcessed(totalDataLines);

        for (int i = 1; i < lines.size(); i++) {
            int lineNumber = i + 1;
            String dataLine = lines.get(i);
            List<String> tokens = parseCsvLine(dataLine, delimiter);

            if (tokens.size() <= Math.max(Math.max(nameIdx, portIdx), Math.max(typeIdx, brandIdx))) {
                errorMessages.add(String.format("Linha %d: Número insuficiente de colunas.", lineNumber));
                continue;
            }

            String name = tokens.get(nameIdx).trim();
            String portStr = tokens.get(portIdx).trim();
            String typeStr = tokens.get(typeIdx).trim();
            String brandStr = tokens.get(brandIdx).trim();

            if (name.isEmpty()) {
                errorMessages.add(String.format("Linha %d: O nome do equipamento é obrigatório.", lineNumber));
                continue;
            }

            Integer port;
            try {
                port = Integer.parseInt(portStr);
            } catch (NumberFormatException e) {
                errorMessages.add(String.format("Linha %d: Porta inválida '%s'. Deve ser um número inteiro.", lineNumber, portStr));
                continue;
            }

            if (port < 1024 || port > 65535) {
                errorMessages.add(String.format("Linha %d: Porta %d fora da faixa permitida (1024 a 65535).", lineNumber, port));
                continue;
            }

            if (portsInCurrentBatch.contains(port)) {
                errorMessages.add(String.format("Linha %d: Porta %d duplicada dentro do próprio arquivo CSV.", lineNumber, port));
                continue;
            }

            if (equipmentRepository.findByPort(port).isPresent()) {
                errorMessages.add(String.format("Linha %d: Porta %d já está em uso por outro equipamento no sistema.", lineNumber, port));
                continue;
            }

            EquipmentType type = null;
            for (EquipmentType et : EquipmentType.values()) {
                if (et.name().equalsIgnoreCase(typeStr) || et.getDescription().equalsIgnoreCase(typeStr)) {
                    type = et;
                    break;
                }
            }
            if (type == null) {
                errorMessages.add(String.format("Linha %d: Tipo de equipamento inválido '%s'.", lineNumber, typeStr));
                continue;
            }

            EquipmentBrand brand = null;
            for (EquipmentBrand eb : EquipmentBrand.values()) {
                if (eb.name().equalsIgnoreCase(brandStr) || eb.getDescription().equalsIgnoreCase(brandStr)) {
                    brand = eb;
                    break;
                }
            }
            if (brand == null) {
                errorMessages.add(String.format("Linha %d: Marca de equipamento inválida '%s'.", lineNumber, brandStr));
                continue;
            }

            portsInCurrentBatch.add(port);
            Equipment equipment = new Equipment();
            equipment.setName(name);
            equipment.setPort(port);
            equipment.setType(type);
            equipment.setBrand(brand);
            equipment.setActive(true);

            validEquipmentsToSave.add(equipment);
        }

        for (Equipment eq : validEquipmentsToSave) {
            try {
                equipmentService.saveEquipment(eq);
            } catch (Exception ex) {
                log.error("Erro ao salvar equipamento importado: {}", eq.getName(), ex);
                errorMessages.add(String.format("Erro ao persistir equipamento '%s' (Porta %d): %s", eq.getName(), eq.getPort(), ex.getMessage()));
            }
        }

        int successCount = validEquipmentsToSave.size() - (errorMessages.size() - (totalDataLines - validEquipmentsToSave.size()));
        summary.setSuccessCount(Math.max(0, validEquipmentsToSave.size()));
        summary.setErrorCount(errorMessages.size());

        return summary;
    }

    private String detectDelimiter(String line) {
        if (line.contains(";") && !line.contains(",")) {
            return ";";
        }
        return ",";
    }

    private int findHeaderIndex(List<String> headers, String... candidates) {
        for (int i = 0; i < headers.size(); i++) {
            String h = headers.get(i).trim().toLowerCase();
            for (String c : candidates) {
                if (h.equalsIgnoreCase(c)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private List<String> parseCsvLine(String line, String delimiter) {
        List<String> result = new ArrayList<>();
        if (line == null || line.isEmpty()) {
            return result;
        }

        char delim = delimiter.charAt(0);
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    sb.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == delim && !inQuotes) {
                result.add(sb.toString().trim());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        result.add(sb.toString().trim());
        return result;
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains(";") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
