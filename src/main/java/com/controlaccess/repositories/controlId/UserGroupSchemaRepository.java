package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.controlId.User;
import com.controlaccess.models.controlId.UserGroup;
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
public class UserGroupSchemaRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserGroupSchemaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<UserGroup> userGroupRowMapper = (rs, rowNum) -> {
        UserGroup ug = new UserGroup();
        ug.setId(rs.getLong("id"));
        ug.setUserId(rs.getLong("user_id"));
        ug.setGroupId(rs.getLong("group_id"));
        return ug;
    };

    public List<UserGroup> findAll(Equipment equipment) {
        if (equipment == null || equipment.getId() == null) {
            throw new IllegalArgumentException("Equipamento inválido para listar user_groups.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "user_groups");
        String sql = "SELECT id, user_id, group_id FROM " + table + " ORDER BY id";
        return jdbcTemplate.query(sql, userGroupRowMapper);
    }

    public List<UserGroup> findByGroupId(Equipment equipment, Long groupId) {
        if (equipment == null || equipment.getId() == null || groupId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para buscar user_groups por groupId.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "user_groups");
        String sql = "SELECT id, user_id, group_id FROM " + table + " WHERE group_id = ? ORDER BY id";
        return jdbcTemplate.query(sql, userGroupRowMapper, groupId);
    }

    public List<UserGroup> findByUserId(Equipment equipment, Long userId) {
        if (equipment == null || equipment.getId() == null || userId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para buscar user_groups por userId.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "user_groups");
        String sql = "SELECT id, user_id, group_id FROM " + table + " WHERE user_id = ? ORDER BY id";
        return jdbcTemplate.query(sql, userGroupRowMapper, userId);
    }

    public List<User> findUsersByGroupId(Equipment equipment, Long groupId) {
        if (equipment == null || equipment.getId() == null || groupId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para buscar usuários do grupo.");
        }
        String usersTable = EquipmentSchemaHelper.getQualifiedTable(equipment, "users");
        String userGroupsTable = EquipmentSchemaHelper.getQualifiedTable(equipment, "user_groups");
        String sql = "SELECT u.id, u.name, u.document, u.api_payload FROM " + usersTable + " u "
                + "JOIN " + userGroupsTable + " ug ON u.id = ug.user_id "
                + "WHERE ug.group_id = ? ORDER BY u.name";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            User user = new User();
            user.setId(rs.getLong("id"));
            user.setName(rs.getString("name"));
            user.setDocument(rs.getString("document"));
            user.setApiPayload(rs.getString("api_payload"));
            return user;
        }, groupId);
    }

    public UserGroup add(Equipment equipment, Long userId, Long groupId) {
        if (equipment == null || equipment.getId() == null || userId == null || groupId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para associar usuário a grupo.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "user_groups");
        if (exists(equipment, userId, groupId)) {
            String findSql = "SELECT id, user_id, group_id FROM " + table + " WHERE user_id = ? AND group_id = ?";
            return jdbcTemplate.queryForObject(findSql, userGroupRowMapper, userId, groupId);
        }

        String sql = "INSERT INTO " + table + " (user_id, group_id) VALUES (?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, userId);
            ps.setLong(2, groupId);
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        UserGroup ug = new UserGroup();
        if (key != null) {
            ug.setId(key.longValue());
        }
        ug.setUserId(userId);
        ug.setGroupId(groupId);
        return ug;
    }

    public void remove(Equipment equipment, Long userId, Long groupId) {
        if (equipment == null || equipment.getId() == null || userId == null || groupId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para desassociar usuário de grupo.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "user_groups");
        String sql = "DELETE FROM " + table + " WHERE user_id = ? AND group_id = ?";
        jdbcTemplate.update(sql, userId, groupId);
    }

    public void deleteById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para deletar user_group por id.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "user_groups");
        String sql = "DELETE FROM " + table + " WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    public boolean exists(Equipment equipment, Long userId, Long groupId) {
        if (equipment == null || equipment.getId() == null || userId == null || groupId == null) {
            return false;
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "user_groups");
        String sql = "SELECT COUNT(*) FROM " + table + " WHERE user_id = ? AND group_id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, userId, groupId);
        return count != null && count > 0;
    }
}
