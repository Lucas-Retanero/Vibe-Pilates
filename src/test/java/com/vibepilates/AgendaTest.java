package com.vibepilates;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vibepilates.model.Matrícula;
import com.vibepilates.model.Polo;
import com.vibepilates.model.Reserva;
import com.vibepilates.model.SituacaoReserva;
import com.vibepilates.model.Usuario;
import com.vibepilates.model.embedded.AulaDisponivel;
import com.vibepilates.model.embedded.HorarioDisponivel;
import com.vibepilates.model.embedded.PlanoPreco;
import com.vibepilates.repository.MatriculaRepository;
import com.vibepilates.repository.PoloRepository;
import com.vibepilates.repository.UsuarioRepository;
import com.vibepilates.service.AgendaService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/**
 * Usa um MongoDB de verdade (banco vibepilates_test em localhost:27017), porque a regra
 * da última vaga depende de atualização atômica. Sem MongoDB, os testes são ignorados.
 * "Hoje" é terça 2026-12-15, 10:00 em São Paulo.
 */
@SpringBootTest(properties = {
        "spring.data.mongodb.uri=mongodb://localhost:27017/vibepilates_test",
        "spring.data.mongodb.database=vibepilates_test"})
@AutoConfigureMockMvc
class AgendaTest {

    @TestConfiguration
    static class RelogioFixo {
        @Bean
        @Primary
        Clock relogioDeTeste() {
            return Clock.fixed(Instant.parse("2026-12-15T13:00:00Z"), ZoneId.of("America/Sao_Paulo"));
        }
    }

