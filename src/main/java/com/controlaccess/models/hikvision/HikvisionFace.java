package com.controlaccess.models.hikvision;

import com.controlaccess.models.Equipment;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "hikvision_faces", indexes = {
        @Index(name = "idx_hikface_eq_person", columnList = "equipment_id, person_id"),
        @Index(name = "idx_hikface_eq_lib", columnList = "equipment_id, face_lib_type")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = {"person", "equipment", "imageBytes"})
@EqualsAndHashCode(exclude = {"person", "equipment", "imageBytes"})
public class HikvisionFace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "person_id", nullable = false)
    private HikvisionPerson person;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @Builder.Default
    @Column(name = "face_lib_type", nullable = false)
    private String faceLibType = "blackFD";

    @Column(name = "face_url")
    private String faceUrl;

    @Lob
    @Column(name = "image_bytes")
    private byte[] imageBytes;

    @Builder.Default
    @Column(name = "content_type")
    private String contentType = "image/jpeg";

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (updatedAt == null) {
            updatedAt = LocalDateTime.now();
        }
        if (faceLibType == null || faceLibType.trim().isEmpty()) {
            faceLibType = "blackFD";
        }
        if (contentType == null || contentType.trim().isEmpty()) {
            contentType = "image/jpeg";
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
