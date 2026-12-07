package com.controlaccess.models.controlId;

import java.util.*;

public final class ControlIdObjectSchemaDefinition {

    private static final Map<String, List<ControlIdObjectFieldDefinition>> SCHEMAS = new HashMap<>();

    static {
        // users
        SCHEMAS.put("users", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador do usuário"),
                new ControlIdObjectFieldDefinition("name", "Nome", "string", true, "Nome do usuário"),
                new ControlIdObjectFieldDefinition("registration", "Matrícula/Documento", "string", false, "Registro ou documento"),
                new ControlIdObjectFieldDefinition("password", "Senha", "string", false, "Senha em formato MD5"),
                new ControlIdObjectFieldDefinition("salt", "Salt", "string", false, "Salt da senha"),
                new ControlIdObjectFieldDefinition("user_role_id", "ID do Perfil de Usuário", "integer", false, "Perfil associado"),
                new ControlIdObjectFieldDefinition("begin_time", "Data/Hora de Início", "integer", false, "Data/Hora de início de validade em timestamp"),
                new ControlIdObjectFieldDefinition("end_time", "Data/Hora de Fim", "integer", false, "Data/Hora de fim de validade em timestamp")
        ));

        // cards
        SCHEMAS.put("cards", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador do cartão"),
                new ControlIdObjectFieldDefinition("value", "Número do Cartão", "integer", true, "Número do cartão/tag"),
                new ControlIdObjectFieldDefinition("user_id", "ID do Usuário", "integer", true, "Usuário proprietário do cartão")
        ));

        // groups
        SCHEMAS.put("groups", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador do grupo"),
                new ControlIdObjectFieldDefinition("name", "Nome do Grupo", "string", true, "Nome descritivo do grupo")
        ));

        // user_groups
        SCHEMAS.put("user_groups", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador"),
                new ControlIdObjectFieldDefinition("user_id", "ID do Usuário", "integer", true, "ID do usuário"),
                new ControlIdObjectFieldDefinition("group_id", "ID do Grupo", "integer", true, "ID do grupo")
        ));

        // time_zones
        SCHEMAS.put("time_zones", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador do horário"),
                new ControlIdObjectFieldDefinition("name", "Nome do Horário", "string", true, "Nome descritivo da faixa de horário")
        ));

        // time_spans
        SCHEMAS.put("time_spans", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador do intervalo"),
                new ControlIdObjectFieldDefinition("time_zone_id", "ID do Horário", "integer", true, "Horário pai"),
                new ControlIdObjectFieldDefinition("start", "Início (segundos)", "integer", true, "Início do período em segundos (0-86400)"),
                new ControlIdObjectFieldDefinition("end", "Fim (segundos)", "integer", true, "Fim do período em segundos (0-86400)"),
                new ControlIdObjectFieldDefinition("sun", "Domingo (0/1)", "integer", false, "Ativo no domingo"),
                new ControlIdObjectFieldDefinition("mon", "Segunda (0/1)", "integer", false, "Ativo na segunda-feira"),
                new ControlIdObjectFieldDefinition("tue", "Terça (0/1)", "integer", false, "Ativo na terça-feira"),
                new ControlIdObjectFieldDefinition("wed", "Quarta (0/1)", "integer", false, "Ativo na quarta-feira"),
                new ControlIdObjectFieldDefinition("thu", "Quinta (0/1)", "integer", false, "Ativo na quinta-feira"),
                new ControlIdObjectFieldDefinition("fri", "Sexta (0/1)", "integer", false, "Ativo na sexta-feira"),
                new ControlIdObjectFieldDefinition("sat", "Sábado (0/1)", "integer", false, "Ativo no sábado"),
                new ControlIdObjectFieldDefinition("hol1", "Feriado 1 (0/1)", "integer", false, "Ativo no feriado 1"),
                new ControlIdObjectFieldDefinition("hol2", "Feriado 2 (0/1)", "integer", false, "Ativo no feriado 2"),
                new ControlIdObjectFieldDefinition("hol3", "Feriado 3 (0/1)", "integer", false, "Ativo no feriado 3")
        ));

        // access_rules
        SCHEMAS.put("access_rules", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador da regra"),
                new ControlIdObjectFieldDefinition("name", "Nome da Regra", "string", true, "Nome descritivo da regra"),
                new ControlIdObjectFieldDefinition("type", "Tipo (0=Liberado, 1=Bloqueado)", "integer", false, "Tipo de validação da regra"),
                new ControlIdObjectFieldDefinition("priority", "Prioridade", "integer", false, "Prioridade de execução da regra")
        ));

        // group_access_rules
        SCHEMAS.put("group_access_rules", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador"),
                new ControlIdObjectFieldDefinition("group_id", "ID do Grupo", "integer", true, "ID do grupo"),
                new ControlIdObjectFieldDefinition("access_rule_id", "ID da Regra de Acesso", "integer", true, "ID da regra")
        ));

        // access_rule_time_zones
        SCHEMAS.put("access_rule_time_zones", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador"),
                new ControlIdObjectFieldDefinition("access_rule_id", "ID da Regra de Acesso", "integer", true, "ID da regra"),
                new ControlIdObjectFieldDefinition("time_zone_id", "ID do Horário", "integer", true, "ID do horário")
        ));

        // holidays
        SCHEMAS.put("holidays", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador do feriado"),
                new ControlIdObjectFieldDefinition("name", "Nome do Feriado", "string", true, "Nome do feriado"),
                new ControlIdObjectFieldDefinition("day", "Dia", "integer", true, "Dia do mês (1-31)"),
                new ControlIdObjectFieldDefinition("month", "Mês", "integer", true, "Mês do ano (1-12)"),
                new ControlIdObjectFieldDefinition("year", "Ano", "integer", false, "Ano específico ou 0 para anual")
        ));

        // qrcodes
        SCHEMAS.put("qrcodes", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador"),
                new ControlIdObjectFieldDefinition("content", "Conteúdo do QRCode", "string", true, "Texto ou token do QRCode"),
                new ControlIdObjectFieldDefinition("user_id", "ID do Usuário", "integer", true, "Usuário associado")
        ));

        // templates
        SCHEMAS.put("templates", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador da biometria"),
                new ControlIdObjectFieldDefinition("user_id", "ID do Usuário", "integer", true, "ID do usuário"),
                new ControlIdObjectFieldDefinition("finger_type", "Dedo/Tipo", "integer", false, "Identificação do dedo"),
                new ControlIdObjectFieldDefinition("template", "Template Biométrico", "string", true, "Hash/base64 do template")
        ));

        // devices
        SCHEMAS.put("devices", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador do dispositivo"),
                new ControlIdObjectFieldDefinition("name", "Nome do Dispositivo", "string", true, "Nome do leitor/dispositivo"),
                new ControlIdObjectFieldDefinition("ip", "Endereço IP", "string", false, "IP do dispositivo")
        ));

        // catra_infos
        SCHEMAS.put("catra_infos", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador"),
                new ControlIdObjectFieldDefinition("direction", "Direção (0/1)", "integer", false, "Sentido de giro da catraca")
        ));

        // access_logs
        SCHEMAS.put("access_logs", Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador do log"),
                new ControlIdObjectFieldDefinition("time", "Timestamp", "integer", false, "Momento do acesso"),
                new ControlIdObjectFieldDefinition("event", "Código do Evento", "integer", false, "Código do evento de acesso"),
                new ControlIdObjectFieldDefinition("user_id", "ID do Usuário", "integer", false, "Usuário identificado")
        ));
    }

    private ControlIdObjectSchemaDefinition() {
    }

    public static List<ControlIdObjectFieldDefinition> getFieldsForObject(String objectType) {
        if (objectType == null) return Collections.emptyList();
        String normalized = objectType.trim().toLowerCase();
        List<ControlIdObjectFieldDefinition> list = SCHEMAS.get(normalized);
        if (list != null) {
            return list;
        }
        // Fallback genérico para outros objetos da documentação oficial
        return Arrays.asList(
                new ControlIdObjectFieldDefinition("id", "ID", "integer", false, "Identificador numérico do registro"),
                new ControlIdObjectFieldDefinition("name", "Nome", "string", false, "Nome ou descrição"),
                new ControlIdObjectFieldDefinition("value", "Valor", "string", false, "Valor principal do objeto")
        );
    }

    public static Set<String> getAllowedFieldsForObject(String objectType) {
        List<ControlIdObjectFieldDefinition> fields = getFieldsForObject(objectType);
        Set<String> set = new HashSet<>();
        for (ControlIdObjectFieldDefinition f : fields) {
            set.add(f.getName());
        }
        // "id" sempre permitido
        set.add("id");
        return set;
    }

    public static boolean hasExplicitSchema(String objectType) {
        if (objectType == null) return false;
        return SCHEMAS.containsKey(objectType.trim().toLowerCase());
    }

    public static Map<String, List<ControlIdObjectFieldDefinition>> getAllSchemas() {
        return Collections.unmodifiableMap(SCHEMAS);
    }

    public static Optional<String> validatePayloadKeys(String objectType, Map<String, Object> valuesMap) {
        if (objectType == null || !ControlIdObjectCatalog.isValidObject(objectType)) {
            return Optional.of("Objeto inválido ou não suportado: " + objectType);
        }
        if (valuesMap == null || valuesMap.isEmpty()) {
            return Optional.empty();
        }

        // Se o objeto tiver schema específico configurado, validar que todas as chaves estão no conjunto permitido
        if (hasExplicitSchema(objectType)) {
            Set<String> allowed = getAllowedFieldsForObject(objectType);
            for (String key : valuesMap.keySet()) {
                if (!allowed.contains(key)) {
                    return Optional.of("Campo não permitido para o objeto '" + objectType + "': '" + key + "'");
                }
            }
        }
        return Optional.empty();
    }
}
