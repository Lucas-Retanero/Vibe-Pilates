package com.vibepilates;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vibepilates.chat.websocket.ChatSocketMessage;
import com.vibepilates.chat.websocket.WebSocketChatController;
import com.vibepilates.model.Matrícula;
import com.vibepilates.model.Polo;
import com.vibepilates.model.Usuario;
import com.vibepilates.model.embedded.AulaDisponivel;
import com.vibepilates.model.embedded.HorarioDisponivel;
import com.vibepilates.model.embedded.PlanoPreco;
import com.vibepilates.repository.MatriculaRepository;
import com.vibepilates.repository.PoloRepository;
import com.vibepilates.repository.UsuarioRepository;
import com.vibepilates.service.AgendaService;
import com.vibepilates.service.EmailService;
import com.vibepilates.service.LembreteService;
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

import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** MongoDB real em vibepilates_test. "Hoje" é terça 2026-12-15, 10:00 em São Paulo. */
@SpringBootTest(properties = {
        "spring.data.mongodb.uri=mongodb://localhost:27017/vibepilates_test",
        "spring.data.mongodb.database=vibepilates_test"})
@AutoConfigureMockMvc
class GestaoTest {

    static class EmailsCapturados implements EmailService {
        final List<String[]> enviados = new ArrayList<>();
        public void enviar(String para, String assunto, String texto) { enviados.add(new String[]{para, assunto, texto}); }
    }

    @TestConfiguration
    static class Config {
        @Bean @Primary Clock relogioDeTeste() { return Clock.fixed(Instant.parse("2026-12-15T13:00:00Z"), ZoneId.of("America/Sao_Paulo")); }
        @Bean @Primary EmailsCapturados emailDeTeste() { return new EmailsCapturados(); }
    }

