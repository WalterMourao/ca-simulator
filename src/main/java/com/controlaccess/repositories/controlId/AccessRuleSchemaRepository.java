package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.controlId.AccessRule;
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
public class AccessRuleSchemaRepository {

    private final JdbcTemplate jdbcTemplate;

    public AccessRuleSchemaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<AccessRule> accessRuleRowMapper = (rs, rowNum) -> {
        AccessRule rule = new AccessRule();
        rule.setId(rs.getLong("id"));
        rule.setName(rs.getString("name"));
        rule.setType(rs.getInt("type"));
        rule.setPriority(rs.getInt("priority"));
        rule.setApiPayload(rs.getString("api_payload"));
        return rule;
    };

    public List<AccessRule> findAll(Equipment equipment) {
        if (equipment == null || equipment.getId() == null) {
            throw new IllegalArgumentException("Equipamento inválido para busca de regras de acesso.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rules");
        String sql = "SELECT id, name, type, priority, api_payload FROM " + table + " ORDER BY id";
        return jdbcTemplate.query(sql, accessRuleRowMapper);
    }

    public Optional<AccessRule> findById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para busca de regra de acesso por id.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rules");
        String sql = "SELECT id, name, type, priority, api_payload FROM " + table + " WHERE id = ?";
        try {
            AccessRule rule = jdbcTemplate.queryForObject(sql, accessRuleRowMapper, id);
            return Optional.ofNullable(rule);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public AccessRule save(Equipment equipment, AccessRule rule) {
        if (equipment == null || equipment.getId() == null || rule == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para salvar regra de acesso.");
        }
        if (rule.getName() == null || rule.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Nome da regra de acesso é obrigatório.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rules");
        String payload = rule.getApiPayload() != null ? rule.getApiPayload() : "{}";
        int type = rule.getType() != null ? rule.getType() : 0;
        int priority = rule.getPriority() != null ? rule.getPriority() : 0;

        if (rule.getId() == null) {
            String sql = "INSERT INTO " + table + " (name, type, priority, api_payload) VALUES (?, ?, ?, ?)";
            KeyHolder keyHolder = new GeneratedKeyHolder();

            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, rule.getName());
                ps.setInt(2, type);
                ps.setInt(3, priority);
                ps.setString(4, payload);
                return ps;
            }, keyHolder);

            Number key = keyHolder.getKey();
            if (key != null) {
                rule.setId(key.longValue());
            }
        } else {
            if (existsById(equipment, rule.getId())) {
                String sql = "UPDATE " + table + " SET name = ?, type = ?, priority = ?, api_payload = ? WHERE id = ?";
                jdbcTemplate.update(sql, rule.getName(), type, priority, payload, rule.getId());
            } else {
                String sql = "INSERT INTO " + table + " (id, name, type, priority, api_payload) VALUES (?, ?, ?, ?, ?)";
                jdbcTemplate.update(sql, rule.getId(), rule.getName(), type, priority, payload);
            }
        }
        return rule;
    }

    public void deleteById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para excluir regra de acesso.");
        }
        String groupAccessRulesTable = EquipmentSchemaHelper.getQualifiedTable(equipment, "group_access_rules");
        jdbcTemplate.update("DELETE FROM " + groupAccessRulesTable + " WHERE access_rule_id = ?", id);

        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rules");
        String sql = "DELETE FROM " + table + " WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    public boolean existsById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            return false;
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rules");
        String sql = "SELECT COUNT(*) FROM " + table + " WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, id);
        return count != null && count > 0;
    }
}
