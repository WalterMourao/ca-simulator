package com.controlaccess.models.hikvision;

import com.controlaccess.models.Equipment;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "hikvision_fingerprints",
       uniqueConstraints = {
           @UniqueConstraint(columnNames = {"person_id", "fingerPrintID"})
       })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HikvisionFingerprint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Equipment equipment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "person_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private HikvisionPerson person;

    @Column(nullable = false)
    private Integer fingerPrintID;

    @Column(nullable = false, length = 50)
    @Builder.Default
    private String fingerType = "normalFP";

    @Lob
    @Column(nullable = false)
    private String fingerData;

    @Column(nullable = false)
    @Builder.Default
    private Integer cardReaderNo = 1;

    @Column(length = 255)
    private String leaderFP;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
