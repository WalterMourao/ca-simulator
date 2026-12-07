package com.controlaccess.services;

import com.controlaccess.dto.EquipmentImportSummary;

import java.io.InputStream;
import java.io.OutputStream;

public interface EquipmentCsvService {
    
    /**
     * Exporta todos os equipamentos ativos em formato CSV para o OutputStream fornecido.
     *
     * @param outputStream Destino onde os bytes do CSV serão escritos.
     */
    void exportEquipmentsToCsv(OutputStream outputStream);

    /**
     * Importa equipamentos a partir do InputStream de um arquivo CSV.
     *
     * @param inputStream Fluxo de dados contendo o conteúdo CSV.
     * @return EquipmentImportSummary com contagens de sucesso/erro e lista detalhada de falhas.
     */
    EquipmentImportSummary importEquipmentsFromCsv(InputStream inputStream);
}