    @BeforeAll
    static void temMongo() {
        try (Socket s = new Socket()) { s.connect(new InetSocketAddress("localhost", 27017), 500); }
        catch (Exception e) { Assumptions.abort("MongoDB não está rodando em localhost:27017"); }
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired MongoTemplate mongo;
    @Autowired PasswordEncoder encoder;
    @Autowired UsuarioRepository usuarios;
    @Autowired PoloRepository polos;
    @Autowired MatriculaRepository matriculas;
    @Autowired AgendaService agenda;
    @Autowired LembreteService lembretes;
    @Autowired EmailsCapturados emails;
    @Autowired WebSocketChatController chat;

    @BeforeEach
    void preparar() {
        mongo.getDb().drop();
        emails.enviados.clear();
        usuario("aluno1", "Aluno"); usuario("aluno2", "Aluno"); usuario("semmat", "Aluno");
        usuario("prof", "Instrutor"); usuario("recep", "Recepcionista"); usuario("admin", "Administrador");
        Polo polo = new Polo();
        polo.setIdPolo("p1"); polo.setNome("Centro"); polo.setIdUsuario("recep");
        polo.setPlanosDisponiveis(List.of(new PlanoPreco("Basico", "Mensal", "289.00"), new PlanoPreco("Basico", "Trimestral", "250.00")));
        AulaDisponivel a = new AulaDisponivel();
        a.setModalidade("Solo"); a.setDiadasemana("Quarta-feira");
        HorarioDisponivel h = new HorarioDisponivel("", LocalTime.parse("08:00"), LocalTime.parse("09:00"), "Prof");
        h.setCapacidade(4);
        a.setHorarios(List.of(h));
        polo.setAulasDisponiveis(List.of(a));
        polos.save(polo);
        matricula("aluno1"); matricula("aluno2");
    }

    void usuario(String id, String permissao) {
        Usuario u = new Usuario();
        u.setIdUsuario(id); u.setNome("Nome " + id); u.setEmail(id + "@teste.example");
        u.setSenha(encoder.encode("senha-de-teste")); u.setPermissao(permissao);
        usuarios.save(u);
    }

    void matricula(String id) {
        Matrícula m = new Matrícula();
        m.setIdUsuario(id); m.setIdPolo("p1"); m.setFrequencia("2x por semana");
        m.setInicio("2026-12-01"); m.setFim("2027-03-01"); m.setSituacao("ATIVA");
        matriculas.save(m);
    }

    Cookie[] entrar(String id) throws Exception {
        Cookie csrf = mvc.perform(get("/index.html")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        MockHttpServletResponse r = enviar(post("/usuario/login"), new Cookie[]{csrf}, Map.of("email", id + "@teste.example", "senha", "senha-de-teste"));
        assertEquals(200, r.getStatus(), r.getContentAsString());
        return new Cookie[]{csrf, r.getCookie("vp_token")};
    }

    MockHttpServletResponse enviar(MockHttpServletRequestBuilder req, Cookie[] c, Object corpo) throws Exception {
        if (c != null) { req.cookie(c); req.header("X-XSRF-TOKEN", c[0].getValue()); }
        if (corpo != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corpo));
        return mvc.perform(req).andReturn().getResponse();
    }

    JsonNode ler(MockHttpServletResponse r) throws Exception { return json.readTree(r.getContentAsString(java.nio.charset.StandardCharsets.UTF_8)); }

    void mensagem(String de, String para, String texto) {
        ChatSocketMessage m = new ChatSocketMessage();
        m.setRecipient(para); m.setContent(texto); m.setType(ChatSocketMessage.MessageType.CHAT);
        chat.sendPrivateMessage(m, () -> de);
    }

    // ---------- mensagens persistentes ----------

    @Test
    void mensagensFicamSalvasEContamNaoLidas() throws Exception {
        mensagem("aluno1", "recep", "Oi, posso trocar de horário?");
        mensagem("aluno1", "recep", "Obrigada!");
        mensagem("recep", "aluno1", "Pode sim.");

        JsonNode daRecep = ler(enviar(get("/conversas"), entrar("recep"), null));
        assertEquals(1, daRecep.size());
        assertEquals("aluno1", daRecep.get(0).get("idUsuario").asText());
        assertEquals(2, daRecep.get(0).get("naoLidas").asInt());
        assertEquals("Pode sim.", daRecep.get(0).get("ultimaMensagem").asText());

        JsonNode historico = ler(enviar(get("/conversas/aluno1/mensagens"), entrar("recep"), null));
        assertEquals(3, historico.size());
        assertEquals("Oi, posso trocar de horário?", historico.get(0).get("mensagem").asText());
        assertEquals(0, ler(enviar(get("/conversas"), entrar("recep"), null)).get(0).get("naoLidas").asInt(), "abrir a conversa marca como lida");
        assertEquals(1, ler(enviar(get("/conversas"), entrar("aluno1"), null)).get(0).get("naoLidas").asInt());
    }

    @Test
    void alunoNaoVeConversaDeOutros() throws Exception {
        mensagem("aluno1", "recep", "privado");
        assertEquals(0, ler(enviar(get("/conversas"), entrar("aluno2"), null)).size());
        assertEquals(0, ler(enviar(get("/conversas/aluno1/mensagens"), entrar("aluno2"), null)).size());
    }

    // ---------- ficha de saúde ----------

    @Test
    void fichaDeSaude() throws Exception {
        Cookie[] a1 = entrar("aluno1");
        Map<String, Object> ficha = Map.of("restricoes", "Hérnia de disco L4", "observacoes", "Evitar flexão profunda", "consentimento", true);
        assertEquals(200, enviar(put("/alunos/aluno1/ficha"), a1, ficha).getStatus());
        JsonNode lida = ler(enviar(get("/alunos/aluno1/ficha"), a1, null));
        assertEquals("Hérnia de disco L4", lida.get("restricoes").asText());
        assertTrue(lida.get("consentimento").asBoolean());
        assertNotNull(lida.get("consentimentoEm").asText());

        assertEquals(200, enviar(get("/alunos/aluno1/ficha"), entrar("prof"), null).getStatus(), "instrutor precisa ver restrições");
        assertEquals(403, enviar(get("/alunos/aluno1/ficha"), entrar("aluno2"), null).getStatus());
        assertEquals(403, enviar(put("/alunos/aluno1/ficha"), entrar("aluno2"), ficha).getStatus());
        assertEquals(403, enviar(put("/alunos/aluno1/ficha"), entrar("prof"), ficha).getStatus(), "só o aluno e a recepção editam");
        assertEquals(200, enviar(put("/alunos/aluno1/ficha"), entrar("recep"), ficha).getStatus());
        JsonNode vazia = ler(enviar(get("/alunos/aluno2/ficha"), entrar("aluno2"), null));
        assertFalse(vazia.get("consentimento").asBoolean(), "sem ficha ainda: volta vazia");
    }

    // ---------- financeiro ----------

    JsonNode matricular(String idUsuario, String recorrencia, String preco) throws Exception {
        Cookie[] c = entrar(idUsuario);
        Map<String, Object> corpo = Map.of("idUsuario", idUsuario, "idPolo", "p1", "frequencia", "1x por semana",
                "plano", Map.of("nome", "Basico", "recorrencia", recorrencia, "preco", preco), "aulasSelecionadas", List.of());
        assertEquals(200, enviar(post("/matricula"), c, corpo).getStatus());
        return ler(enviar(get("/pagamentos/meus"), c, null));
    }

    @Test
    void matriculaGeraMensalidades() throws Exception {
        JsonNode mensal = matricular("semmat", "Mensal", "289.00");
        assertEquals(1, mensal.size());
        assertEquals("289.00", mensal.get(0).get("valor").asText());
        assertEquals("2026-12-20", mensal.get(0).get("vencimento").asText());
        assertEquals("PENDENTE", mensal.get(0).get("situacao").asText());

        usuario("novo", "Aluno");
        JsonNode tri = matricular("novo", "Trimestral", "250.00");
        assertEquals(3, tri.size());
        assertEquals("2026-12-20", tri.get(0).get("vencimento").asText());
        assertEquals("2027-01-17", tri.get(1).get("vencimento").asText());
        assertEquals("2027-02-14", tri.get(2).get("vencimento").asText());
    }

    @Test
    void equipeRegistraPagamentoEAtrasoApareceSozinho() throws Exception {
        matricular("semmat", "Mensal", "289.00");
        Cookie[] recep = entrar("recep");
        JsonNode todos = ler(enviar(get("/pagamentos"), recep, null));
        assertEquals(1, todos.size());
        String id = todos.get(0).get("id").asText();
        assertEquals("Nome semmat", todos.get(0).get("nomeAluno").asText());

        assertEquals(403, enviar(get("/pagamentos"), entrar("aluno1"), null).getStatus());
        assertEquals(403, enviar(put("/pagamentos/" + id + "/pagar"), entrar("semmat"), Map.of("meio", "PIX")).getStatus(), "aluno não se dá baixa");
        assertEquals(400, enviar(put("/pagamentos/" + id + "/pagar"), recep, Map.of("meio", "BITCOIN")).getStatus());
        assertEquals(200, enviar(put("/pagamentos/" + id + "/pagar"), recep, Map.of("meio", "PIX")).getStatus());
        assertEquals(409, enviar(put("/pagamentos/" + id + "/pagar"), recep, Map.of("meio", "PIX")).getStatus(), "já pago");
        JsonNode pago = ler(enviar(get("/pagamentos?situacao=PAGO"), recep, null));
        assertEquals("PIX", pago.get(0).get("meio").asText());
        assertEquals("2026-12-15", pago.get(0).get("pagoEm").asText());
    }

    @Test
    void vencidoViraAtrasado() throws Exception {
        com.vibepilates.model.Pagamento p = new com.vibepilates.model.Pagamento();
        p.setId("x1"); p.setIdUsuario("aluno1"); p.setIdPolo("p1"); p.setValor(new java.math.BigDecimal("289.00"));
        p.setVencimento("2026-12-10"); p.setSituacao(com.vibepilates.model.SituacaoPagamento.PENDENTE);
        mongo.insert(p);
        JsonNode atrasados = ler(enviar(get("/pagamentos?situacao=ATRASADO"), entrar("admin"), null));
        assertEquals(1, atrasados.size());
        assertEquals("ATRASADO", ler(enviar(get("/pagamentos/meus"), entrar("aluno1"), null)).get(0).get("situacao").asText());
    }

    // ---------- painel ----------

    @Test
    void painelResume() throws Exception {
        Cookie[] aluno = entrar("aluno1");
        // aula de quarta 16/12 08:00 com uma reserva
        String idAula = null;
        for (JsonNode a : ler(enviar(get("/aulas?unidade=p1&de=2026-12-16&ate=2026-12-16"), aluno, null))) idAula = a.get("id").asText();
        assertEquals(200, enviar(post("/aulas/" + idAula + "/reservas"), aluno, null).getStatus());

        for (String[] p : new String[][]{{"pg1", "289.00", "2026-12-05", "PAGO"}, {"pg2", "289.00", "2026-12-01", "PENDENTE"}, {"pg3", "100.00", "2026-12-20", "PENDENTE"}}) {
            com.vibepilates.model.Pagamento x = new com.vibepilates.model.Pagamento();
            x.setId(p[0]); x.setIdUsuario("aluno1"); x.setIdPolo("p1"); x.setValor(new java.math.BigDecimal(p[1]));
            x.setVencimento(p[2]); x.setSituacao(com.vibepilates.model.SituacaoPagamento.valueOf(p[3]));
            if (p[3].equals("PAGO")) { x.setPagoEm("2026-12-06"); x.setMeio("PIX"); }
            mongo.insert(x);
        }
        assertEquals(403, enviar(get("/painel/resumo"), aluno, null).getStatus());
        assertEquals(403, enviar(get("/painel/resumo"), entrar("prof"), null).getStatus());
        JsonNode r = ler(enviar(get("/painel/resumo"), entrar("recep"), null));
        assertEquals(2, r.get("alunosAtivos").asInt());
        assertEquals(0, r.get("aulasHoje").asInt());
        assertEquals("289.00", r.get("receitaMes").asText());
        assertEquals(1, r.get("pagamentosAtrasados").asInt());
        assertEquals("289.00", r.get("valorEmAtraso").asText());
        assertEquals(1, r.get("reservasProximos7Dias").asInt());
        assertEquals(25, r.get("ocupacaoProximos7Dias").asInt(), "1 reserva em 4 vagas");
    }

    // ---------- tarefas e lembretes ----------

    @Test
    void geraAulasDasProximasSemanas() {
        agenda.gerarProximasSemanas(3);
        long quartas = mongo.count(new org.springframework.data.mongodb.core.query.Query(), com.vibepilates.model.Aula.class);
        assertEquals(3, quartas);
        agenda.gerarProximasSemanas(3);
        assertEquals(3, mongo.count(new org.springframework.data.mongodb.core.query.Query(), com.vibepilates.model.Aula.class), "não duplica");
    }

    @Test
    void lembreteDeAulaDeAmanha() throws Exception {
        Cookie[] aluno = entrar("aluno1");
        String idAula = null;
        for (JsonNode a : ler(enviar(get("/aulas?unidade=p1&de=2026-12-16&ate=2026-12-16"), aluno, null))) idAula = a.get("id").asText();
        enviar(post("/aulas/" + idAula + "/reservas"), aluno, null);
        assertEquals(1, lembretes.enviarLembretesDeAmanha());
        assertEquals("aluno1@teste.example", emails.enviados.get(0)[0]);
        assertTrue(emails.enviados.get(0)[2].contains("08:00"));
        assertEquals(0, lembretes.enviarLembretesDeAmanha(), "não repete o lembrete");
    }
}
