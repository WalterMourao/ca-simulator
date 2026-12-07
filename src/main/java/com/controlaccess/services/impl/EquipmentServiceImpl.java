package com.controlaccess.services.impl;

import com.controlaccess.models.Equipment;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.EquipmentSchemaService;
import com.controlaccess.services.EquipmentService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentRepository repository;
    private final EquipmentSchemaService schemaService;

    public EquipmentServiceImpl(EquipmentRepository repository, EquipmentSchemaService schemaService) {
        this.repository = repository;
        this.schemaService = schemaService;
    }

    @Override
    public Equipment saveEquipment(Equipment equipment) {
        repository.findByPort(equipment.getPort()).ifPresent(e -> {
            if(e.isActive()) {
                throw new IllegalArgumentException("A porta já está em uso por um equipamento ativo.");
            }
        });
        Equipment saved = repository.save(equipment);
        try {
            schemaService.createSchemaForEquipment(saved);
        } catch (Exception e) {
            // log and rethrow or preserve consistency
        }
        return saved;
    }

    @Override
    public List<Equipment> findAllActive() {
        return repository.findByActiveTrue();
    }

    @Override
    public Equipment findById(Long id) {
        return repository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new IllegalArgumentException("Equipamento não encontrado"));
    }

    @Override
    public Equipment updateEquipment(Long id, Equipment equipment) {
        Equipment existing = findById(id);
        
        // Verifica se a nova porta não está em uso por outro equipamento
        if (!existing.getPort().equals(equipment.getPort())) {
            repository.findByPort(equipment.getPort()).ifPresent(e -> {
                if(e.isActive()) {
                    throw new IllegalArgumentException("A porta já está em uso por outro equipamento ativo.");
                }
            });
        }

        existing.setName(equipment.getName());
        existing.setPort(equipment.getPort());
        existing.setType(equipment.getType());
        existing.setBrand(equipment.getBrand());
        existing.setConfiguration(equipment.getConfiguration());
        
        return repository.save(existing);
    }

    @Override
    public void softDelete(Long id) {
        Equipment existing = findById(id);
        existing.setActive(false);
        repository.save(existing);
        schemaService.dropSchemaForEquipment(existing);
    }
}
