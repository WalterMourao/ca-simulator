package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.controlId.AccessRuleTimeZone;
import com.controlaccess.util.EquipmentSchemaHelper;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class AccessRuleTimeZoneSchemaRepository {

    private final JdbcTemplate jdbcTemplate;

    public AccessRuleTimeZoneSchemaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<AccessRuleTimeZone> rowMapper = (rs, rowNum) -> {
        AccessRuleTimeZone artz = new AccessRuleTimeZone();
        artz.setId(rs.getLong("id"));
        artz.setAccessRuleId(rs.getLong("access_rule_id"));
        artz.setTimeZoneId(rs.getLong("time_zone_id"));
        return artz;
    };

    public List<AccessRuleTimeZone> findAll(Equipment equipment) {
        if (equipment == null || equipment.getId() == null) {
            throw new IllegalArgumentException("Equipamento inválido para busca de vínculos regra-horário.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rule_time_zones");
        String sql = "SELECT id, access_rule_id, time_zone_id FROM " + table + " ORDER BY id";
        return jdbcTemplate.query(sql, rowMapper);
    }

    public List<AccessRuleTimeZone> findByAccessRuleId(Equipment equipment, Long accessRuleId) {
        if (equipment == null || equipment.getId() == null || accessRuleId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para busca por accessRuleId.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rule_time_zones");
        String sql = "SELECT id, access_rule_id, time_zone_id FROM " + table + " WHERE access_rule_id = ? ORDER BY id";
        return jdbcTemplate.query(sql, rowMapper, accessRuleId);
    }

    public List<AccessRuleTimeZone> findByTimeZoneId(Equipment equipment, Long timeZoneId) {
        if (equipment == null || equipment.getId() == null || timeZoneId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para busca por timeZoneId.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rule_time_zones");
        String sql = "SELECT id, access_rule_id, time_zone_id FROM " + table + " WHERE time_zone_id = ? ORDER BY id";
        return jdbcTemplate.query(sql, rowMapper, timeZoneId);
    }

    public Optional<AccessRuleTimeZone> findById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para busca de vínculo por id.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rule_time_zones");
        String sql = "SELECT id, access_rule_id, time_zone_id FROM " + table + " WHERE id = ?";
        try {
            AccessRuleTimeZone artz = jdbcTemplate.queryForObject(sql, rowMapper, id);
            return Optional.ofNullable(artz);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public AccessRuleTimeZone save(Equipment equipment, AccessRuleTimeZone artz) {
        if (equipment == null || equipment.getId() == null || artz == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para salvar vínculo regra-horário.");
        }
        if (artz.getAccessRuleId() == null || artz.getTimeZoneId() == null) {
            throw new IllegalArgumentException("access_rule_id e time_zone_id são obrigatórios.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rule_time_zones");

        if (artz.getId() == null) {
            // Verificar unicidade
            String countSql = "SELECT COUNT(*) FROM " + table + " WHERE access_rule_id = ? AND time_zone_id = ?";
            Integer existing = jdbcTemplate.queryForObject(countSql, Integer.class, artz.getAccessRuleId(), artz.getTimeZoneId());
            if (existing != null && existing > 0) {
                throw new IllegalArgumentException("Vínculo entre regra de acesso e horário já existe neste equipamento.");
            }

            String sql = "INSERT INTO " + table + " (access_rule_id, time_zone_id) VALUES (?, ?)";
            KeyHolder keyHolder = new GeneratedKeyHolder();

            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setLong(1, artz.getAccessRuleId());
                ps.setLong(2, artz.getTimeZoneId());
                return ps;
            }, keyHolder);

            Number key = keyHolder.getKey();
            if (key != null) {
                artz.setId(key.longValue());
            }
        } else {
            String sql = "UPDATE " + table + " SET access_rule_id = ?, time_zone_id = ? WHERE id = ?";
            jdbcTemplate.update(sql, artz.getAccessRuleId(), artz.getTimeZoneId(), artz.getId());
        }
        return artz;
    }

    public void deleteById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para excluir vínculo regra-horário.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rule_time_zones");
        String sql = "DELETE FROM " + table + " WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    public void deleteByAccessRuleId(Equipment equipment, Long accessRuleId) {
        if (equipment == null || equipment.getId() == null || accessRuleId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para excluir por accessRuleId.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rule_time_zones");
        String sql = "DELETE FROM " + table + " WHERE access_rule_id = ?";
        jdbcTemplate.update(sql, accessRuleId);
    }

    public void deleteByTimeZoneId(Equipment equipment, Long timeZoneId) {
        if (equipment == null || equipment.getId() == null || timeZoneId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para excluir por timeZoneId.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rule_time_zones");
        String sql = "DELETE FROM " + table + " WHERE time_zone_id = ?";
        jdbcTemplate.update(sql, timeZoneId);
    }
}
