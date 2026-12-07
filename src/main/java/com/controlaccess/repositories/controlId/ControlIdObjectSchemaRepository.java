package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.controlId.ControlIdObjectRecord;
import com.controlaccess.util.EquipmentSchemaHelper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.*;

@Repository
public class ControlIdObjectSchemaRepository {

    private static final Logger logger = LoggerFactory.getLogger(ControlIdObjectSchemaRepository.class);

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public ControlIdObjectSchemaRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    private final RowMapper<ControlIdObjectRecord> rowMapper = (rs, rowNum) -> {
        ControlIdObjectRecord record = new ControlIdObjectRecord();
        record.setId(rs.getLong("id"));
        try {
            record.setObjectId(rs.getLong("object_id"));
        } catch (Exception ignored) {
            record.setObjectId(rs.getLong("id"));
        }
        record.setObject(rs.getString("object"));
        record.setContent(rs.getString("content"));
        return record;
    };

    public ControlIdObjectRecord save(Equipment equipment, String objectType, Map<String, Object> valuesMap) {
        if (equipment == null || equipment.getId() == null) {
            throw new IllegalArgumentException("Equipamento inválido para salvar objeto.");
        }
        if (objectType == null || objectType.trim().isEmpty()) {
            throw new IllegalArgumentException("Tipo do objeto não pode ser vazio.");
        }

        Map<String, Object> data = valuesMap != null ? new LinkedHashMap<>(valuesMap) : new LinkedHashMap<>();
        Long explicitId = null;
        if (data.containsKey("id") && data.get("id") != null) {
            try {
                explicitId = Long.valueOf(data.get("id").toString());
            } catch (Exception ignored) {
            }
        }

        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "controlid_objects");

