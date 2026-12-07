package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.controlId.AccessRule;
import com.controlaccess.models.controlId.Group;
import com.controlaccess.models.controlId.GroupAccessRule;
import com.controlaccess.util.EquipmentSchemaHelper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

@Repository
public class GroupAccessRuleSchemaRepository {

    private final JdbcTemplate jdbcTemplate;

    public GroupAccessRuleSchemaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<GroupAccessRule> groupAccessRuleRowMapper = (rs, rowNum) -> {
        GroupAccessRule gar = new GroupAccessRule();
        gar.setId(rs.getLong("id"));
        gar.setGroupId(rs.getLong("group_id"));
        gar.setAccessRuleId(rs.getLong("access_rule_id"));
        return gar;
    };

    public List<GroupAccessRule> findAll(Equipment equipment) {
        if (equipment == null || equipment.getId() == null) {
            throw new IllegalArgumentException("Equipamento inválido para listar group_access_rules.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "group_access_rules");
        String sql = "SELECT id, group_id, access_rule_id FROM " + table + " ORDER BY id";
        return jdbcTemplate.query(sql, groupAccessRuleRowMapper);
    }

    public List<GroupAccessRule> findByGroupId(Equipment equipment, Long groupId) {
        if (equipment == null || equipment.getId() == null || groupId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para buscar group_access_rules por groupId.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "group_access_rules");
        String sql = "SELECT id, group_id, access_rule_id FROM " + table + " WHERE group_id = ? ORDER BY id";
        return jdbcTemplate.query(sql, groupAccessRuleRowMapper, groupId);
    }

    public List<GroupAccessRule> findByAccessRuleId(Equipment equipment, Long accessRuleId) {
        if (equipment == null || equipment.getId() == null || accessRuleId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para buscar group_access_rules por accessRuleId.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "group_access_rules");
        String sql = "SELECT id, group_id, access_rule_id FROM " + table + " WHERE access_rule_id = ? ORDER BY id";
        return jdbcTemplate.query(sql, groupAccessRuleRowMapper, accessRuleId);
    }

    public List<AccessRule> findAccessRulesByGroupId(Equipment equipment, Long groupId) {
        if (equipment == null || equipment.getId() == null || groupId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para buscar regras de acesso do grupo.");
        }
        String rulesTable = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rules");
        String garTable = EquipmentSchemaHelper.getQualifiedTable(equipment, "group_access_rules");
        String sql = "SELECT r.id, r.name, r.type, r.priority, r.api_payload FROM " + rulesTable + " r "
                + "JOIN " + garTable + " gar ON r.id = gar.access_rule_id "
                + "WHERE gar.group_id = ? ORDER BY r.name";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            AccessRule rule = new AccessRule();
            rule.setId(rs.getLong("id"));
            rule.setName(rs.getString("name"));
            rule.setType(rs.getInt("type"));
            rule.setPriority(rs.getInt("priority"));
            rule.setApiPayload(rs.getString("api_payload"));
            return rule;
        }, groupId);
    }

    public List<Group> findGroupsByAccessRuleId(Equipment equipment, Long accessRuleId) {
        if (equipment == null || equipment.getId() == null || accessRuleId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para buscar grupos da regra de acesso.");
        }
        String groupsTable = EquipmentSchemaHelper.getQualifiedTable(equipment, "groups");
        String garTable = EquipmentSchemaHelper.getQualifiedTable(equipment, "group_access_rules");
        String sql = "SELECT g.id, g.name, g.api_payload FROM " + groupsTable + " g "
                + "JOIN " + garTable + " gar ON g.id = gar.group_id "
                + "WHERE gar.access_rule_id = ? ORDER BY g.name";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Group group = new Group();
            group.setId(rs.getLong("id"));
            group.setName(rs.getString("name"));
            group.setApiPayload(rs.getString("api_payload"));
            return group;
        }, accessRuleId);
    }

    public GroupAccessRule add(Equipment equipment, Long groupId, Long accessRuleId) {
        if (equipment == null || equipment.getId() == null || groupId == null || accessRuleId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para associar grupo a regra de acesso.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "group_access_rules");
        if (exists(equipment, groupId, accessRuleId)) {
            String findSql = "SELECT id, group_id, access_rule_id FROM " + table + " WHERE group_id = ? AND access_rule_id = ?";
            return jdbcTemplate.queryForObject(findSql, groupAccessRuleRowMapper, groupId, accessRuleId);
        }

        String sql = "INSERT INTO " + table + " (group_id, access_rule_id) VALUES (?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, groupId);
            ps.setLong(2, accessRuleId);
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        GroupAccessRule gar = new GroupAccessRule();
        if (key != null) {
            gar.setId(key.longValue());
        }
        gar.setGroupId(groupId);
        gar.setAccessRuleId(accessRuleId);
        return gar;
    }

    public void remove(Equipment equipment, Long groupId, Long accessRuleId) {
        if (equipment == null || equipment.getId() == null || groupId == null || accessRuleId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para desassociar grupo de regra de acesso.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "group_access_rules");
        String sql = "DELETE FROM " + table + " WHERE group_id = ? AND access_rule_id = ?";
        jdbcTemplate.update(sql, groupId, accessRuleId);
    }

    public void deleteById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para deletar group_access_rule por id.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "group_access_rules");
        String sql = "DELETE FROM " + table + " WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    public void deleteByGroupId(Equipment equipment, Long groupId) {
        if (equipment == null || equipment.getId() == null || groupId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para deletar group_access_rules por groupId.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "group_access_rules");
        jdbcTemplate.update("DELETE FROM " + table + " WHERE group_id = ?", groupId);
    }

    public void deleteByAccessRuleId(Equipment equipment, Long accessRuleId) {
        if (equipment == null || equipment.getId() == null || accessRuleId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para deletar group_access_rules por accessRuleId.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "group_access_rules");
        jdbcTemplate.update("DELETE FROM " + table + " WHERE access_rule_id = ?", accessRuleId);
    }

    public boolean exists(Equipment equipment, Long groupId, Long accessRuleId) {
        if (equipment == null || equipment.getId() == null || groupId == null || accessRuleId == null) {
            return false;
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "group_access_rules");
        String sql = "SELECT COUNT(*) FROM " + table + " WHERE group_id = ? AND access_rule_id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, groupId, accessRuleId);
        return count != null && count > 0;
    }
}
