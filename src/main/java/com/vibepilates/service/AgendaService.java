package com.vibepilates.service;

import com.mongodb.client.result.UpdateResult;
import com.vibepilates.model.*;
import com.vibepilates.model.dto.AulaResposta;
import com.vibepilates.model.dto.PresencaRequest;
import com.vibepilates.model.dto.ReservaResposta;
import com.vibepilates.model.embedded.AulaDisponivel;
import com.vibepilates.model.embedded.HorarioDisponivel;
import com.vibepilates.repository.MatriculaRepository;
import com.vibepilates.repository.PoloRepository;
import com.vibepilates.repository.UsuarioRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.text.Normalizer;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class AgendaService {

    static final Duration AVISO_CANCELAMENTO = Duration.ofHours(3);
    static final int CAPACIDADE_PADRAO = 6;
    static final int MAXIMO_DIAS = 62;
    static final String[] DIAS = {"Segunda-feira", "Terça-feira", "Quarta-feira", "Quinta-feira", "Sexta-feira", "Sábado", "Domingo"};

    private final MongoTemplate mongo;
    private final PoloRepository polos;
    private final MatriculaRepository matriculas;
    private final UsuarioRepository usuarios;
    private final Clock relogio;

    public AgendaService(MongoTemplate mongo, PoloRepository polos, MatriculaRepository matriculas,
                         UsuarioRepository usuarios, Clock relogio) {
        this.mongo = mongo;
        this.polos = polos;
        this.matriculas = matriculas;
        this.usuarios = usuarios;
        this.relogio = relogio;
    }

    // ---------- agenda ----------

    public List<AulaResposta> listar(String idPolo, String de, String ate, String idUsuario) {
        LocalDate inicio = data(de), fim = data(ate);
        if (fim.isBefore(inicio) || Duration.between(inicio.atStartOfDay(), fim.atStartOfDay()).toDays() > MAXIMO_DIAS) {
            throw erro(HttpStatus.BAD_REQUEST, "Escolha um período de até " + MAXIMO_DIAS + " dias.");
        }
        Polo polo = polos.findById(idPolo).orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Unidade não encontrada."));
        gerar(polo, inicio, fim);

        List<Aula> lista = mongo.find(Query.query(where("idPolo").is(idPolo).and("data").gte(de).lte(ate))
                .with(Sort.by("data", "horaInicio", "modalidade")), Aula.class);
        Map<String, String> minhas = mongo.find(Query.query(where("idUsuario").is(idUsuario)
                        .and("situacao").ne(SituacaoReserva.CANCELADA)
                        .and("idAula").in(lista.stream().map(Aula::getId).toList())), Reserva.class)
                .stream().collect(Collectors.toMap(Reserva::getIdAula, Reserva::getId));
        return lista.stream().map(a -> AulaResposta.de(a, minhas.get(a.getId()))).toList();
    }

    /** Gera as aulas de hoje até daqui a N semanas, em todas as unidades. */
    public void gerarProximasSemanas(int semanas) {
        LocalDate hoje = LocalDate.now(relogio);
        for (Polo polo : polos.findAll()) gerar(polo, hoje, hoje.plusWeeks(semanas).minusDays(1));
    }

    private void gerar(Polo polo, LocalDate de, LocalDate ate) {
        if (polo.getAulasDisponiveis() == null) return;
        for (AulaDisponivel a : polo.getAulasDisponiveis()) {
            if (a.getHorarios() == null) continue;
            for (LocalDate d = de; !d.isAfter(ate); d = d.plusDays(1)) {
                if (!DIAS[d.getDayOfWeek().getValue() - 1].equals(a.getDiadasemana())) continue;
                for (HorarioDisponivel h : a.getHorarios()) {
                    if (h.getHoraInicio() == null || h.getHoraFim() == null) continue;
                    String id = idAula(polo.getIdPolo(), d, h, a);
                    mongo.upsert(Query.query(where("_id").is(id)), new Update()
                            .setOnInsert("idPolo", polo.getIdPolo())
                            .setOnInsert("modalidade", a.getModalidade())
                            .setOnInsert("diaSemana", a.getDiadasemana())
                            .setOnInsert("data", d.toString())
                            .setOnInsert("horaInicio", h.getHoraInicio().toString())
                            .setOnInsert("horaFim", h.getHoraFim().toString())
                            .setOnInsert("professor", h.getProfessor())
                            .setOnInsert("capacidade", h.getCapacidade() != null && h.getCapacidade() > 0 ? h.getCapacidade() : CAPACIDADE_PADRAO)
                            .setOnInsert("vagasOcupadas", 0), Aula.class);
                }
            }
        }
    }

    static String idAula(String idPolo, LocalDate d, HorarioDisponivel h, AulaDisponivel a) {
        return String.join("_", idPolo, d.toString(), h.getHoraInicio().toString(), slug(a.getModalidade()), slug(h.getProfessor()));
    }

    static String slug(String s) {
        if (s == null) return "x";
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase().replaceAll("[^a-z0-9]+", "-");
    }

    // ---------- reservar ----------

    public ReservaResposta reservar(String idAula, String idUsuario) {
        Aula aula = mongo.findById(idAula, Aula.class);
        if (aula == null) throw erro(HttpStatus.NOT_FOUND, "Aula não encontrada.");
        LocalDate dia = LocalDate.parse(aula.getData());
        if (!inicioDa(aula).isAfter(agora())) throw erro(HttpStatus.CONFLICT, "Esta aula já começou.");

        Matrícula matricula = matriculaValida(idUsuario, aula.getIdPolo(), dia)
                .orElseThrow(() -> erro(HttpStatus.FORBIDDEN, "Você precisa de uma matrícula ativa nesta unidade para reservar."));
        int limite = limiteSemanal(matricula.getFrequencia());
        if (limite > 0 && reservasNaSemana(idUsuario, dia) >= limite) {
            throw erro(HttpStatus.CONFLICT, "Você já reservou " + limite + " aula(s) nesta semana, o limite do seu plano. Cancele uma para trocar.");
        }

        // A vaga é tomada por uma atualização atômica: só conta se ainda houver lugar.
        Aula ocupada = mongo.findAndModify(
                Query.query(where("_id").is(idAula).and("vagasOcupadas").lt(aula.getCapacidade())),
                new Update().inc("vagasOcupadas", 1), FindAndModifyOptions.options().returnNew(true), Aula.class);
        if (ocupada == null) throw erro(HttpStatus.CONFLICT, "Turma lotada.");

        String id = idAula + "|" + idUsuario;
        Reserva r = new Reserva();
        r.setId(id);
        r.setIdAula(idAula);
        r.setIdPolo(aula.getIdPolo());
        r.setIdUsuario(idUsuario);
        r.setData(aula.getData());
        r.setHoraInicio(aula.getHoraInicio());
        r.setHoraFim(aula.getHoraFim());
        r.setModalidade(aula.getModalidade());
        r.setProfessor(aula.getProfessor());
        r.setSituacao(SituacaoReserva.CONFIRMADA);
        r.setCriadaEm(Instant.now(relogio));
        try {
            mongo.insert(r);
        } catch (DuplicateKeyException jaExiste) {
            Reserva reativada = mongo.findAndModify(
                    Query.query(where("_id").is(id).and("situacao").is(SituacaoReserva.CANCELADA)),
                    new Update().set("situacao", SituacaoReserva.CONFIRMADA).set("criadaEm", Instant.now(relogio)).unset("canceladaEm"),
                    FindAndModifyOptions.options().returnNew(true), Reserva.class);
            if (reativada == null) {
                liberarVaga(idAula);
                throw erro(HttpStatus.CONFLICT, "Você já reservou esta aula.");
            }
            r = reativada;
        }
        return ReservaResposta.de(r, null);
    }

    private Optional<Matrícula> matriculaValida(String idUsuario, String idPolo, LocalDate dia) {
        return matriculas.findByIdUsuario(idUsuario).stream()
                .filter(m -> idPolo.equals(m.getIdPolo()))
                .filter(m -> m.getSituacao() == null || "ATIVA".equals(m.getSituacao()))
                .filter(m -> m.getInicio() == null || !LocalDate.parse(m.getInicio()).isAfter(dia))
                .filter(m -> m.getFim() == null || !LocalDate.parse(m.getFim()).isBefore(dia))
                .findFirst();
    }

    static int limiteSemanal(String frequencia) {
        if (frequencia == null) return 0;
        return switch (frequencia.trim().charAt(0)) { case '1' -> 1; case '2' -> 2; case '3' -> 3; default -> 0; };
    }

    private long reservasNaSemana(String idUsuario, LocalDate dia) {
        LocalDate seg = dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return mongo.count(Query.query(where("idUsuario").is(idUsuario).and("situacao").ne(SituacaoReserva.CANCELADA)
                .and("data").gte(seg.toString()).lte(seg.plusDays(6).toString())), Reserva.class);
    }

    // ---------- cancelar ----------

    public void cancelar(String idReserva, String solicitante, boolean equipe) {
        Reserva r = mongo.findById(idReserva, Reserva.class);
        if (r == null) throw erro(HttpStatus.NOT_FOUND, "Reserva não encontrada.");
        if (!equipe && !r.getIdUsuario().equals(solicitante)) throw erro(HttpStatus.FORBIDDEN, "Você não tem acesso a isto.");
        if (r.getSituacao() != SituacaoReserva.CONFIRMADA) throw erro(HttpStatus.CONFLICT, "Esta reserva não pode mais ser cancelada.");
        if (!equipe && agora().plus(AVISO_CANCELAMENTO).isAfter(LocalDateTime.of(LocalDate.parse(r.getData()), LocalTime.parse(r.getHoraInicio())))) {
            throw erro(HttpStatus.CONFLICT, "O cancelamento é possível até 3 horas antes da aula.");
        }
        Reserva cancelada = mongo.findAndModify(
                Query.query(where("_id").is(idReserva).and("situacao").is(SituacaoReserva.CONFIRMADA)),
                new Update().set("situacao", SituacaoReserva.CANCELADA).set("canceladaEm", Instant.now(relogio)),
                FindAndModifyOptions.options().returnNew(true), Reserva.class);
        if (cancelada == null) throw erro(HttpStatus.CONFLICT, "Esta reserva não pode mais ser cancelada.");
        liberarVaga(r.getIdAula());
    }

    private void liberarVaga(String idAula) {
        mongo.findAndModify(Query.query(where("_id").is(idAula).and("vagasOcupadas").gt(0)),
                new Update().inc("vagasOcupadas", -1), Aula.class);
    }

    // ---------- consultas e chamada ----------

    public List<ReservaResposta> minhas(String idUsuario) {
        return mongo.find(Query.query(where("idUsuario").is(idUsuario).and("situacao").ne(SituacaoReserva.CANCELADA))
                .with(Sort.by("data", "horaInicio")), Reserva.class).stream().map(r -> ReservaResposta.de(r, null)).toList();
    }

    public List<ReservaResposta> reservasDaAula(String idAula) {
        if (mongo.findById(idAula, Aula.class) == null) throw erro(HttpStatus.NOT_FOUND, "Aula não encontrada.");
        return mongo.find(Query.query(where("idAula").is(idAula).and("situacao").ne(SituacaoReserva.CANCELADA)), Reserva.class)
                .stream().map(r -> ReservaResposta.de(r, usuarios.findById(r.getIdUsuario()).map(Usuario::getNome).orElse("—"))).toList();
    }

    public void registrarPresencas(String idAula, List<PresencaRequest> presencas) {
        Aula aula = mongo.findById(idAula, Aula.class);
        if (aula == null) throw erro(HttpStatus.NOT_FOUND, "Aula não encontrada.");
        if (inicioDa(aula).isAfter(agora())) throw erro(HttpStatus.CONFLICT, "A chamada abre quando a aula começa.");
        for (PresencaRequest p : presencas) {
            if (p.situacao() != SituacaoReserva.PRESENTE && p.situacao() != SituacaoReserva.FALTA) {
                throw erro(HttpStatus.BAD_REQUEST, "Marque presente ou falta.");
            }
            mongo.findAndModify(Query.query(where("_id").is(idAula + "|" + p.idUsuario()).and("situacao").ne(SituacaoReserva.CANCELADA)),
                    new Update().set("situacao", p.situacao()), Reserva.class);
        }
    }

    // ---------- util ----------

    private LocalDateTime agora() { return LocalDateTime.now(relogio); }

    private static LocalDateTime inicioDa(Aula a) {
        return LocalDateTime.of(LocalDate.parse(a.getData()), LocalTime.parse(a.getHoraInicio()));
    }

    private static LocalDate data(String s) {
        try { return LocalDate.parse(s); }
        catch (Exception e) { throw erro(HttpStatus.BAD_REQUEST, "Data inválida. Use o formato 2026-12-21."); }
    }

    private static ResponseStatusException erro(HttpStatus s, String m) { return new ResponseStatusException(s, m); }
}
