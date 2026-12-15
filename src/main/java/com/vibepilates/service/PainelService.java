package com.vibepilates.service;

import com.vibepilates.model.*;
import com.vibepilates.model.dto.PainelResumo;
import com.vibepilates.repository.MatriculaRepository;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class PainelService {

    private final MongoTemplate mongo;
    private final MatriculaRepository matriculas;
    private final AgendaService agenda;
    private final FinanceiroService financeiro;
    private final Clock relogio;

    public PainelService(MongoTemplate mongo, MatriculaRepository matriculas, AgendaService agenda, FinanceiroService financeiro, Clock relogio) {
        this.mongo = mongo;
        this.matriculas = matriculas;
        this.agenda = agenda;
        this.financeiro = financeiro;
        this.relogio = relogio;
    }

    public PainelResumo resumo() {
        LocalDate hoje = LocalDate.now(relogio);
        String h = hoje.toString(), fim = hoje.plusDays(6).toString();
        agenda.gerarProximasSemanas(1);
        financeiro.marcarAtrasados();

        long alunos = matriculas.findAll().stream()
                .filter(m -> m.getSituacao() == null || "ATIVA".equals(m.getSituacao()))
                .filter(m -> m.getInicio() == null || !LocalDate.parse(m.getInicio()).isAfter(hoje))
                .filter(m -> m.getFim() == null || !LocalDate.parse(m.getFim()).isBefore(hoje))
                .map(Matrícula::getIdUsuario).distinct().count();

        long aulasHoje = mongo.count(Query.query(where("data").is(h)), Aula.class);
        long reservasHoje = mongo.count(Query.query(where("data").is(h).and("situacao").ne(SituacaoReserva.CANCELADA)), Reserva.class);
        long reservas7 = mongo.count(Query.query(where("data").gte(h).lte(fim).and("situacao").ne(SituacaoReserva.CANCELADA)), Reserva.class);
        long capacidade = mongo.find(Query.query(where("data").gte(h).lte(fim)), Aula.class).stream().mapToLong(Aula::getCapacidade).sum();
        int ocupacao = capacidade == 0 ? 0 : (int) Math.round(100.0 * reservas7 / capacidade);

        String mes = h.substring(0, 7);
        BigDecimal receita = soma(mongo.find(Query.query(where("situacao").is(SituacaoPagamento.PAGO).and("pagoEm").regex("^" + mes)), Pagamento.class));
        List<Pagamento> atrasados = mongo.find(Query.query(where("situacao").is(SituacaoPagamento.ATRASADO)), Pagamento.class);

        return new PainelResumo(alunos, aulasHoje, reservasHoje, reservas7, ocupacao,
                receita.setScale(2).toPlainString(), atrasados.size(), soma(atrasados).setScale(2).toPlainString());
    }

    private static BigDecimal soma(List<Pagamento> lista) {
        return lista.stream().map(Pagamento::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
