package com.controlaccess.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "equipment", uniqueConstraints = @UniqueConstraint(columnNames = "port"))
@EntityListeners(EquipmentEntityListener.class)
@Data
@NoArgsConstructor
public class Equipment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "O nome é obrigatório")
    private String name;

    @NotNull(message = "A porta é obrigatória")
    @Min(value = 1024, message = "A porta mínima é 1024")
    @Max(value = 65535, message = "A porta máxima é 65535")
    @Column(unique = true)
    private Integer port;

    @NotNull(message = "O tipo do equipamento é obrigatório")
    @Enumerated(EnumType.STRING)
    private EquipmentType type;

    @NotNull(message = "A marca do equipamento é obrigatória")
    @Enumerated(EnumType.STRING)
    private EquipmentBrand brand;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String configuration;

    private boolean active = true;
}
