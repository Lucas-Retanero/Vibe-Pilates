package com.vibepilates.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/** Um relógio só, no fuso do estúdio, para os testes poderem fixar a data. */
@Configuration
public class RelogioConfig {
    @Bean
    public Clock relogio() {
        return Clock.system(ZoneId.of("America/Sao_Paulo"));
    }
}
