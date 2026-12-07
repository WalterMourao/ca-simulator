package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.controlId.Group;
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
public class GroupSchemaRepository {

    private final JdbcTemplate jdbcTemplate;

    public GroupSchemaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Group> groupRowMapper = (rs, rowNum) -> {
        Group group = new Group();
        group.setId(rs.getLong("id"));
        group.setName(rs.getString("name"));
        group.setApiPayload(rs.getString("api_payload"));
        return group;
    };

    public List<Group> findAll(Equipment equipment) {
        if (equipment == null || equipment.getId() == null) {
            throw new IllegalArgumentException("Equipamento inválido para busca de grupos.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "groups");
        String sql = "SELECT id, name, api_payload FROM " + table + " ORDER BY id";
        return jdbcTemplate.query(sql, groupRowMapper);
    }

    public Optional<Group> findById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para busca de grupo por id.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "groups");
        String sql = "SELECT id, name, api_payload FROM " + table + " WHERE id = ?";
        try {
            Group group = jdbcTemplate.queryForObject(sql, groupRowMapper, id);
            return Optional.ofNullable(group);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public Group save(Equipment equipment, Group group) {
        if (equipment == null || equipment.getId() == null || group == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para salvar grupo.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "groups");
        String payload = group.getApiPayload() != null ? group.getApiPayload() : "{}";

        if (group.getId() == null) {
            String sql = "INSERT INTO " + table + " (name, api_payload) VALUES (?, ?)";
            KeyHolder keyHolder = new GeneratedKeyHolder();

            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, group.getName());
                ps.setString(2, payload);
                return ps;
            }, keyHolder);

            Number key = keyHolder.getKey();
            if (key != null) {
                group.setId(key.longValue());
            }
        } else {
            if (existsById(equipment, group.getId())) {
                String sql = "UPDATE " + table + " SET name = ?, api_payload = ? WHERE id = ?";
                jdbcTemplate.update(sql, group.getName(), payload, group.getId());
            } else {
                String sql = "INSERT INTO " + table + " (id, name, api_payload) VALUES (?, ?, ?)";
                jdbcTemplate.update(sql, group.getId(), group.getName(), payload);
            }
        }
        return group;
    }

    public void deleteById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para excluir grupo.");
        }
        String userGroupsTable = EquipmentSchemaHelper.getQualifiedTable(equipment, "user_groups");
        jdbcTemplate.update("DELETE FROM " + userGroupsTable + " WHERE group_id = ?", id);

        String groupAccessRulesTable = EquipmentSchemaHelper.getQualifiedTable(equipment, "group_access_rules");
        jdbcTemplate.update("DELETE FROM " + groupAccessRulesTable + " WHERE group_id = ?", id);

        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "groups");
        String sql = "DELETE FROM " + table + " WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    public boolean existsById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            return false;
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "groups");
        String sql = "SELECT COUNT(*) FROM " + table + " WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, id);
        return count != null && count > 0;
    }
}
