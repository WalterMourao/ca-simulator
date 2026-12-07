package com.controlaccess.repositories.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.controlId.TimeSpan;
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
public class TimeSpanSchemaRepository {

    private final JdbcTemplate jdbcTemplate;

    public TimeSpanSchemaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<TimeSpan> timeSpanRowMapper = (rs, rowNum) -> {
        TimeSpan span = new TimeSpan();
        span.setId(rs.getLong("id"));
        span.setTimeZoneId(rs.getLong("time_zone_id"));
        span.setStart(rs.getInt("start"));
        span.setEnd(rs.getInt("END"));
        span.setSun(rs.getInt("sun"));
        span.setMon(rs.getInt("mon"));
        span.setTue(rs.getInt("tue"));
        span.setWed(rs.getInt("wed"));
        span.setThu(rs.getInt("thu"));
        span.setFri(rs.getInt("fri"));
        span.setSat(rs.getInt("sat"));
        span.setHol1(rs.getInt("hol1"));
        span.setHol2(rs.getInt("hol2"));
        span.setHol3(rs.getInt("hol3"));
        return span;
    };

    public List<TimeSpan> findAll(Equipment equipment) {
        if (equipment == null || equipment.getId() == null) {
            throw new IllegalArgumentException("Equipamento inválido para busca de intervalos.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "time_spans");
        String sql = "SELECT id, time_zone_id, start, \"END\", sun, mon, tue, wed, thu, fri, sat, hol1, hol2, hol3 FROM " + table + " ORDER BY id";
        return jdbcTemplate.query(sql, timeSpanRowMapper);
    }

    public List<TimeSpan> findByTimeZoneId(Equipment equipment, Long timeZoneId) {
        if (equipment == null || equipment.getId() == null || timeZoneId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para busca de intervalos por timeZoneId.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "time_spans");
        String sql = "SELECT id, time_zone_id, start, \"END\", sun, mon, tue, wed, thu, fri, sat, hol1, hol2, hol3 FROM " + table + " WHERE time_zone_id = ? ORDER BY id";
        return jdbcTemplate.query(sql, timeSpanRowMapper, timeZoneId);
    }

    public Optional<TimeSpan> findById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para busca de intervalo por id.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "time_spans");
        String sql = "SELECT id, time_zone_id, start, \"END\", sun, mon, tue, wed, thu, fri, sat, hol1, hol2, hol3 FROM " + table + " WHERE id = ?";
        try {
            TimeSpan span = jdbcTemplate.queryForObject(sql, timeSpanRowMapper, id);
            return Optional.ofNullable(span);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public TimeSpan save(Equipment equipment, TimeSpan span) {
        if (equipment == null || equipment.getId() == null || span == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para salvar intervalo de tempo.");
        }
        if (span.getTimeZoneId() == null) {
            throw new IllegalArgumentException("time_zone_id é obrigatório para intervalo de tempo.");
        }
        if (span.getStart() == null || span.getEnd() == null) {
            throw new IllegalArgumentException("Horários de início e término são obrigatórios.");
        }
        if (span.getStart() < 0 || span.getStart() > 86400 || span.getEnd() < 0 || span.getEnd() > 86400) {
            throw new IllegalArgumentException("Horários de início e término devem estar entre 0 e 86400 segundos.");
        }
        if (span.getStart() > span.getEnd()) {
            throw new IllegalArgumentException("Horário de início não pode ser maior que o horário de término.");
        }

        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "time_spans");
        int sun = span.getSun() != null ? span.getSun() : 0;
        int mon = span.getMon() != null ? span.getMon() : 0;
        int tue = span.getTue() != null ? span.getTue() : 0;
        int wed = span.getWed() != null ? span.getWed() : 0;
        int thu = span.getThu() != null ? span.getThu() : 0;
        int fri = span.getFri() != null ? span.getFri() : 0;
        int sat = span.getSat() != null ? span.getSat() : 0;
        int hol1 = span.getHol1() != null ? span.getHol1() : 0;
        int hol2 = span.getHol2() != null ? span.getHol2() : 0;
        int hol3 = span.getHol3() != null ? span.getHol3() : 0;

        if (span.getId() == null) {
            String sql = "INSERT INTO " + table + " (time_zone_id, start, \"END\", sun, mon, tue, wed, thu, fri, sat, hol1, hol2, hol3) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            KeyHolder keyHolder = new GeneratedKeyHolder();

            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setLong(1, span.getTimeZoneId());
                ps.setInt(2, span.getStart());
                ps.setInt(3, span.getEnd());
                ps.setInt(4, sun);
                ps.setInt(5, mon);
                ps.setInt(6, tue);
                ps.setInt(7, wed);
                ps.setInt(8, thu);
                ps.setInt(9, fri);
                ps.setInt(10, sat);
                ps.setInt(11, hol1);
                ps.setInt(12, hol2);
                ps.setInt(13, hol3);
                return ps;
            }, keyHolder);

            Number key = keyHolder.getKey();
            if (key != null) {
                span.setId(key.longValue());
            }
        } else {
            String sql = "UPDATE " + table + " SET time_zone_id = ?, start = ?, \"END\" = ?, "
                    + "sun = ?, mon = ?, tue = ?, wed = ?, thu = ?, fri = ?, sat = ?, hol1 = ?, hol2 = ?, hol3 = ? WHERE id = ?";
            jdbcTemplate.update(sql, span.getTimeZoneId(), span.getStart(), span.getEnd(),
                    sun, mon, tue, wed, thu, fri, sat, hol1, hol2, hol3, span.getId());
        }
        return span;
    }

    public void deleteById(Equipment equipment, Long id) {
        if (equipment == null || equipment.getId() == null || id == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para excluir intervalo de tempo.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "time_spans");
        String sql = "DELETE FROM " + table + " WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    public void deleteByTimeZoneId(Equipment equipment, Long timeZoneId) {
        if (equipment == null || equipment.getId() == null || timeZoneId == null) {
            throw new IllegalArgumentException("Parâmetros inválidos para excluir intervalos por timeZoneId.");
        }
        String table = EquipmentSchemaHelper.getQualifiedTable(equipment, "time_spans");
        String sql = "DELETE FROM " + table + " WHERE time_zone_id = ?";
        jdbcTemplate.update(sql, timeZoneId);
    }
}