    @BeforeAll
    static void temMongo() {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress("localhost", 27017), 500);
        } catch (Exception e) {
            Assumptions.abort("MongoDB não está rodando em localhost:27017");
        }
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired MongoTemplate mongo;
    @Autowired PasswordEncoder encoder;
    @Autowired UsuarioRepository usuarios;
    @Autowired PoloRepository polos;
    @Autowired MatriculaRepository matriculas;
    @Autowired AgendaService agenda;

    static final String SEG = "2026-12-21", QUA = "2026-12-16", QUI = "2026-12-17", HOJE = "2026-12-15";

    @BeforeEach
    void preparar() {
        mongo.getDb().drop();
        usuario("aluno1", "Aluno");
        usuario("aluno2", "Aluno");
        usuario("aluno3", "Aluno");
        usuario("semmat", "Aluno");
        usuario("prof", "Instrutor");

        Polo polo = new Polo();
        polo.setIdPolo("p1");
        polo.setNome("Centro");
        polo.setIdUsuario("prof");
        polo.setPlanosDisponiveis(List.of(new PlanoPreco("Basico", "Mensal", "289.00")));
        polo.setAulasDisponiveis(List.of(
                aula("Reformer", "Segunda-feira", "08:00", 2),
                aula("Solo", "Terça-feira", "12:00", 5),
                aula("Solo", "Terça-feira", "09:00", 5),
                aula("Solo", "Quarta-feira", "08:00", 5),
                aula("Solo", "Quinta-feira", "08:00", 5)));
        polos.save(polo);

        matricula("aluno1", "2x por semana");
        matricula("aluno2", "2x por semana");
        matricula("aluno3", "1x por semana");
    }

    void usuario(String id, String permissao) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setNome("Nome " + id);
        u.setEmail(id + "@teste.example");
        u.setSenha(encoder.encode("senha-de-teste"));
        u.setPermissao(permissao);
        usuarios.save(u);
    }

    AulaDisponivel aula(String modalidade, String dia, String hora, int capacidade) {
        AulaDisponivel a = new AulaDisponivel();
        a.setModalidade(modalidade);
        a.setDiadasemana(dia);
        HorarioDisponivel h = new HorarioDisponivel("", LocalTime.parse(hora), LocalTime.parse(hora).plusHours(1), "Nome prof");
        h.setCapacidade(capacidade);
        a.setHorarios(List.of(h));
        return a;
    }

    void matricula(String idUsuario, String frequencia) {
        Matrícula m = new Matrícula();
        m.setIdUsuario(idUsuario);
        m.setIdPolo("p1");
        m.setFrequencia(frequencia);
        m.setInicio("2026-12-01");
        m.setFim("2027-03-01");
        m.setSituacao("ATIVA");
        matriculas.save(m);
    }

    Cookie[] entrar(String id) throws Exception {
        Cookie csrf = mvc.perform(get("/index.html")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        MockHttpServletResponse r = enviar(post("/usuario/login"), new Cookie[]{csrf},
                Map.of("email", id + "@teste.example", "senha", "senha-de-teste"));
        assertEquals(200, r.getStatus(), r.getContentAsString());
        return new Cookie[]{csrf, r.getCookie("vp_token")};
    }

    MockHttpServletResponse enviar(MockHttpServletRequestBuilder req, Cookie[] c, Object corpo) throws Exception {
        if (c != null) { req.cookie(c); req.header("X-XSRF-TOKEN", c[0].getValue()); }
        if (corpo != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corpo));
        return mvc.perform(req).andReturn().getResponse();
    }

    JsonNode agendaDe(Cookie[] c, String de, String ate) throws Exception {
        MockHttpServletResponse r = enviar(get("/aulas?unidade=p1&de=" + de + "&ate=" + ate), c, null);
        assertEquals(200, r.getStatus(), r.getContentAsString());
        return json.readTree(r.getContentAsString());
    }

    String idAula(Cookie[] c, String data, String hora) throws Exception {
        for (JsonNode a : agendaDe(c, data, data)) if (a.get("horaInicio").asText().equals(hora)) return a.get("id").asText();
        throw new AssertionError("aula não encontrada " + data + " " + hora);
    }

    int reservar(Cookie[] c, String idAula) throws Exception {
        return enviar(post("/aulas/" + idAula + "/reservas"), c, null).getStatus();
    }

    @Test
    void agendaGeraAulasComVagasSemDuplicar() throws Exception {
        Cookie[] c = entrar("aluno1");
        JsonNode a = agendaDe(c, "2026-12-14", "2026-12-27");
        // seg 14 e 21; ter 15 e 22 (dois horários cada); qua 16 e 23; qui 17 e 24
        assertEquals(10, a.size());
        JsonNode seg = null;
        for (JsonNode x : a) if (x.get("data").asText().equals(SEG)) seg = x;
        assertNotNull(seg);
        assertEquals(2, seg.get("vagas").asInt());
        assertTrue(seg.get("minhaReserva").isNull());
        assertEquals(a.size(), agendaDe(c, "2026-12-14", "2026-12-27").size());
    }

    @Test
    void reservarOcupaVagaECancelarLibera() throws Exception {
        Cookie[] c = entrar("aluno1");
        String id = idAula(c, SEG, "08:00");
        assertEquals(200, reservar(c, id));
        JsonNode depois = agendaDe(c, SEG, SEG).get(0);
        assertEquals(1, depois.get("vagas").asInt());
        String reserva = depois.get("minhaReserva").asText();
        assertEquals(409, reservar(c, id), "reserva duplicada");

        assertEquals(204, enviar(delete("/reservas/" + reserva), c, null).getStatus());
        assertEquals(2, agendaDe(c, SEG, SEG).get(0).get("vagas").asInt());
        assertEquals(200, reservar(c, id), "pode reservar de novo depois de cancelar");
        assertEquals(1, agendaDe(c, SEG, SEG).get(0).get("vagas").asInt());
    }

    @Test
    void turmaLotadaRecusaOTerceiro() throws Exception {
        String id = idAula(entrar("aluno1"), SEG, "08:00");
        assertEquals(200, reservar(entrar("aluno1"), id));
        assertEquals(200, reservar(entrar("aluno2"), id));
        assertEquals(409, reservar(entrar("aluno3"), id));
    }

    @Test
    void dezPessoasDisputandoDuasVagasSoDuasEntram() throws Exception {
        String id = idAula(entrar("aluno1"), SEG, "08:00");
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 10; i++) { usuario("c" + i, "Aluno"); matricula("c" + i, "1x por semana"); ids.add("c" + i); }
        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch largada = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger(), lotada = new AtomicInteger();
        List<Future<?>> fs = new ArrayList<>();
        for (String u : ids) fs.add(pool.submit(() -> {
            largada.await();
            try { agenda.reservar(id, u); ok.incrementAndGet(); }
            catch (ResponseStatusException e) { if (e.getStatusCode().value() == 409) lotada.incrementAndGet(); }
            return null;
        }));
        largada.countDown();
        for (Future<?> f : fs) f.get(20, TimeUnit.SECONDS);
        pool.shutdown();
        assertEquals(2, ok.get());
        assertEquals(8, lotada.get());
        assertEquals(2, agendaDe(entrar("aluno1"), SEG, SEG).get(0).get("vagasOcupadas").asInt());
    }

    @Test
    void semMatriculaNaoReserva() throws Exception {
        String id = idAula(entrar("aluno1"), SEG, "08:00");
        assertEquals(403, reservar(entrar("semmat"), id));
    }

    @Test
    void limiteSemanalDoPlano() throws Exception {
        Cookie[] c = entrar("aluno3"); // 1x por semana
        assertEquals(200, reservar(c, idAula(c, QUA, "08:00")));
        assertEquals(409, reservar(c, idAula(c, QUI, "08:00")));
        String reserva = agendaDe(c, QUA, QUA).get(0).get("minhaReserva").asText();
        assertEquals(204, enviar(delete("/reservas/" + reserva), c, null).getStatus());
        assertEquals(200, reservar(c, idAula(c, QUI, "08:00")), "remarcar: cancelou uma, reservou outra");
    }

    @Test
    void aulaQueJaComecouNaoReserva_ECancelarExigeTresHoras() throws Exception {
        Cookie[] c = entrar("aluno1");
        assertEquals(409, reservar(c, idAula(c, HOJE, "09:00")), "já começou");
        String doze = idAula(c, HOJE, "12:00");
        assertEquals(200, reservar(c, doze), "começa em 2h, ainda dá para reservar");
        String reserva = null;
        for (JsonNode x : agendaDe(c, HOJE, HOJE)) if (x.get("horaInicio").asText().equals("12:00")) reserva = x.get("minhaReserva").asText();
        assertEquals(409, enviar(delete("/reservas/" + reserva), c, null).getStatus(), "menos de 3h");
    }

    @Test
    void alunoNaoCancelaReservaDeOutro() throws Exception {
        Cookie[] c1 = entrar("aluno1");
        String id = idAula(c1, SEG, "08:00");
        reservar(c1, id);
        String reserva = agendaDe(c1, SEG, SEG).get(0).get("minhaReserva").asText();
        assertEquals(403, enviar(delete("/reservas/" + reserva), entrar("aluno2"), null).getStatus());
    }

    @Test
    void minhasReservas() throws Exception {
        Cookie[] c = entrar("aluno1");
        reservar(c, idAula(c, SEG, "08:00"));
        JsonNode m = json.readTree(enviar(get("/reservas/minhas"), c, null).getContentAsString());
        assertEquals(1, m.size());
        assertEquals("Reformer", m.get(0).get("modalidade").asText());
        assertEquals(SEG, m.get(0).get("data").asText());
        assertEquals("CONFIRMADA", m.get(0).get("situacao").asText());
    }

    @Test
    void chamadaSoParaEquipeESoDepoisQueAulaComeca() throws Exception {
        Cookie[] c = entrar("aluno1");
        // aula de hoje 12:00 ainda não começou
        String doze = idAula(c, HOJE, "12:00");
        reservar(c, doze);
        Cookie[] prof = entrar("prof");
        assertEquals(403, enviar(put("/aulas/" + doze + "/presencas"), c, List.of(Map.of("idUsuario", "aluno1", "situacao", "PRESENTE"))).getStatus());
        assertEquals(409, enviar(put("/aulas/" + doze + "/presencas"), prof, List.of(Map.of("idUsuario", "aluno1", "situacao", "PRESENTE"))).getStatus());

        // aula de hoje 09:00 já começou: a equipe marca presença de quem estava reservado
        String nove = idAula(c, HOJE, "09:00");
        Reserva antiga = new Reserva();
        antiga.setId(nove + "|aluno2");
        antiga.setIdAula(nove);
        antiga.setIdPolo("p1");
        antiga.setIdUsuario("aluno2");
        antiga.setData(HOJE);
        antiga.setHoraInicio("09:00");
        antiga.setModalidade("Solo");
        antiga.setSituacao(SituacaoReserva.CONFIRMADA);
        mongo.insert(antiga);
        assertEquals(204, enviar(put("/aulas/" + nove + "/presencas"), prof, List.of(Map.of("idUsuario", "aluno2", "situacao", "FALTA"))).getStatus());
        JsonNode lista = json.readTree(enviar(get("/aulas/" + nove + "/reservas"), prof, null).getContentAsString());
        assertEquals("FALTA", lista.get(0).get("situacao").asText());
        assertEquals("Nome aluno2", lista.get(0).get("nomeAluno").asText());
        assertEquals(403, enviar(get("/aulas/" + nove + "/reservas"), c, null).getStatus());
    }

    @Test
    void matriculaNovaNasceComVigencia() throws Exception {
        Cookie[] c = entrar("semmat");
        Map<String, Object> corpo = Map.of("idUsuario", "semmat", "idPolo", "p1", "frequencia", "1x por semana",
                "plano", Map.of("nome", "Basico", "recorrencia", "Mensal", "preco", "289.00"),
                "aulasSelecionadas", List.of());
        assertEquals(200, enviar(post("/matricula"), c, corpo).getStatus());
        Matrícula m = matriculas.findByIdUsuario("semmat").get(0);
        assertEquals(HOJE, m.getInicio());
        assertEquals("2027-01-12", m.getFim()); // mensal = 4 semanas
        assertEquals("ATIVA", m.getSituacao());
        // agora pode reservar
        assertEquals(200, reservar(c, idAula(c, SEG, "08:00")));
    }
}
