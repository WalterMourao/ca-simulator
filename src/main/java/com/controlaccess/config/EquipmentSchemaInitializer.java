package com.controlaccess.config;

import com.controlaccess.models.Equipment;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.EquipmentSchemaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EquipmentSchemaInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(EquipmentSchemaInitializer.class);

    private final EquipmentRepository equipmentRepository;
    private final EquipmentSchemaService schemaService;
    private final JdbcTemplate jdbcTemplate;

    public EquipmentSchemaInitializer(EquipmentRepository equipmentRepository, EquipmentSchemaService schemaService, JdbcTemplate jdbcTemplate) {
        this.equipmentRepository = equipmentRepository;
        this.schemaService = schemaService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        try {
            // Remove tabela legada PUBLIC.USERS se existir
            try {
                jdbcTemplate.execute("DROP TABLE PUBLIC.USERS IF EXISTS CASCADE");
            } catch (Exception e) {
                logger.debug("Drop table public.users: {}", e.getMessage());
            }

            List<Equipment> equipments = equipmentRepository.findByActiveTrue();
            for (Equipment equipment : equipments) {
                try {
                    schemaService.createSchemaForEquipment(equipment);
                } catch (Exception e) {
                    logger.warn("Não foi possível provisionar schema para o equipamento {}: {}", equipment.getId(), e.getMessage());
                }
            }
        } catch (Exception e) {
            logger.warn("Erro durante inicialização dos schemas de equipamentos: {}", e.getMessage());
        }
    }
}
