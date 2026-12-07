package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.controlId.User;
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
public class UserSchemaRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserSchemaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<User> userRowMapper = (rs, rowNum) -> {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setName(rs.getString("name"));
        user.setDocument(rs.getString("document"));
        user.setApiPayload(rs.getString("api_payload"));
        return user;
    };

    public List<User> findAll(Equipment equipment) {
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "users");
        String sql = "SELECT id, name, document, api_payload FROM " + table + " ORDER BY id";
        return jdbcTemplate.query(sql, userRowMapper);
    }

    public Optional<User> findById(Equipment equipment, Long id) {
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "users");
        String sql = "SELECT id, name, document, api_payload FROM " + table + " WHERE id = ?";
        try {
            User user = jdbcTemplate.queryForObject(sql, userRowMapper, id);
            return Optional.ofNullable(user);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public User save(Equipment equipment, User user) {
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "users");
        String payload = user.getApiPayload() != null ? user.getApiPayload() : "{}";

        if (user.getId() == null) {
            String sql = "INSERT INTO " + table + " (name, document, api_payload) VALUES (?, ?, ?)";
            KeyHolder keyHolder = new GeneratedKeyHolder();

            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, user.getName());
                ps.setString(2, user.getDocument());
                ps.setString(3, payload);
                return ps;
            }, keyHolder);

            Number key = keyHolder.getKey();
            if (key != null) {
                user.setId(key.longValue());
            }
        } else {
            if (existsById(equipment, user.getId())) {
                String sql = "UPDATE " + table + " SET name = ?, document = ?, api_payload = ? WHERE id = ?";
                jdbcTemplate.update(sql, user.getName(), user.getDocument(), payload, user.getId());
            } else {
                String sql = "INSERT INTO " + table + " (id, name, document, api_payload) VALUES (?, ?, ?, ?)";
                jdbcTemplate.update(sql, user.getId(), user.getName(), user.getDocument(), payload);
            }
        }
        return user;
    }

    public void deleteById(Equipment equipment, Long id) {
        String userGroupsTable = EquipmentSchemaHelper.getQualifiedTable(equipment, "user_groups");
        try {
            jdbcTemplate.update("DELETE FROM " + userGroupsTable + " WHERE user_id = ?", id);
        } catch (Exception ignored) {}

        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "users");
        String sql = "DELETE FROM " + table + " WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    public boolean existsById(Equipment equipment, Long id) {
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "users");
        String sql = "SELECT COUNT(*) FROM " + table + " WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, id);
        return count != null && count > 0;
    }

    public Optional<User> findFirstByName(Equipment equipment, String name) {
        if (name == null || name.trim().isEmpty()) {
            return Optional.empty();
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "users");
        String sql = "SELECT id, name, document, api_payload FROM " + table + " WHERE LOWER(name) = LOWER(?) ORDER BY id";
        List<User> results = jdbcTemplate.query(sql, userRowMapper, name.trim());
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    public List<User> searchByNameLike(Equipment equipment, String query, int limit) {
        if (query == null || query.trim().isEmpty()) {
            return List.of();
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "users");
        int maxResults = limit > 0 ? limit : 20;
        String sql = "SELECT id, name, document, api_payload FROM " + table + " WHERE LOWER(name) LIKE LOWER(?) ORDER BY id";
        List<User> results = jdbcTemplate.query(sql, userRowMapper, "%" + query.trim() + "%");
        return results.size() > maxResults ? results.subList(0, maxResults) : results;
    }
}
