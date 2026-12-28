package com.aldo.auth_service.scheduler;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.aldo.auth_service.repository.RefreshTokenRepository;

@ExtendWith(MockitoExtension.class)
public class RefreshTokenLimpiezaSchedulerTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @InjectMocks
    private RefreshTokenLimpiezaScheduler limpiezaScheduler;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(limpiezaScheduler, "retencionDias", 7L);
    }

    @Test
    void limpiarRefreshTokens_deberiaEliminarConCorteDeSieteDias() {

        when(refreshTokenRepository.eliminarRevocadosYExpirados(any(Instant.class))).thenReturn(3);

        limpiezaScheduler.limpiarRefreshTokens();

        ArgumentCaptor<Instant> corteCaptor = ArgumentCaptor.forClass(Instant.class);
        verify(refreshTokenRepository).eliminarRevocadosYExpirados(corteCaptor.capture());

        Instant esperado = Instant.now().minus(Duration.ofDays(7));
        assertTrue(corteCaptor.getValue().isAfter(esperado.minusSeconds(5)));
        assertTrue(corteCaptor.getValue().isBefore(esperado.plusSeconds(5)));
    }

    @Test
    void limpiarRefreshTokens_deberiaRespetarRetencionConfigurada() {

        ReflectionTestUtils.setField(limpiezaScheduler, "retencionDias", 30L);
        when(refreshTokenRepository.eliminarRevocadosYExpirados(any(Instant.class))).thenReturn(0);

        limpiezaScheduler.limpiarRefreshTokens();

        ArgumentCaptor<Instant> corteCaptor = ArgumentCaptor.forClass(Instant.class);
        verify(refreshTokenRepository).eliminarRevocadosYExpirados(corteCaptor.capture());

        Instant esperado = Instant.now().minus(Duration.ofDays(30));
        assertTrue(corteCaptor.getValue().isAfter(esperado.minusSeconds(5)));
        assertTrue(corteCaptor.getValue().isBefore(esperado.plusSeconds(5)));
    }

    @Test
    void limpiarRefreshTokens_cuandoNoHayTokensALimpiarNoDeberiaFallar() {

        when(refreshTokenRepository.eliminarRevocadosYExpirados(any(Instant.class))).thenReturn(0);

        limpiezaScheduler.limpiarRefreshTokens();

        verify(refreshTokenRepository).eliminarRevocadosYExpirados(any(Instant.class));
    }
    
}
