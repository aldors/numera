package com.aldo.auth_service.scheduler;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.aldo.auth_service.repository.RefreshTokenRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class RefreshTokenLimpiezaScheduler {

    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${refresh-token.limpieza.retencion-dias:7}")
    private long retencionDias;

    @Scheduled(cron = "${refresh-token.limpieza.cron:0 0 3 * * *}")
    @Transactional
    public void limpiarRefreshTokens() {
        
        Instant corte = Instant.now().minus(Duration.ofDays(retencionDias));
        int eliminados = refreshTokenRepository.eliminarRevocadosYExpirados(corte);
        log.info("Eliminados {} refresh tokens revocados o expirados con corte anterior a {}", eliminados, corte);
    }
}
