package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.controlId.TimeZone;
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
public class TimeZoneSchemaRepository {

    private final JdbcTemplate jdbcTemplate;

    public TimeZoneSchemaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<TimeZone> timeZoneRowMapper = (rs, rowNum) -> {
        TimeZone tz = new TimeZone();
        tz.setId(rs.getLong("id"));
        tz.setName(rs.getString("name"));
        return tz;
    };

    public List<TimeZone> findAll(Equipment equipment) {
        if (equipment == null || equipment.getId() == null) {
            throw new IllegalArgumentException("Equipamento inválido para busca de horários.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "time_zones");
        String sql = "SELECT id, name FROM " + table + " ORDER BY id";
        return jdbcTemplate.query(sql, timeZoneRowMapper);
    }

    public Optional<TimeZone> findById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para busca de horário por id.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "time_zones");
        String sql = "SELECT id, name FROM " + table + " WHERE id = ?";
        try {
            TimeZone tz = jdbcTemplate.queryForObject(sql, timeZoneRowMapper, id);
            return Optional.ofNullable(tz);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public TimeZone save(Equipment equipment, TimeZone tz) {
        if (equipment == null || equipment.getId() == null || tz == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para salvar horário.");
        }
        if (tz.getName() == null || tz.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Nome do horário é obrigatório.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "time_zones");

        if (tz.getId() == null) {
            String sql = "INSERT INTO " + table + " (name) VALUES (?)";
            KeyHolder keyHolder = new GeneratedKeyHolder();

            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, tz.getName());
                return ps;
            }, keyHolder);

            Number key = keyHolder.getKey();
            if (key != null) {
                tz.setId(key.longValue());
            }
        } else {
            String sql = "UPDATE " + table + " SET name = ? WHERE id = ?";
            jdbcTemplate.update(sql, tz.getName(), tz.getId());
        }
        return tz;
    }

    public void deleteById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para excluir horário.");
        }
        // Cascata manual garantida para schemas isolados
        String timeSpansTable = EquipmentSchemaHelper.getQualifiedTable(equipment, "time_spans");
        jdbcTemplate.update("DELETE FROM " + timeSpansTable + " WHERE time_zone_id = ?", id);

        String artzTable = EquipmentSchemaHelper.getQualifiedTable(equipment, "access_rule_time_zones");
        jdbcTemplate.update("DELETE FROM " + artzTable + " WHERE time_zone_id = ?", id);

        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "time_zones");
        jdbcTemplate.update("DELETE FROM " + table + " WHERE id = ?", id);
    }

    public boolean existsById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            return false;
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "time_zones");
        String sql = "SELECT COUNT(*) FROM " + table + " WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, id);
        return count != null && count > 0;
    }
}
