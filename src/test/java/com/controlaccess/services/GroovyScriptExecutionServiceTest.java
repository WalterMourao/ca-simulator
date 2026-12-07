package com.controlaccess.services;

import com.controlaccess.dto.ScriptExecutionResultDTO;
import com.controlaccess.models.GroovyScript;
import com.controlaccess.models.ScriptExecutionLog;
import com.controlaccess.repositories.GroovyScriptRepository;
import com.controlaccess.repositories.ScriptExecutionLogRepository;
import com.controlaccess.services.impl.GroovyScriptExecutionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GroovyScriptExecutionServiceTest {

    @Mock
    private GroovyScriptRepository scriptRepository;

    @Mock
    private ScriptExecutionLogRepository logRepository;

    @Mock
    private ThreadPoolTaskScheduler taskScheduler;

    @Mock
    private ApplicationContext applicationContext;

    private GroovyScriptExecutionServiceImpl executionService;

    @BeforeEach
    void setUp() {
        executionService = new GroovyScriptExecutionServiceImpl(
                scriptRepository,
                logRepository,
                taskScheduler,
                applicationContext
        );
    }

    @Test
    @DisplayName("Caminho feliz: Execução de script válido captura saída e retorna SUCCESS")
    void testExecuteScript_Success() {
        GroovyScript script = GroovyScript.builder()
                .id(1L)
                .name("Script Teste")
                .code("def a = 10; def b = 20; println 'Soma=' + (a + b); return 'OK'")
                .enabled(true)
                .build();

        when(scriptRepository.findById(1L)).thenReturn(Optional.of(script));
        when(scriptRepository.save(any(GroovyScript.class))).thenAnswer(i -> i.getArgument(0));

        ScriptExecutionResultDTO result = executionService.executeScript(1L);

        assertThat(result.getStatus()).isEqualTo("SUCCESS");
        assertThat(result.getErrorMessage()).isNull();
        assertThat(result.getOutput()).contains("Soma=30");
        assertThat(result.getOutput()).contains("OK");
        assertThat(script.getLastExecutionStatus()).isEqualTo("SUCCESS");

        verify(logRepository, times(1)).save(any(ScriptExecutionLog.class));
    }

    @Test
    @DisplayName("Cenário de Exceção 1: Erro de sintaxe Groovy captura falha e não quebra a aplicação")
    void testExecuteScript_SyntaxError() {
        GroovyScript script = GroovyScript.builder()
                .id(2L)
                .name("Script com Erro de Sintaxe")
                .code("def a = ; println a") // sintaxe inválida
                .enabled(true)
                .build();

        when(scriptRepository.findById(2L)).thenReturn(Optional.of(script));
        when(scriptRepository.save(any(GroovyScript.class))).thenAnswer(i -> i.getArgument(0));

        ScriptExecutionResultDTO result = executionService.executeScript(2L);

        assertThat(result.getStatus()).isEqualTo("FAILURE");
        assertThat(result.getErrorMessage()).isNotNull();
        assertThat(result.getOutput()).contains("[ERRO]");
        assertThat(script.getLastExecutionStatus()).isEqualTo("FAILURE");

        verify(logRepository, times(1)).save(any(ScriptExecutionLog.class));
    }

    @Test
    @DisplayName("Cenário de Exceção 2: Exceção explícita em runtime é tratada e gravada no log")
    void testExecuteScript_RuntimeException() {
        GroovyScript script = GroovyScript.builder()
                .id(3L)
                .name("Script com Runtime Exception")
                .code("throw new IllegalArgumentException('Simulando falha de validação no script!')")
                .enabled(true)
                .build();

        when(scriptRepository.findById(3L)).thenReturn(Optional.of(script));
        when(scriptRepository.save(any(GroovyScript.class))).thenAnswer(i -> i.getArgument(0));

        ScriptExecutionResultDTO result = executionService.executeScript(3L);

        assertThat(result.getStatus()).isEqualTo("FAILURE");
        assertThat(result.getErrorMessage()).contains("Simulando falha de validação no script!");
        assertThat(script.getLastExecutionStatus()).isEqualTo("FAILURE");

        verify(logRepository, times(1)).save(any(ScriptExecutionLog.class));
    }

    @Test
    @DisplayName("Cenário de Exceção 3: Script inexistente por ID lança IllegalArgumentException")
    void testExecuteScript_NotFound() {
        when(scriptRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> executionService.executeScript(999L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Script não encontrado com ID: 999");
    }

    @Test
    @DisplayName("Agendamento: Script periódico com periodicidade válida invoca taskScheduler")
    void testScheduleScript_Success() {
        GroovyScript script = GroovyScript.builder()
                .id(10L)
                .name("Script Agendado")
                .code("println 'executando periodicamente'")
                .enabled(true)
                .periodicExecution(true)
                .periodicitySeconds(15)
                .build();

        executionService.scheduleScript(script);

        verify(taskScheduler, times(1)).scheduleWithFixedDelay(any(Runnable.class), any(java.time.Duration.class));
    }
}
