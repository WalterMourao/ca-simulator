import com.controlaccess.dto.hikvision.HikvisionEventNotificationAlertDTO
import com.controlaccess.models.AccessLog
import com.controlaccess.models.Equipment
import com.controlaccess.models.EquipmentBrand
import com.controlaccess.models.controlId.User
import com.controlaccess.models.hikvision.HikvisionCard
import com.controlaccess.models.hikvision.HikvisionPerson
import com.controlaccess.repositories.controlId.UserSchemaRepository
import com.controlaccess.repositories.hikvision.HikvisionCardRepository
import com.controlaccess.repositories.hikvision.HikvisionPersonRepository
import com.controlaccess.services.AccessLogService
import com.controlaccess.services.EquipmentService
import com.controlaccess.services.controlId.ControlIdAuthorizationEventService
import com.controlaccess.services.hikvision.HikvisionAlarmListeningService
import com.controlaccess.services.hikvision.HikvisionEventSubscriptionService

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Script de exemplo: envia um evento de acesso aleatório para uma pessoa
 * cadastrada no equipamento especificado.
 *
 * Variáveis disponíveis no binding do simulador:
 *  - context : Spring ApplicationContext
 *  - out     : PrintWriter (saída exibida no resultado da execução)
 *  - log     : Logger SLF4J
 */

// ID do equipamento alvo (ajuste conforme o equipamento cadastrado no simulador)
Long equipmentId = 1L

def equipmentService = context.getBean(EquipmentService)
Equipment equipment = equipmentService.findById(equipmentId)

def random = new Random()

if (equipment.brand == EquipmentBrand.CONTROL_ID) {
    def userRepo = context.getBean(UserSchemaRepository)
    def authEventService = context.getBean(ControlIdAuthorizationEventService)

    List<User> users = userRepo.findAll(equipment)
    if (users.isEmpty()) {
        println "Nenhuma pessoa cadastrada no equipamento Control iD '${equipment.name}' (ID: ${equipment.id})."
        return
    }

    User chosen = users[random.nextInt(users.size())]
    authEventService.triggerAuthorizationByUserId(equipment.id, chosen.id)

    println "Evento de acesso enviado (Control iD) -> Equipamento: '${equipment.name}' (ID: ${equipment.id}), Pessoa: '${chosen.name}' (ID: ${chosen.id})."

} else if (equipment.brand == EquipmentBrand.HIKVISION) {
    def personRepo = context.getBean(HikvisionPersonRepository)
    def cardRepo = context.getBean(HikvisionCardRepository)
    def subscriptionService = context.getBean(HikvisionEventSubscriptionService)
    def alarmListeningService = context.getBean(HikvisionAlarmListeningService)
    def accessLogService = context.getBean(AccessLogService)

    List<HikvisionPerson> people = personRepo.findByEquipmentId(equipment.id)
    if (people.isEmpty()) {
        println "Nenhuma pessoa cadastrada no equipamento Hikvision '${equipment.name}' (ID: ${equipment.id})."
        return
    }

    HikvisionPerson chosen = people[random.nextInt(people.size())]
    List<HikvisionCard> cards = cardRepo.findByPersonIdOrderByCardNoAsc(chosen.id)
    String cardNo = cards.isEmpty() ? null : cards[0].cardNo
    String devIndex = String.valueOf(equipment.id)
    String doorName = "Door 1"
    Integer majorEventType = 5   // Access Control Event
    Integer subEventType = 75    // Authenticated / Access Granted

    // 1. Publica para clientes conectados via stream de subscrição Hikvision
    subscriptionService.publishAccessEvent(
            equipment.id,
            devIndex,
            doorName,
            majorEventType,
            subEventType,
            cardNo,
            chosen.employeeNo
    )

    // 2. Despacha para servidores de Alarm Listening configurados no equipamento
    String nowIso = DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.now())
    def alert = HikvisionEventNotificationAlertDTO.builder()
            .eventNotificationAlert(
                    HikvisionEventNotificationAlertDTO.EventNotificationAlertData.builder()
                            .channelID("1")
                            .dateTime(nowIso)
                            .activePostCount(1)
                            .eventType("AccessControllerEvent")
                            .eventState("active")
                            .eventDescription("Access Controller Event")
                            .devIndex(devIndex)
                            .channelName(doorName)
                            .accessControllerEvent(
                                    HikvisionEventNotificationAlertDTO.AccessControllerEventData.builder()
                                            .deviceName(doorName)
                                            .majorEventType(majorEventType)
                                            .subEventType(subEventType)
                                            .cardNo(cardNo)
                                            .employeeNoString(chosen.employeeNo)
                                            .build()
                            )
                            .build()
            )
            .build()
    alarmListeningService.dispatchAccessEvent(equipment, alert)

    // 3. Registra no histórico de acessos do simulador
    AccessLog accessLog = new AccessLog()
    accessLog.setEquipment(equipment)
    accessLog.setPersonName(chosen.name)
    accessLog.setStatus("Acesso Concedido")
    accessLog.setTimestamp(LocalDateTime.now())
    accessLogService.save(accessLog)

    println "Evento de acesso enviado (Hikvision) -> Equipamento: '${equipment.name}' (ID: ${equipment.id}), Pessoa: '${chosen.name}' (employeeNo: ${chosen.employeeNo}, cardNo: ${cardNo ?: 'N/A'})."

} else {
    println "Marca de equipamento não suportada: ${equipment.brand}"
}