        if (explicitId != null) {
            // Verificar se já existe registro com esse object_id e tipo de objeto
            Optional<ControlIdObjectRecord> existing = findByIdAndObject(equipment, explicitId, objectType);
            if (existing.isPresent()) {
                // Atualização
                data.put("id", explicitId);
                String json;
                try {
                    json = objectMapper.writeValueAsString(data);
                } catch (Exception e) {
                    throw new IllegalArgumentException("Erro ao serializar payload JSON: " + e.getMessage(), e);
                }
                String updateSql = "UPDATE " + table + " SET content = ? WHERE object_id = ? AND object = ?";
                jdbcTemplate.update(updateSql, json, explicitId, objectType);
                return ControlIdObjectRecord.builder()
                        .id(existing.get().getId())
                        .objectId(explicitId)
                        .object(objectType)
                        .content(json)
                        .build();
            } else {
                // Inserção com id de objeto explícito (omitindo a coluna id auto-gerada da tabela)
                data.put("id", explicitId);
                String json;
                try {
                    json = objectMapper.writeValueAsString(data);
                } catch (Exception e) {
                    throw new IllegalArgumentException("Erro ao serializar payload JSON: " + e.getMessage(), e);
                }
                KeyHolder keyHolder = new GeneratedKeyHolder();
                String insertSql = "INSERT INTO " + table + " (object_id, object, content) VALUES (?, ?, ?)";
                final Long finalExplicitId = explicitId;
                jdbcTemplate.update(connection -> {
                    PreparedStatement ps = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);
                    ps.setLong(1, finalExplicitId);
                    ps.setString(2, objectType);
                    ps.setString(3, json);
                    return ps;
                }, keyHolder);

                Number key = keyHolder.getKey();
                Long generatedRowId = (key != null) ? key.longValue() : 1L;

                return ControlIdObjectRecord.builder()
                        .id(generatedRowId)
                        .objectId(explicitId)
                        .object(objectType)
                        .content(json)
                        .build();
            }
        } else {
            // Inserção com geração de ID de objeto automático independente por tipo
            Long nextObjectId = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(MAX(object_id), 0) + 1 FROM " + table + " WHERE object = ?",
                    Long.class,
                    objectType
            );
            if (nextObjectId == null) {
                nextObjectId = 1L;
            }

            data.put("id", nextObjectId);
            String json;
            try {
                json = objectMapper.writeValueAsString(data);
            } catch (Exception e) {
                throw new IllegalArgumentException("Erro ao serializar payload JSON: " + e.getMessage(), e);
            }

            KeyHolder keyHolder = new GeneratedKeyHolder();
            String insertSql = "INSERT INTO " + table + " (object_id, object, content) VALUES (?, ?, ?)";
            final Long finalNextId = nextObjectId;
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);
                ps.setLong(1, finalNextId);
                ps.setString(2, objectType);
                ps.setString(3, json);
                return ps;
            }, keyHolder);

            Number key = keyHolder.getKey();
            Long generatedRowId = (key != null) ? key.longValue() : 1L;

            return ControlIdObjectRecord.builder()
                    .id(generatedRowId)
                    .objectId(nextObjectId)
                    .object(objectType)
                    .content(json)
                    .build();
        }
    }

    public Optional<ControlIdObjectRecord> findById(Equipment equipment, Long id) {
        if (equipment == null) return Optional.empty();
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "controlid_objects");
        String sql = "SELECT id, object_id, object, content FROM " + table + " WHERE id = ?";
        try {
            ControlIdObjectRecord record = jdbcTemplate.queryForObject(sql, rowMapper, id);
            return Optional.ofNullable(record);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public Optional<ControlIdObjectRecord> findByIdAndObject(Equipment equipment, Long objectId, String objectType) {
        if (equipment == null) return Optional.empty();
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "controlid_objects");
        String sql = "SELECT id, object_id, object, content FROM " + table + " WHERE object_id = ? AND object = ?";
        try {
            ControlIdObjectRecord record = jdbcTemplate.queryForObject(sql, rowMapper, objectId, objectType);
            return Optional.ofNullable(record);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<ControlIdObjectRecord> findByObject(Equipment equipment, String objectType) {
        if (equipment == null) return Collections.emptyList();
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "controlid_objects");
        String sql = "SELECT id, object_id, object, content FROM " + table + " WHERE object = ? ORDER BY object_id, id";
        return jdbcTemplate.query(sql, rowMapper, objectType);
    }

    public List<ControlIdObjectRecord> findAll(Equipment equipment) {
        if (equipment == null) return Collections.emptyList();
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "controlid_objects");
        String sql = "SELECT id, object_id, object, content FROM " + table + " ORDER BY id";
        return jdbcTemplate.query(sql, rowMapper);
    }

    public List<Map<String, Object>> findWithFilter(Equipment equipment, String objectType, Map<String, Object> whereCriteria) {
        List<ControlIdObjectRecord> records = findByObject(equipment, objectType);
        if (records.isEmpty()) return Collections.emptyList();

        List<Map<String, Object>> result = new ArrayList<>();
        for (ControlIdObjectRecord record : records) {
            try {
                Map<String, Object> itemMap = objectMapper.readValue(record.getContent(), new TypeReference<Map<String, Object>>() {});
                itemMap.put("id", record.resolveObjectId());

                if (matchesWhere(itemMap, whereCriteria, objectType)) {
                    result.add(itemMap);
                }
            } catch (Exception e) {
                logger.warn("Erro ao deserializar content para registro {}: {}", record.getId(), e.getMessage());
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private boolean matchesWhere(Map<String, Object> item, Map<String, Object> where, String objectType) {
        if (where == null || where.isEmpty()) return true;

        Object objectWhere = where.get(objectType);
        Map<String, Object> criteria = (objectWhere instanceof Map) ? (Map<String, Object>) objectWhere : where;

        for (Map.Entry<String, Object> entry : criteria.entrySet()) {
            String key = entry.getKey();
            Object expected = entry.getValue();
            if (expected == null) continue;

            Object actual = item.get(key);
            if (actual == null) return false;

            // Comparação tolerante de String / Number
            if (!String.valueOf(actual).equals(String.valueOf(expected))) {
                return false;
            }
        }
        return true;
    }

    public int updateContent(Equipment equipment, Long objectId, String objectType, Map<String, Object> newValues) {
        Optional<ControlIdObjectRecord> existing = findByIdAndObject(equipment, objectId, objectType);
        if (existing.isEmpty()) return 0;

        try {
            Map<String, Object> currentMap = objectMapper.readValue(existing.get().getContent(), new TypeReference<Map<String, Object>>() {});
            currentMap.putAll(newValues);
            currentMap.put("id", objectId);

            String updatedJson = objectMapper.writeValueAsString(currentMap);
            String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "controlid_objects");
            String sql = "UPDATE " + table + " SET content = ? WHERE object_id = ? AND object = ?";
            return jdbcTemplate.update(sql, updatedJson, objectId, objectType);
        } catch (Exception e) {
            logger.error("Erro ao atualizar objeto {} ID {}: {}", objectType, objectId, e.getMessage());
            return 0;
        }
    }

    public int deleteById(Equipment equipment, Long id) {
        if (equipment == null) return 0;
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "controlid_objects");
        String sql = "DELETE FROM " + table + " WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }

    public int deleteByIdAndObject(Equipment equipment, Long objectId, String objectType) {
        if (equipment == null) return 0;
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "controlid_objects");
        String sql = "DELETE FROM " + table + " WHERE object_id = ? AND object = ?";
        return jdbcTemplate.update(sql, objectId, objectType);
    }

    public int deleteByObjectAndFilter(Equipment equipment, String objectType, Map<String, Object> whereCriteria) {
        List<Map<String, Object>> matching = findWithFilter(equipment, objectType, whereCriteria);
        int deleted = 0;
        for (Map<String, Object> item : matching) {
            Object idVal = item.get("id");
            if (idVal != null) {
                Long id = Long.valueOf(idVal.toString());
                deleted += deleteByIdAndObject(equipment, id, objectType);
            }
        }
        return deleted;
    }
}
