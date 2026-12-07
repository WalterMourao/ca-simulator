package com.controlaccess.services;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.repositories.EquipmentRepository;
import com.controlaccess.services.impl.EquipmentServiceImpl;
import com.controlaccess.util.EquipmentConfigHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EquipmentServiceImplTest {

    @Mock
    private EquipmentRepository repository;

    @InjectMocks
    private EquipmentServiceImpl equipmentService;

    private Equipment existingEquipment;

    @BeforeEach
    void setUp() {
        existingEquipment = new Equipment();
        existingEquipment.setId(1L);
        existingEquipment.setName("Catraca 1");
        existingEquipment.setPort(8081);
        existingEquipment.setType(EquipmentType.TURNSTILE);
        existingEquipment.setBrand(EquipmentBrand.CONTROL_ID);
        existingEquipment.setActive(true);
        existingEquipment.setConfiguration("{\"login\":\"oldUser\",\"password\":\"oldPass\",\"customSetting\":123}");
    }

    @Test
    void testUpdateEquipment_PreservesNonCredentialConfigurationFields() {
        when(repository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(existingEquipment));
        when(repository.save(any(Equipment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Equipment updatedInput = new Equipment();
        updatedInput.setName("Catraca 1 Renamed");
        updatedInput.setPort(8081);
        updatedInput.setType(EquipmentType.TURNSTILE);
        updatedInput.setBrand(EquipmentBrand.CONTROL_ID);

        String newConfig = EquipmentConfigHelper.updateCredentials(
                existingEquipment.getConfiguration(),
                "newUser",
                "newPass"
        );
        updatedInput.setConfiguration(newConfig);

        Equipment saved = equipmentService.updateEquipment(1L, updatedInput);

        assertNotNull(saved);
        assertEquals("Catraca 1 Renamed", saved.getName());

        Map<String, Object> configMap = EquipmentConfigHelper.parseConfig(saved.getConfiguration());
        assertEquals("newUser", configMap.get("login"));
        assertEquals("newPass", configMap.get("password"));
        assertEquals(123, configMap.get("customSetting"));
    }

    @Test
    void testUpdateEquipment_Exception_DuplicateActivePort() {
        when(repository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(existingEquipment));

        Equipment anotherActive = new Equipment();
        anotherActive.setId(2L);
        anotherActive.setPort(8082);
        anotherActive.setActive(true);

        when(repository.findByPort(8082)).thenReturn(Optional.of(anotherActive));

        Equipment updatedInput = new Equipment();
        updatedInput.setName("Catraca New Port");
        updatedInput.setPort(8082);
        updatedInput.setType(EquipmentType.TURNSTILE);
        updatedInput.setBrand(EquipmentBrand.CONTROL_ID);

        assertThrows(IllegalArgumentException.class, () -> equipmentService.updateEquipment(1L, updatedInput));
        verify(repository, never()).save(any());
    }

    @Test
    void testUpdateEquipment_Exception_EquipmentNotFound() {
        when(repository.findByIdAndActiveTrue(999L)).thenReturn(Optional.empty());

        Equipment updatedInput = new Equipment();
        updatedInput.setName("NotFound");
        updatedInput.setPort(8089);

        assertThrows(IllegalArgumentException.class, () -> equipmentService.updateEquipment(999L, updatedInput));
    }

    @Test
    void testSaveEquipment_Exception_DuplicateActivePort() {
        Equipment existing = new Equipment();
        existing.setPort(8081);
        existing.setActive(true);
        when(repository.findByPort(8081)).thenReturn(Optional.of(existing));

        Equipment newEq = new Equipment();
        newEq.setPort(8081);

        assertThrows(IllegalArgumentException.class, () -> equipmentService.saveEquipment(newEq));
    }
}
