package com.controlaccess.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para manipulação manual de estados de portas, catracas e relés
 * a partir das telas do CRUD de equipamentos.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentStateUpdateDTO {

    /**
     * Tipo do atuador/dispositivo a ser alterado:
     * DOOR, SEC_BOX, TURNSTILE, COLLECTOR, RELAY, RESET
     */
    private String targetType;

    /**
     * Identificador do alvo (número da porta, ID do SecBox ou número do relé).
     */
    private Long targetId;

    /**
     * Valor do novo estado (ex: "true", "false", "clockwise", "anticlockwise", "both", "none").
     */
    private String stateValue;
}
