package com.controlaccess.services.controlId;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.controlId.AccessRule;
import com.controlaccess.models.controlId.Group;
import com.controlaccess.models.controlId.User;
import com.controlaccess.repositories.controlId.AccessRuleSchemaRepository;
import com.controlaccess.repositories.controlId.GroupAccessRuleSchemaRepository;
import com.controlaccess.repositories.controlId.GroupSchemaRepository;
import com.controlaccess.repositories.controlId.UserGroupSchemaRepository;
import com.controlaccess.repositories.controlId.UserSchemaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ControlIdObjectSyncHelper {

    private static final Logger logger = LoggerFactory.getLogger(ControlIdObjectSyncHelper.class);

    private final UserSchemaRepository userSchemaRepository;
    private final GroupSchemaRepository groupSchemaRepository;
    private final UserGroupSchemaRepository userGroupSchemaRepository;
    private final AccessRuleSchemaRepository accessRuleSchemaRepository;
    private final GroupAccessRuleSchemaRepository groupAccessRuleSchemaRepository;

    public ControlIdObjectSyncHelper(UserSchemaRepository userSchemaRepository,
                                     GroupSchemaRepository groupSchemaRepository,
                                     UserGroupSchemaRepository userGroupSchemaRepository,
                                     AccessRuleSchemaRepository accessRuleSchemaRepository,
                                     GroupAccessRuleSchemaRepository groupAccessRuleSchemaRepository) {
        this.userSchemaRepository = userSchemaRepository;
        this.groupSchemaRepository = groupSchemaRepository;
        this.userGroupSchemaRepository = userGroupSchemaRepository;
        this.accessRuleSchemaRepository = accessRuleSchemaRepository;
        this.groupAccessRuleSchemaRepository = groupAccessRuleSchemaRepository;
    }

    public void syncLegacyEntity(Equipment equipment, String objectType, Map<String, Object> map, Long id, String content) {
        if (equipment == null || objectType == null || map == null) {
            return;
        }

        try {
            if ("users".equals(objectType)) {
                User u = new User();
                u.setId(id);
                u.setName(map.get("name") != null ? map.get("name").toString() : "");
                u.setDocument(map.get("registration") != null ? map.get("registration").toString()
                        : (map.get("document") != null ? map.get("document").toString() : ""));
                u.setApiPayload(content != null ? content : "{}");
                userSchemaRepository.save(equipment, u);
            } else if ("groups".equals(objectType)) {
                Group g = new Group();
                g.setId(id);
                g.setName(map.get("name") != null ? map.get("name").toString() : "");
                g.setApiPayload(content != null ? content : "{}");
                groupSchemaRepository.save(equipment, g);
            } else if ("user_groups".equals(objectType)) {
                Object uId = map.get("user_id");
                Object gId = map.get("group_id");
                if (uId != null && gId != null) {
                    userGroupSchemaRepository.add(equipment, Long.valueOf(uId.toString()), Long.valueOf(gId.toString()));
                }
            } else if ("access_rules".equals(objectType)) {
                AccessRule ar = new AccessRule();
                ar.setId(id);
                ar.setName(map.get("name") != null ? map.get("name").toString() : "");
                if (map.get("type") != null) ar.setType(Integer.valueOf(map.get("type").toString()));
                if (map.get("priority") != null) ar.setPriority(Integer.valueOf(map.get("priority").toString()));
                ar.setApiPayload(content != null ? content : "{}");
                accessRuleSchemaRepository.save(equipment, ar);
            } else if ("group_access_rules".equals(objectType)) {
                Object gId = map.get("group_id");
                Object arId = map.get("access_rule_id");
                if (gId != null && arId != null) {
                    groupAccessRuleSchemaRepository.add(equipment, Long.valueOf(gId.toString()), Long.valueOf(arId.toString()));
                }
            }
        } catch (Exception e) {
            logger.warn("Aviso ao sincronizar entidade legada '{}' para equipamento {}: {}", objectType, equipment.getId(), e.getMessage());
        }
    }

    public void syncLegacyDelete(Equipment equipment, String objectType, Long id) {
        if (equipment == null || objectType == null || id == null) {
            return;
        }

        try {
            if ("users".equals(objectType)) {
                userSchemaRepository.deleteById(equipment, id);
            } else if ("groups".equals(objectType)) {
                groupSchemaRepository.deleteById(equipment, id);
            } else if ("access_rules".equals(objectType)) {
                accessRuleSchemaRepository.deleteById(equipment, id);
            }
        } catch (Exception e) {
            logger.warn("Aviso ao sincronizar exclusao legada de '{}' id {} para equipamento {}: {}", objectType, id, equipment.getId(), e.getMessage());
        }
    }
}
