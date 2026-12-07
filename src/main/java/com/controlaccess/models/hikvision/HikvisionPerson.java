package com.controlaccess.models.hikvision;

import com.controlaccess.models.Equipment;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "hikvision_person")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = {"equipment", "cards", "faces", "fingerprints"})
@EqualsAndHashCode(exclude = {"equipment", "cards", "faces", "fingerprints"})
public class HikvisionPerson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    /**
     * Legacy document field, kept synchronized with employeeNo.
     */
    @Column(nullable = false)
    private String document;

    @Column(name = "employee_no")
    private String employeeNo;

    @Builder.Default
    @Column(name = "user_type")
    private String userType = "normal";

    @Column(name = "valid_begin_time")
    private String validBeginTime;

    @Column(name = "valid_end_time")
    private String validEndTime;

    @Builder.Default
    @Column(name = "time_type")
    private String timeType = "local";

    @Builder.Default
    @Column(name = "enable_valid")
    private Boolean enableValid = true;

    @Column(name = "door_right")
    private String doorRight;

    private String password;

    @Column(name = "local_ui_right")
    private Boolean localUiRight;

    private String gender;

    @Column(columnDefinition = "VARCHAR(4000)")
    private String apiPayload;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @Builder.Default
    @OneToMany(mappedBy = "person", cascade = CascadeType.ALL, orphanRemoval = true)
    private java.util.List<HikvisionCard> cards = new java.util.ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "person", cascade = CascadeType.ALL, orphanRemoval = true)
    private java.util.List<HikvisionFace> faces = new java.util.ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "person", cascade = CascadeType.ALL, orphanRemoval = true)
    private java.util.List<HikvisionFingerprint> fingerprints = new java.util.ArrayList<>();


    @PrePersist
    @PreUpdate
    public void syncIdentifiers() {
        if (this.employeeNo != null && (this.document == null || this.document.isEmpty())) {
            this.document = this.employeeNo;
        } else if (this.document != null && (this.employeeNo == null || this.employeeNo.isEmpty())) {
            this.employeeNo = this.document;
        }
    }
}
