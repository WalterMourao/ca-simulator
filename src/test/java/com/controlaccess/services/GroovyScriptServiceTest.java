package com.controlaccess.services;

import com.controlaccess.dto.GroovyScriptFormDTO;
import com.controlaccess.models.GroovyScript;
import com.controlaccess.repositories.GroovyScriptRepository;
import com.controlaccess.repositories.ScriptExecutionLogRepository;
import com.controlaccess.services.impl.GroovyScriptServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GroovyScriptServiceTest {

    @Mock
    private GroovyScriptRepository scriptRepository;

    @Mock
    private ScriptExecutionLogRepository logRepository;

    @Mock
    private GroovyScriptExecutionService executionService;

    private GroovyScriptServiceImpl scriptService;

    @BeforeEach
    void setUp() {
        scriptService = new GroovyScriptServiceImpl(scriptRepository, logRepository, executionService);
    }

    @Test
    @DisplayName("Caminho feliz: Salvar novo script com sucesso e acionar agendamento se periódico")
    void testSave_NewPeriodicScript_Success() {
        GroovyScriptFormDTO dto = GroovyScriptFormDTO.builder()
                .name("Script Teste")
                .description("Descrição do teste")
                .code("println 'Hello'")
                .enabled(true)
                .periodicExecution(true)
                .periodicitySeconds(30)
                .build();

        when(scriptRepository.save(any(GroovyScript.class))).thenAnswer(invocation -> {
            GroovyScript s = invocation.getArgument(0);
            s.setId(1L);
            return s;
        });

        GroovyScript saved = scriptService.save(dto);

        assertThat(saved.getId()).isEqualTo(1L);
        assertThat(saved.getName()).isEqualTo("Script Teste");
        verify(executionService, times(1)).scheduleScript(any(GroovyScript.class));
    }

    @Test
    @DisplayName("Cenário de Exceção: Falha ao salvar quando periodicidade não for informada ou menor/igual a zero")
    void testSave_PeriodicExecutionWithoutPeriodicity_ThrowsException() {
        GroovyScriptFormDTO dto = GroovyScriptFormDTO.builder()
                .name("Script Invalido")
                .code("println 'Hello'")
                .periodicExecution(true)
                .periodicitySeconds(0)
                .build();

        assertThatThrownBy(() -> scriptService.save(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("A periodicidade deve ser maior que zero");
    }

    @Test
    @DisplayName("Cenário de Exceção: Falha ao salvar quando data inicial for posterior ou igual à final")
    void testSave_StartDateAfterEndDate_ThrowsException() {
        LocalDateTime now = LocalDateTime.now();
        GroovyScriptFormDTO dto = GroovyScriptFormDTO.builder()
                .name("Script Datas Invalidas")
                .code("println 'Hello'")
                .periodicExecution(true)
                .periodicitySeconds(10)
                .startDate(now.plusDays(2))
                .endDate(now.plusDays(1))
                .build();

        assertThatThrownBy(() -> scriptService.save(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("A data final deve ser posterior à data inicial");
    }

    @Test
    @DisplayName("Exclusão: Cancela agendamento e remove do repositório")
    void testDeleteById_CancelsScheduleAndDeletes() {
        scriptService.deleteById(5L);

        verify(executionService, times(1)).cancelScheduledScript(5L);
        verify(scriptRepository, times(1)).deleteById(5L);
    }
}
