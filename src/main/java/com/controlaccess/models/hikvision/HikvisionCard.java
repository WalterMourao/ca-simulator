package com.controlaccess.models.hikvision;

import com.controlaccess.models.Equipment;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "hikvision_card", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"equipment_id", "card_no"})
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = {"person", "equipment"})
@EqualsAndHashCode(exclude = {"person", "equipment"})
public class HikvisionCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "card_no", nullable = false)
    private String cardNo;

    @Builder.Default
    @Column(name = "card_type", nullable = false)
    private String cardType = "normalCard";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "person_id", nullable = false)
    private HikvisionPerson person;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (cardType == null || cardType.trim().isEmpty()) {
            cardType = "normalCard";
        }
    }
}
