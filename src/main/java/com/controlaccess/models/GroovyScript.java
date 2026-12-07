package com.controlaccess.models;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "groovy_scripts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroovyScript {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Lob
    @Column(nullable = false)
    private String code;

    @Builder.Default
    @Column(nullable = false)
    private boolean enabled = true;

    @Builder.Default
    @Column(name = "periodic_execution", nullable = false)
    private boolean periodicExecution = false;

    @Column(name = "periodicity_seconds")
    private Integer periodicitySeconds;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    @Column(name = "last_execution_status", length = 20)
    private String lastExecutionStatus;

    @Column(name = "last_execution_time")
    private LocalDateTime lastExecutionTime;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
