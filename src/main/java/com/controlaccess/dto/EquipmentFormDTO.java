package com.controlaccess.dto;

import com.controlaccess.models.Equipment;
import com.controlaccess.models.EquipmentBrand;
import com.controlaccess.models.EquipmentType;
import com.controlaccess.util.EquipmentConfigHelper;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentFormDTO {
    private Long id;

    @NotBlank(message = "O nome é obrigatório")
    private String name;

    @NotNull(message = "A porta é obrigatória")
    @Min(value = 1024, message = "A porta mínima é 1024")
    @Max(value = 65535, message = "A porta máxima é 65535")
    private Integer port;

    @NotNull(message = "O tipo do equipamento é obrigatório")
    private EquipmentType type;

    @NotNull(message = "A marca do equipamento é obrigatória")
    private EquipmentBrand brand;

    private String login;
    private String password;
    private String configuration;

    public static EquipmentFormDTO fromEntity(Equipment entity) {
        if (entity == null) {
            return new EquipmentFormDTO();
        }
        return EquipmentFormDTO.builder()
                .id(entity.getId())
                .name(entity.getName())
                .port(entity.getPort())
                .type(entity.getType())
                .brand(entity.getBrand())
                .login(EquipmentConfigHelper.getLogin(entity.getConfiguration()))
                .password(EquipmentConfigHelper.getPassword(entity.getConfiguration()))
                .configuration(entity.getConfiguration())
                .build();
    }

    public Equipment toEntity(String existingConfig) {
        Equipment entity = new Equipment();
        entity.setId(this.id);
        entity.setName(this.name);
        entity.setPort(this.port);
        entity.setType(this.type);
        entity.setBrand(this.brand);
        String baseConfig = existingConfig != null ? existingConfig : this.configuration;
        entity.setConfiguration(EquipmentConfigHelper.updateCredentials(baseConfig, this.login, this.password));
        return entity;
    }
}
