package com.controlaccess.controllers;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


import com.controlaccess.services.EquipmentService;
import com.controlaccess.services.EquipmentStateService;
import com.controlaccess.services.SimulationEngineService;
import com.controlaccess.models.Equipment;
import com.controlaccess.controllers.controlId.ControlIdSimulationController;
import com.controlaccess.repositories.controlId.UserSchemaRepository;
import com.controlaccess.models.controlId.User;
import org.mockito.ArgumentCaptor;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;

import static org.mockito.Mockito.when;


public class ControlIdSimulationControllerTest extends com.controlaccess.e2e.BaseE2ETest {

    

    @MockBean
    private EquipmentService equipmentService;

    @MockBean
    private SimulationEngineService simulationEngineService;

    @MockBean
    private EquipmentStateService equipmentStateService;

    @MockBean
    private UserSchemaRepository userSchemaRepository;

    @MockBean
    private com.controlaccess.repositories.controlId.GroupSchemaRepository groupSchemaRepository;

    @MockBean
    private com.controlaccess.repositories.controlId.UserGroupSchemaRepository userGroupSchemaRepository;

    @MockBean
    private com.controlaccess.repositories.controlId.AccessRuleSchemaRepository accessRuleSchemaRepository;

    @MockBean
    private com.controlaccess.repositories.controlId.GroupAccessRuleSchemaRepository groupAccessRuleSchemaRepository;

    @MockBean
    private com.controlaccess.repositories.controlId.TimeZoneSchemaRepository timeZoneSchemaRepository;

    @MockBean
    private com.controlaccess.repositories.controlId.TimeSpanSchemaRepository timeSpanSchemaRepository;

    @MockBean
    private com.controlaccess.repositories.controlId.AccessRuleTimeZoneSchemaRepository accessRuleTimeZoneSchemaRepository;

    @MockBean
    private com.controlaccess.repositories.controlId.ControlIdObjectSchemaRepository objectSchemaRepository;

    @MockBean
    private com.controlaccess.services.controlId.ControlIdSessionManager sessionManager;

    @MockBean
    private com.controlaccess.services.controlId.ControlIdObjectSyncHelper objectSyncHelper;

    @MockBean
    private com.controlaccess.services.controlId.ControlIdReportService reportService;

    @MockBean
    private com.controlaccess.services.controlId.ControlIdAuthorizationEventService authorizationEventService;

    private Equipment equipment;

    @BeforeEach
    void setUp() {
        equipment = new Equipment();
        equipment.setId(1L);
        equipment.setName("Catraca");
        equipment.setBrand(com.controlaccess.models.EquipmentBrand.CONTROL_ID);
        
        when(sessionManager.isValidSession(any(), any())).thenReturn(true);
        when(equipmentStateService.getState(any())).thenAnswer(inv -> new com.controlaccess.models.EquipmentState(inv.getArgument(0)));
    }
    
    @Test
    void testCreateUserSave() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        when(objectSchemaRepository.save(eq(equipment), eq("users"), any())).thenReturn(
            com.controlaccess.models.controlId.ControlIdObjectRecord.builder().id(1L).object("users").content("{\"name\":\"Walter\",\"registration\":\"123\"}").build()
        );
        
        String jsonPayload = "{ \"object\": \"users\", \"values\": [ { \"name\": \"Walter\", \"registration\": \"123\" } ] }";

