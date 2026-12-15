package com.vibepilates.config;

import com.vibepilates.service.AgendaService;
import com.vibepilates.service.FinanceiroService;
import com.vibepilates.service.LembreteService;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
public class TarefasAgendadas {

    private final AgendaService agenda;
    private final FinanceiroService financeiro;
    private final LembreteService lembretes;

    public TarefasAgendadas(AgendaService agenda, FinanceiroService financeiro, LembreteService lembretes) {
        this.agenda = agenda;
        this.financeiro = financeiro;
        this.lembretes = lembretes;
    }

    @Scheduled(cron = "0 0 2 * * *", zone = "America/Sao_Paulo")
    public void gerarAulas() { agenda.gerarProximasSemanas(4); }

    @Scheduled(cron = "0 30 2 * * *", zone = "America/Sao_Paulo")
    public void marcarAtrasados() { financeiro.marcarAtrasados(); }

    @Scheduled(cron = "0 0 18 * * *", zone = "America/Sao_Paulo")
    public void lembretes() { lembretes.enviarLembretesDeAmanha(); }
}
