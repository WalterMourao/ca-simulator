package com.controlaccess.repositories.hikvision;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.hikvision.HikvisionObjectRecord;
import com.controlaccess.util.EquipmentSchemaHelper;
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
public class HikvisionObjectSchemaRepository {

    private static final Logger logger = LoggerFactory.getLogger(HikvisionObjectSchemaRepository.class);

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public HikvisionObjectSchemaRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    private final RowMapper<HikvisionObjectRecord> rowMapper = (rs, rowNum) -> {
        HikvisionObjectRecord record = new HikvisionObjectRecord();
        record.setId(rs.getLong("id"));
        record.setObject(rs.getString("object"));
        record.setContent(rs.getString("content"));
        return record;
    };

    public HikvisionObjectRecord save(Equipment equipment, String objectType, Map<String, Object> valuesMap) {
        if (equipment == null || equipment.getId() == null) {
            throw new IllegalArgumentException("Equipamento inválido para salvar objeto Hikvision.");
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

        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "hikvision_objects");

        if (explicitId != null) {
            Optional<HikvisionObjectRecord> existing = findByIdAndObject(equipment, explicitId, objectType);
            String json;
            try {
                json = objectMapper.writeValueAsString(data);
            } catch (Exception e) {
                throw new RuntimeException("Erro ao serializar objeto Hikvision para JSON", e);
            }

            if (existing.isPresent()) {
                String updateSql = "UPDATE " + table + " SET content = ? WHERE id = ? AND object = ?";
                jdbcTemplate.update(updateSql, json, explicitId, objectType);
                return HikvisionObjectRecord.builder().id(explicitId).object(objectType).content(json).build();
            } else {
                try {
                    String insertWithIdSql = "INSERT INTO " + table + " (id, object, content) VALUES (?, ?, ?)";
                    jdbcTemplate.update(insertWithIdSql, explicitId, objectType, json);
                } catch (Exception e) {
                    String insertWithoutIdSql = "INSERT INTO " + table + " (object, content) VALUES (?, ?)";
                    jdbcTemplate.update(insertWithoutIdSql, objectType, json);
                }
                return HikvisionObjectRecord.builder().id(explicitId).object(objectType).content(json).build();
            }
        }

        String jsonWithoutId;
        try {
            jsonWithoutId = objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            throw new RuntimeException("Erro ao serializar objeto Hikvision para JSON", e);
        }

        String insertSql = "INSERT INTO " + table + " (object, content) VALUES (?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, objectType);
            ps.setString(2, jsonWithoutId);
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        Long generatedId = key != null ? key.longValue() : null;

        if (generatedId != null && !data.containsKey("id")) {
            data.put("id", generatedId);
            try {
                String finalJson = objectMapper.writeValueAsString(data);
                String updateSql = "UPDATE " + table + " SET content = ? WHERE id = ?";
                jdbcTemplate.update(updateSql, finalJson, generatedId);
                return HikvisionObjectRecord.builder().id(generatedId).object(objectType).content(finalJson).build();
            } catch (Exception e) {
                logger.warn("Aviso ao persistir id gerado no content JSON: {}", e.getMessage());
            }
        }

        return HikvisionObjectRecord.builder().id(generatedId).object(objectType).content(jsonWithoutId).build();
    }

    public Optional<HikvisionObjectRecord> findById(Equipment equipment, Long id) {
        if (equipment == null) return Optional.empty();
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "hikvision_objects");
        String sql = "SELECT id, object, content FROM " + table + " WHERE id = ?";
        try {
            HikvisionObjectRecord record = jdbcTemplate.queryForObject(sql, rowMapper, id);
            return Optional.ofNullable(record);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public Optional<HikvisionObjectRecord> findByIdAndObject(Equipment equipment, Long id, String objectType) {
        if (equipment == null) return Optional.empty();
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "hikvision_objects");
        String sql = "SELECT id, object, content FROM " + table + " WHERE id = ? AND object = ?";
        try {
            HikvisionObjectRecord record = jdbcTemplate.queryForObject(sql, rowMapper, id, objectType);
            return Optional.ofNullable(record);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<HikvisionObjectRecord> findByObject(Equipment equipment, String objectType) {
        if (equipment == null) return Collections.emptyList();
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "hikvision_objects");
        String sql = "SELECT id, object, content FROM " + table + " WHERE object = ? ORDER BY id";
        return jdbcTemplate.query(sql, rowMapper, objectType);
    }

    public List<HikvisionObjectRecord> findAll(Equipment equipment) {
        if (equipment == null) return Collections.emptyList();
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "hikvision_objects");
        String sql = "SELECT id, object, content FROM " + table + " ORDER BY id";
        return jdbcTemplate.query(sql, rowMapper);
    }

    public int deleteById(Equipment equipment, Long id) {
        if (equipment == null) return 0;
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "hikvision_objects");
        String sql = "DELETE FROM " + table + " WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }

    public int deleteByObject(Equipment equipment, String objectType) {
        if (equipment == null) return 0;
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "hikvision_objects");
        String sql = "DELETE FROM " + table + " WHERE object = ?";
        return jdbcTemplate.update(sql, objectType);
    }
}