        APIResponse response = post("/equipment/1/create_objects.fcgi", jsonPayload);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("1"));
                
        verify(objectSchemaRepository).save(eq(equipment), eq("users"), any());
    }

    @Test
    void testCreateGroupsSave() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        when(objectSchemaRepository.save(eq(equipment), eq("groups"), any())).thenReturn(
            com.controlaccess.models.controlId.ControlIdObjectRecord.builder().id(10L).object("groups").content("{\"name\":\"Engenharia\"}").build()
        );

        String jsonPayload = "{ \"object\": \"groups\", \"values\": [ { \"name\": \"Engenharia\" } ] }";

        APIResponse response = post("/equipment/1/create_objects.fcgi", jsonPayload);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("10"));

        verify(objectSchemaRepository).save(eq(equipment), eq("groups"), any());
    }

    @Test
    void testCreateUserGroupsSave() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        when(objectSchemaRepository.save(eq(equipment), eq("user_groups"), any())).thenReturn(
            com.controlaccess.models.controlId.ControlIdObjectRecord.builder().id(99L).object("user_groups").content("{\"user_id\":5,\"group_id\":10}").build()
        );

        String jsonPayload = "{ \"object\": \"user_groups\", \"values\": [ { \"user_id\": 5, \"group_id\": 10 } ] }";

        APIResponse response = post("/equipment/1/create_objects.fcgi", jsonPayload);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("99"));

        verify(objectSchemaRepository).save(eq(equipment), eq("user_groups"), any());
    }

    @Test
    void testLoadGroups() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        when(objectSchemaRepository.findWithFilter(eq(equipment), eq("groups"), any())).thenReturn(
            java.util.List.of(java.util.Map.of("id", 10L, "name", "Engenharia"))
        );

        String jsonPayload = "{ \"object\": \"groups\" }";

        APIResponse response = post("/equipment/1/load_objects.fcgi", jsonPayload);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("10"));
        assertTrue(response.text().contains("Engenharia"));
    }

    @Test
    void testLoadUserGroups() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        when(objectSchemaRepository.findWithFilter(eq(equipment), eq("user_groups"), any())).thenReturn(
            java.util.List.of(java.util.Map.of("id", 99L, "user_id", 5, "group_id", 10))
        );

        String jsonPayload = "{ \"object\": \"user_groups\" }";

        APIResponse response = post("/equipment/1/load_objects.fcgi", jsonPayload);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("99"));
        assertTrue(response.text().contains("5"));
        assertTrue(response.text().contains("10"));
    }

    @Test
    void testDestroyGroups() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        when(objectSchemaRepository.deleteByObjectAndFilter(eq(equipment), eq("groups"), any())).thenReturn(1);

        String jsonPayload = "{ \"object\": \"groups\", \"where\": { \"groups\": { \"id\": 10 } } }";

        APIResponse response = post("/equipment/1/destroy_objects.fcgi", jsonPayload);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("1"));

        verify(objectSchemaRepository).deleteByObjectAndFilter(eq(equipment), eq("groups"), any());
    }

    @Test
    void testDestroyUserGroups() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        when(objectSchemaRepository.deleteByObjectAndFilter(eq(equipment), eq("user_groups"), any())).thenReturn(1);

        String jsonPayload = "{ \"object\": \"user_groups\", \"where\": { \"user_groups\": { \"user_id\": 5, \"group_id\": 10 } } }";

        APIResponse response = post("/equipment/1/destroy_objects.fcgi", jsonPayload);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("1"));

        verify(objectSchemaRepository).deleteByObjectAndFilter(eq(equipment), eq("user_groups"), any());
    }

    @Test
    void testModifyObjectsWithSharedIdIsolatesByType() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        when(objectSchemaRepository.updateContent(eq(equipment), eq(1L), eq("groups"), any())).thenReturn(1);

        String jsonPayload = "{\"object\":\"groups\",\"values\":[{\"id\":1,\"name\":\"Novo Grupo 1\"}]}";
        APIResponse response = post("/equipment/1/modify_objects.fcgi", jsonPayload);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("\"changes\":1"));

        verify(objectSchemaRepository).updateContent(eq(equipment), eq(1L), eq("groups"), any());
    }

    @Test
    void testDestroyObjectsWithSharedIdIsolatesByType() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        when(objectSchemaRepository.deleteByObjectAndFilter(eq(equipment), eq("groups"), any())).thenReturn(1);

        String jsonPayload = "{\"object\":\"groups\",\"where\":{\"groups\":{\"id\":1}}}";
        APIResponse response = post("/equipment/1/destroy_objects.fcgi", jsonPayload);
        assertEquals(200, response.status());
        assertTrue(response.text().contains("\"changes\":1"));

        verify(objectSchemaRepository).deleteByObjectAndFilter(eq(equipment), eq("groups"), any());
    }

    @Test
    void testSystemInfoSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);

        APIResponse response = get("/equipment/1/system/info.fcgi");
        assertEquals(200, response.status());
        assertTrue(response.text().contains("Simulator Control iD"));
    }

    @Test
    void testSystemInfoEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);

        APIResponse response = get("/equipment/2/system/info.fcgi");
        assertEquals(404, response.status());
    }

    @Test
    void testSystemInfoEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);

        APIResponse response = get("/equipment/1/system/info.fcgi");
        assertEquals(503, response.status());
    }
    
    @Test
    void testSystemInfoNotControlId() throws Exception {
        Equipment eq2 = new Equipment();
        eq2.setId(3L);
        eq2.setBrand(com.controlaccess.models.EquipmentBrand.HIKVISION);
        when(equipmentService.findById(3L)).thenReturn(eq2);
        when(simulationEngineService.isRunning(3L)).thenReturn(true);

        APIResponse response = get("/equipment/3/system/info.fcgi");
        assertEquals(404, response.status());
    }

    @Test
    void testLoginMissingPasswordThrowsError() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);

        String jsonPayload = "{ \"login\": \"admin\" }"; // missing password

        APIResponse response = post("/equipment/1/login.fcgi", jsonPayload);
        assertEquals(400, response.status());
        assertTrue(response.text().contains("validation_failed"));
        assertTrue(response.text().contains("Missing/invalid mandatory parameters: [password]"));
    }

    @Test
    void testCreateObjectsMissingValuesThrowsError() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);

        String jsonPayload = "{\"object\": \"users\"}"; // missing values

        APIResponse response = post("/equipment/1/create_objects.fcgi", jsonPayload);
        assertEquals(400, response.status());
        assertTrue(response.text().contains("validation_failed"));
        assertTrue(response.text().contains("Missing/invalid mandatory parameters: [values]"));
    }

    @Test
    void testMissingObjectParamNullBody() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);

        APIResponse response = post("/equipment/1/create_objects.fcgi", null);
        assertEquals(400, response.status());
        assertTrue(response.text().contains("validation_failed"));
        assertTrue(response.text().contains("Missing or invalid request body"));
    }

    @Test
    void testMissingObjectParamMissingKey() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);

        APIResponse response = post("/equipment/1/create_objects.fcgi", "{ \"values\": [] }");
        assertEquals(400, response.status());
        assertTrue(response.text().contains("validation_failed"));
        assertTrue(response.text().contains("Missing/invalid mandatory parameters: [object]"));
    }

    @Test
    void testMissingObjectParamEmptyString() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);

        APIResponse response = post("/equipment/1/create_objects.fcgi", "{ \"object\": \"\", \"values\": [] }");
        assertEquals(400, response.status());
        assertTrue(response.text().contains("validation_failed"));
        assertTrue(response.text().contains("Missing/invalid mandatory parameters: [object]"));
    }

    @Test
    void testExecuteActionsSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);

        String jsonPayload = "{ \"actions\": [{ \"action\": \"door\", \"parameters\": \"door=1\" }] }";

        APIResponse response = post("/equipment/1/execute_actions.fcgi", jsonPayload);
        assertEquals(200, response.status());
    }

    @Test
    void testMissingActionParamNullBody() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);

        APIResponse response = post("/equipment/1/execute_actions.fcgi", null);
        assertEquals(400, response.status());
        assertTrue(response.text().contains("validation_failed"));
        assertTrue(response.text().contains("Missing or invalid request body"));
    }

    @Test
    void testMissingActionParamMissingKey() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);

        APIResponse response = post("/equipment/1/execute_actions.fcgi", "{ \"parameters\": \"door=1\" }");
        assertEquals(400, response.status());
        assertTrue(response.text().contains("validation_failed"));
        assertTrue(response.text().contains("Missing/invalid mandatory parameters: [actions]"));
    }

    @Test
    void testMissingActionParamEmptyString() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);

        APIResponse response = post("/equipment/1/execute_actions.fcgi", "{ \"action\": \"\", \"parameters\": \"door=1\" }");
        assertEquals(400, response.status());
        assertTrue(response.text().contains("validation_failed"));
        assertTrue(response.text().contains("Missing/invalid mandatory parameters: [actions]"));
    }

    @Test
    void testAlarmStatusSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/alarm_status.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testAlarmStatusEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/alarm_status.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testAlarmStatusEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/alarm_status.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testBuzzerBuzzSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/buzzer_buzz.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testBuzzerBuzzEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/buzzer_buzz.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testBuzzerBuzzEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/buzzer_buzz.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testCancelRemoteEnrollSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/cancel_remote_enroll.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testCancelRemoteEnrollEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/cancel_remote_enroll.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testCancelRemoteEnrollEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/cancel_remote_enroll.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testCardCreateSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/card_create.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testCardCreateEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/card_create.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testCardCreateEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/card_create.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testChangeIdcloudCodeSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/change_idcloud_code.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testChangeIdcloudCodeEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/change_idcloud_code.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testChangeIdcloudCodeEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/change_idcloud_code.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testChangeLoginSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/change_login.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testChangeLoginEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/change_login.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testChangeLoginEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/change_login.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testConfigure8021xSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/configure_802_1X.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testConfigure8021xEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/configure_802_1X.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testConfigure8021xEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/configure_802_1X.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testConnectionTestSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/connection_test.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testConnectionTestEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/connection_test.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testConnectionTestEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/connection_test.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testCreateOrModifyObjectsSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/create_or_modify_objects.fcgi", "{\"object\":\"users\",\"values\":[{\"name\":\"Test\"}]}");
        assertEquals(200, response.status());
    }

    @Test
    void testCreateOrModifyObjectsEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/create_or_modify_objects.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testCreateOrModifyObjectsEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/create_or_modify_objects.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testDeleteAdminsSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/delete_admins.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testDeleteAdminsEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/delete_admins.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testDeleteAdminsEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/delete_admins.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testDeviceIsAliveSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/device_is_alive.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testDeviceIsAliveEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/device_is_alive.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testDeviceIsAliveEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/device_is_alive.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testDoorsStateSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/doors_state.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testDoorsStateEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/doors_state.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testDoorsStateEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/doors_state.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testDoorStateSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/door_state.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testDoorStateEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/door_state.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testDoorStateEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/door_state.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testExportAfdSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/export_afd.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testExportAfdEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/export_afd.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testExportAfdEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/export_afd.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testExportAuditLogsSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/export_audit_logs.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testExportAuditLogsEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/export_audit_logs.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testExportAuditLogsEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/export_audit_logs.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testExportObjectsSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/export_objects.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testExportObjectsEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/export_objects.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testExportObjectsEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/export_objects.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testFaceCreateSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/face_create.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testFaceCreateEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/face_create.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testFaceCreateEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/face_create.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testFaceTemplateDestroySuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/face_template_destroy.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testFaceTemplateDestroyEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/face_template_destroy.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testFaceTemplateDestroyEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/face_template_destroy.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testFaceTemplateEnrollSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/face_template_enroll.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testFaceTemplateEnrollEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/face_template_enroll.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testFaceTemplateEnrollEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/face_template_enroll.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testFaceTemplateExtractSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/face_template_extract.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testFaceTemplateExtractEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/face_template_extract.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testFaceTemplateExtractEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/face_template_extract.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testFaceTemplateExtractListSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/face_template_extract_list.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testFaceTemplateExtractListEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/face_template_extract_list.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testFaceTemplateExtractListEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/face_template_extract_list.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testFinalizeSipCallSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/finalize_sip_call.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testFinalizeSipCallEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/finalize_sip_call.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testFinalizeSipCallEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/finalize_sip_call.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testFingerprintCreateSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/fingerprint_create.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testFingerprintCreateEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/fingerprint_create.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testFingerprintCreateEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/fingerprint_create.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testGetAudioAccessMessageSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/get_audio_access_message.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testGetAudioAccessMessageEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/get_audio_access_message.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testGetAudioAccessMessageEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/get_audio_access_message.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testGetCatraInfoSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/get_catra_info.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testGetCatraInfoEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/get_catra_info.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testGetCatraInfoEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/get_catra_info.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testGetConfigurationSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/get_configuration.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testGetConfigurationEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/get_configuration.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testGetConfigurationEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/get_configuration.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testGetPjsipAudioMessageSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/get_pjsip_audio_message.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testGetPjsipAudioMessageEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/get_pjsip_audio_message.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testGetPjsipAudioMessageEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/get_pjsip_audio_message.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testGetSipStatusSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/get_sip_status.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testGetSipStatusEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/get_sip_status.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testGetSipStatusEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/get_sip_status.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testGetVpnFileSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/get_vpn_file.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testGetVpnFileEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/get_vpn_file.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testGetVpnFileEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/get_vpn_file.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testGetVpnInformationSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/get_vpn_information.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testGetVpnInformationEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/get_vpn_information.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testGetVpnInformationEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/get_vpn_information.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testGetVpnStatusSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/get_vpn_status.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testGetVpnStatusEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/get_vpn_status.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testGetVpnStatusEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/get_vpn_status.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testGpioStateSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/gpio_state.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testGpioStateEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/gpio_state.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testGpioStateEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/gpio_state.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testHasAudioAccessMessagesSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/has_audio_access_messages.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testHasAudioAccessMessagesEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/has_audio_access_messages.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testHasAudioAccessMessagesEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/has_audio_access_messages.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testHasPjsipAudioMessageSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/has_pjsip_audio_message.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testHasPjsipAudioMessageEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/has_pjsip_audio_message.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testHasPjsipAudioMessageEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/has_pjsip_audio_message.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testHasVpnFileSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/has_vpn_file.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testHasVpnFileEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/has_vpn_file.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testHasVpnFileEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/has_vpn_file.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testIdflexUpgradeEnterpriseSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/idflex_upgrade_enterprise.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testIdflexUpgradeEnterpriseEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/idflex_upgrade_enterprise.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testIdflexUpgradeEnterpriseEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/idflex_upgrade_enterprise.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testIsValidBiometrySuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/is_valid_biometry.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testIsValidBiometryEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/is_valid_biometry.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testIsValidBiometryEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/is_valid_biometry.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testLedRgbRefreshSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/led_rgb_refresh.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testLedRgbRefreshEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/led_rgb_refresh.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testLedRgbRefreshEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/led_rgb_refresh.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testLogoChangeSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/logo_change.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testLogoChangeEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/logo_change.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testLogoChangeEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/logo_change.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testLogoDestroySuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/logo_destroy.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testLogoDestroyEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/logo_destroy.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testLogoDestroyEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/logo_destroy.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testLogoSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/logo.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testLogoEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/logo.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testLogoEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/logo.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testMakeSipCallSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/make_sip_call.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testMakeSipCallEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/make_sip_call.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testMakeSipCallEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/make_sip_call.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testMessageToScreenSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/message_to_screen.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testMessageToScreenEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/message_to_screen.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testMessageToScreenEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/message_to_screen.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testNewBiometricImageSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/new_biometric_image.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testNewBiometricImageEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/new_biometric_image.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testNewBiometricImageEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/new_biometric_image.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testNewBiometricTemplateSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/new_biometric_template.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testNewBiometricTemplateEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/new_biometric_template.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testNewBiometricTemplateEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/new_biometric_template.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testNewCardSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/new_card.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testNewCardEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/new_card.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testNewCardEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/new_card.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testNewQrcodeSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/new_qrcode.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testNewQrcodeEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/new_qrcode.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testNewQrcodeEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/new_qrcode.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testNewRexLogSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/new_rex_log.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testNewRexLogEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/new_rex_log.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testNewRexLogEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/new_rex_log.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testNewUhfTagSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/new_uhf_tag.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testNewUhfTagEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/new_uhf_tag.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testNewUhfTagEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/new_uhf_tag.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testNewUserIdAndPasswordSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/new_user_id_and_password.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testNewUserIdAndPasswordEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/new_user_id_and_password.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testNewUserIdAndPasswordEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/new_user_id_and_password.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testNewUserIdentifiedSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/new_user_identified.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testNewUserIdentifiedEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/new_user_identified.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testNewUserIdentifiedEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/new_user_identified.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testNslookupTestSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/nslookup_test.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testNslookupTestEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/nslookup_test.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testNslookupTestEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/nslookup_test.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testPasswordCreateSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/password_create.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testPasswordCreateEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/password_create.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testPasswordCreateEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/password_create.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testPinCreateSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/pin_create.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testPinCreateEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/pin_create.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testPinCreateEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/pin_create.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testPingTestSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/ping_test.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testPingTestEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/ping_test.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testPingTestEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/ping_test.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testRebootSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/reboot.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testRebootEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/reboot.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testRebootEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/reboot.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testRebootRecoverySuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/reboot_recovery.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testRebootRecoveryEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/reboot_recovery.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testRebootRecoveryEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/reboot_recovery.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testRemoteEnrollSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/remote_enroll.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testRemoteEnrollEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/remote_enroll.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testRemoteEnrollEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/remote_enroll.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testRemoteLedControlSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/remote_led_control.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testRemoteLedControlEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/remote_led_control.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testRemoteLedControlEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/remote_led_control.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testRemoteUserAuthorizationSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/remote_user_authorization.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testRemoteUserAuthorizationEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/remote_user_authorization.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testRemoteUserAuthorizationEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/remote_user_authorization.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testRemoveCustomVideoSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/remove_custom_video.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testRemoveCustomVideoEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/remove_custom_video.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testRemoveCustomVideoEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/remove_custom_video.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testReportGenerateSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/report_generate.fcgi", "{\"object\":\"users\"}");
        assertEquals(200, response.status());
    }

    @Test
    void testReportGenerateEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/report_generate.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testReportGenerateEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/report_generate.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testResetToFactoryDefaultSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/reset_to_factory_default.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testResetToFactoryDefaultEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/reset_to_factory_default.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testResetToFactoryDefaultEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/reset_to_factory_default.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSaveScreenshotSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/save_screenshot.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSaveScreenshotEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/save_screenshot.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSaveScreenshotEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/save_screenshot.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSendVideoSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/send_video.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSendVideoEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/send_video.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSendVideoEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/send_video.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSessionIsValidSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/session_is_valid.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSessionIsValidEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/session_is_valid.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSessionIsValidEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/session_is_valid.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSetAudioAccessMessageSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/set_audio_access_message.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSetAudioAccessMessageEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/set_audio_access_message.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSetAudioAccessMessageEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/set_audio_access_message.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSetConfigurationSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/set_configuration.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSetConfigurationEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/set_configuration.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSetConfigurationEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/set_configuration.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSetCustomVideoSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/set_custom_video.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSetCustomVideoEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/set_custom_video.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSetCustomVideoEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/set_custom_video.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSetNetworkInterlockSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/set_network_interlock.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSetNetworkInterlockEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/set_network_interlock.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSetNetworkInterlockEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/set_network_interlock.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSetOsdpInstallationModeSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/set_osdp_installation_mode.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSetOsdpInstallationModeEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/set_osdp_installation_mode.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSetOsdpInstallationModeEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/set_osdp_installation_mode.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSetPjsipAudioMessageSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/set_pjsip_audio_message.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSetPjsipAudioMessageEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/set_pjsip_audio_message.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSetPjsipAudioMessageEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/set_pjsip_audio_message.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSetSystemNetworkSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/set_system_network.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSetSystemNetworkEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/set_system_network.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSetSystemNetworkEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/set_system_network.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSetSystemTimeSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/set_system_time.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSetSystemTimeEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/set_system_time.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSetSystemTimeEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/set_system_time.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSetVpnFileSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/set_vpn_file.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSetVpnFileEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/set_vpn_file.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSetVpnFileEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/set_vpn_file.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSetVpnInformationSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/set_vpn_information.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSetVpnInformationEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/set_vpn_information.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSetVpnInformationEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/set_vpn_information.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSslCertificateChangeSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/ssl_certificate_change.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSslCertificateChangeEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/ssl_certificate_change.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSslCertificateChangeEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/ssl_certificate_change.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testSystemInformationSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/system_information.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testSystemInformationEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/system_information.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testSystemInformationEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/system_information.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testTemplateCreateSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/template_create.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testTemplateCreateEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/template_create.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testTemplateCreateEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/template_create.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testTemplateSyncEndSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/template_sync_end.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testTemplateSyncEndEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/template_sync_end.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testTemplateSyncEndEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/template_sync_end.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testTemplateSyncInitSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/template_sync_init.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testTemplateSyncInitEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/template_sync_init.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testTemplateSyncInitEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/template_sync_init.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testUpgradeFifteenThousandFaceTemplatesSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/upgrade_fifteen_thousand_face_templates.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testUpgradeFifteenThousandFaceTemplatesEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/upgrade_fifteen_thousand_face_templates.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testUpgradeFifteenThousandFaceTemplatesEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/upgrade_fifteen_thousand_face_templates.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testUpgradeFiftyThousandFaceTemplatesSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/upgrade_fifty_thousand_face_templates.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testUpgradeFiftyThousandFaceTemplatesEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/upgrade_fifty_thousand_face_templates.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testUpgradeFiftyThousandFaceTemplatesEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/upgrade_fifty_thousand_face_templates.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testUpgradeHundredThousandFaceTemplatesSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/upgrade_hundred_thousand_face_templates.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testUpgradeHundredThousandFaceTemplatesEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/upgrade_hundred_thousand_face_templates.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testUpgradeHundredThousandFaceTemplatesEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/upgrade_hundred_thousand_face_templates.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testUpgradeTenThousandFaceTemplatesSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/upgrade_ten_thousand_face_templates.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testUpgradeTenThousandFaceTemplatesEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/upgrade_ten_thousand_face_templates.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testUpgradeTenThousandFaceTemplatesEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/upgrade_ten_thousand_face_templates.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testUpgradeThirtyThousandFaceTemplatesSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/upgrade_thirty_thousand_face_templates.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testUpgradeThirtyThousandFaceTemplatesEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/upgrade_thirty_thousand_face_templates.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testUpgradeThirtyThousandFaceTemplatesEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/upgrade_thirty_thousand_face_templates.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testUserDestroyImageSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/user_destroy_image.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testUserDestroyImageEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/user_destroy_image.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testUserDestroyImageEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/user_destroy_image.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testUserGetImageSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/user_get_image.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testUserGetImageEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/user_get_image.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testUserGetImageEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/user_get_image.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testUserGetImageListSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/user_get_image_list.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testUserGetImageListEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/user_get_image_list.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testUserGetImageListEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/user_get_image_list.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testUserHashPasswordSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/user_hash_password.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testUserHashPasswordEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/user_hash_password.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testUserHashPasswordEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/user_hash_password.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testUserListImagesSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/user_list_images.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testUserListImagesEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/user_list_images.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testUserListImagesEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/user_list_images.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testUserSetImageSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/user_set_image.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testUserSetImageEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/user_set_image.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testUserSetImageEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/user_set_image.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testUserSetImageListSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/user_set_image_list.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testUserSetImageListEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/user_set_image_list.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testUserSetImageListEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/user_set_image_list.fcgi", null);
        assertEquals(503, response.status());
    }


    @Test
    void testUserTestImageSuccess() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(true);
        APIResponse response = post("/equipment/1/user_test_image.fcgi", null);
        assertEquals(200, response.status());
    }

    @Test
    void testUserTestImageEquipmentNotFound() throws Exception {
        when(equipmentService.findById(2L)).thenReturn(null);
        APIResponse response = post("/equipment/2/user_test_image.fcgi", null);
        assertEquals(404, response.status());
    }

    @Test
    void testUserTestImageEquipmentNotRunning() throws Exception {
        when(equipmentService.findById(1L)).thenReturn(equipment);
        when(simulationEngineService.isRunning(1L)).thenReturn(false);
        APIResponse response = post("/equipment/1/user_test_image.fcgi", null);
        assertEquals(503, response.status());
    }

}
