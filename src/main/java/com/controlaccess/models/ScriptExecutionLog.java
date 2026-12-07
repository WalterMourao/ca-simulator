package com.controlaccess.models;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "script_execution_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScriptExecutionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "script_id", nullable = false)
    private Long scriptId;

    @Column(name = "script_name", length = 150)
    private String scriptName;

    @Column(name = "execution_type", nullable = false, length = 20)
    private String executionType; // IMMEDIATE, SCHEDULED

    @Column(nullable = false, length = 20)
    private String status; // SUCCESS, FAILURE

    @Column(name = "execution_time", nullable = false)
    private LocalDateTime executionTime;

    @Column(name = "duration_ms", nullable = false)
    private Long durationMs;

    @Lob
    @Column(name = "output_message")
    private String outputMessage;

    @Lob
    @Column(name = "error_message")
    private String errorMessage;
}
