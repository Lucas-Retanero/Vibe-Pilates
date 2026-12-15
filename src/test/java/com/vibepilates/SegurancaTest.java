package com.vibepilates;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vibepilates.chat.history.ChatMessageRepository;
import com.vibepilates.model.Matrícula;
import com.vibepilates.model.Polo;
import com.vibepilates.model.Usuario;
import com.vibepilates.model.embedded.PlanoPreco;
import com.vibepilates.repository.MatriculaRepository;
import com.vibepilates.repository.PoloRepository;
import com.vibepilates.repository.UsuarioRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest(properties = {"spring.data.mongodb.uri=mongodb://localhost:27017/vibepilates_test", "spring.data.mongodb.database=vibepilates_test"})
@AutoConfigureMockMvc
class SegurancaTest {

    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder encoder;
    @Autowired ObjectMapper json;
    @MockBean UsuarioRepository usuarios;
    @MockBean MatriculaRepository matriculas;
    @MockBean PoloRepository polos;
    @MockBean ChatMessageRepository mensagens;

    final Map<String, Usuario> base = new HashMap<>();

    @BeforeEach
    void preparar() {
        base.clear();
        novo("aluna", "Aluno");
        novo("outra", "Aluno");
        novo("prof", "Instrutor");
        novo("chefe", "Administrador");
        when(usuarios.findById(any(String.class))).thenAnswer(i -> Optional.ofNullable(base.get(i.<String>getArgument(0))));
        when(usuarios.findByEmail(any())).thenAnswer(i -> base.values().stream()
                .filter(u -> u.getEmail().equals(i.getArgument(0))).findFirst());
        when(usuarios.findAll()).thenAnswer(i -> new ArrayList<>(base.values()));
        Polo polo = new Polo();
        polo.setIdPolo("p1");
        polo.setPlanosDisponiveis(List.of(new PlanoPreco("Basico", "Mensal", "289.00")));
        when(polos.findById("p1")).thenReturn(Optional.of(polo));
    }

    void novo(String id, String permissao) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setNome("Nome " + id);
        u.setEmail(id + "@teste.example");
        u.setSenha(encoder.encode("senha-de-teste"));
        u.setPermissao(permissao);
        base.put(id, u);
    }

    Cookie[] entrar(String id) throws Exception {
        Cookie csrf = mvc.perform(get("/index.html")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        MockHttpServletResponse r = enviar(post("/usuario/login"), new Cookie[]{csrf},
                Map.of("email", id + "@teste.example", "senha", "senha-de-teste"));
        assertEquals(200, r.getStatus(), r.getContentAsString());
        return new Cookie[]{csrf, r.getCookie("vp_token")};
    }

    MockHttpServletResponse enviar(MockHttpServletRequestBuilder req, Cookie[] cookies, Object corpo) throws Exception {
        if (cookies != null) {
            req.cookie(cookies);
            req.header("X-XSRF-TOKEN", cookies[0].getValue());
        }
        if (corpo != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corpo));
        return mvc.perform(req).andReturn().getResponse();
    }

    int status(MockHttpServletRequestBuilder req, Cookie[] cookies, Object corpo) throws Exception {
        return enviar(req, cookies, corpo).getStatus();
    }

    @Test
    void visitanteNaoLeNemApaga() throws Exception {
        assertEquals(401, status(get("/usuario"), null, null));
        assertEquals(401, status(get("/matricula"), null, null));
        assertEquals(401, status(get("/mensagemchat"), null, null));
        Cookie csrf = mvc.perform(get("/index.html")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertEquals(401, status(delete("/matricula/limparTodos"), new Cookie[]{csrf}, null));
        assertEquals(401, status(post("/usuario/recuperar-senha"), new Cookie[]{csrf},
                Map.of("email", "aluna@teste.example", "novaSenha", "invadida-123")));
        verify(matriculas, never()).deleteAll();
        verify(usuarios, never()).save(any());
    }

    @Test
    void rotasPerigosasNaoExistemNemParaAdmin() throws Exception {
        Cookie[] c = entrar("chefe");
        status(delete("/matricula/limparTodos"), c, null);
        status(post("/usuario/recuperar-senha"), c, Map.of("email", "aluna@teste.example", "novaSenha", "invadida-123"));
        verify(matriculas, never()).deleteAll();
        assertTrue(encoder.matches("senha-de-teste", base.get("aluna").getSenha()));
    }

    @Test
    void cookieDeSessaoEhHttpOnlyEErroDeLoginNaoRevelaConta() throws Exception {
        Cookie[] c = entrar("aluna");
        assertTrue(c[1].isHttpOnly());
        Cookie[] semSessao = {c[0]};
        MockHttpServletResponse a = enviar(post("/usuario/login"), semSessao,
                Map.of("email", "ninguem@teste.example", "senha", "x"));
        MockHttpServletResponse b = enviar(post("/usuario/login"), semSessao,
                Map.of("email", "aluna@teste.example", "senha", "errada"));
        assertEquals(401, a.getStatus());
        assertEquals(a.getContentAsString(), b.getContentAsString());
    }

    @Test
    void escritaSemTokenCsrfEhRecusada() throws Exception {
        Cookie[] c = entrar("chefe");
        assertEquals(403, mvc.perform(delete("/usuario/outra").cookie(c[1])).andReturn().getResponse().getStatus());
        verify(usuarios, never()).deleteById(any());
    }

    @Test
    void contaDesativadaPerdeOAcesso() throws Exception {
        Cookie[] c = entrar("aluna");
        base.get("aluna").setEstado(false);
        assertEquals(401, status(get("/usuario/eu"), c, null));
    }

    @Test
    void alunoSoVeOsProprisDadosESemSenha() throws Exception {
        Cookie[] c = entrar("aluna");
        assertEquals(403, status(get("/usuario"), c, null));
        assertEquals(403, status(get("/usuario/outra"), c, null));
        assertEquals(403, status(get("/matricula/usuario/outra"), c, null));
        String proprio = enviar(get("/usuario/aluna"), c, null).getContentAsString();
        assertTrue(proprio.contains("aluna@teste.example"));
        assertFalse(proprio.contains("senha") || proprio.contains("$2a$"));
        String prof = enviar(get("/usuario/prof"), c, null).getContentAsString();
        assertTrue(prof.contains("Nome prof"));
        assertFalse(prof.contains("@teste.example"));
    }

    @Test
    void cadastroNuncaCriaAdministrador() throws Exception {
        Cookie csrf = mvc.perform(get("/index.html")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertEquals(201, status(post("/usuario"), new Cookie[]{csrf}, Map.of("nome", "Nova",
                "email", "nova@teste.example", "senha", "senha-de-teste", "permissao", "Administrador")));
        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(salvo.capture());
        assertEquals("Aluno", salvo.getValue().getPermissao());
    }

    @Test
    void cadastroValidaDadosEEmailRepetido() throws Exception {
        Cookie csrf = mvc.perform(get("/index.html")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        Cookie[] c = {csrf};
        assertEquals(400, status(post("/usuario"), c, Map.of("nome", "N", "email", "ruim", "senha", "senha-de-teste")));
        assertEquals(400, status(post("/usuario"), c, Map.of("nome", "N", "email", "n@teste.example", "senha", "curta")));
        assertEquals(409, status(post("/usuario"), c, Map.of("nome", "N", "email", "aluna@teste.example", "senha", "senha-de-teste")));
        verify(usuarios, never()).save(any());
    }

    @Test
    void alunoNaoSePromoveNemAlteraOutro() throws Exception {
        Cookie[] c = entrar("aluna");
        assertEquals(403, status(put("/usuario/outra"), c, Map.of("nome", "Invadida")));
        assertEquals(200, status(put("/usuario/aluna"), c,
                Map.of("telefone", "(11) 90000-0000", "permissao", "Administrador", "senha", "trocada-123")));
        assertEquals("Aluno", base.get("aluna").getPermissao());
        assertEquals("(11) 90000-0000", base.get("aluna").getTelefone());
        assertTrue(encoder.matches("senha-de-teste", base.get("aluna").getSenha()));
    }

    @Test
    void matriculaUsaOUsuarioLogadoEOPrecoDoEstudio() throws Exception {
        Cookie[] c = entrar("aluna");
        assertEquals(200, status(post("/matricula"), c, Map.of("idUsuario", "outra", "idPolo", "p1",
                "plano", Map.of("nome", "Basico", "recorrencia", "Mensal", "preco", "0.01"))));
        ArgumentCaptor<Matrícula> salvo = ArgumentCaptor.forClass(Matrícula.class);
        verify(matriculas).save(salvo.capture());
        assertEquals("aluna", salvo.getValue().getIdUsuario());
        assertEquals("289.00", salvo.getValue().getPlano().getPreco());
    }

    @Test
    void soAdminGerenciaPolos() throws Exception {
        assertEquals(403, status(post("/polo"), entrar("aluna"), Map.of("nome", "X")));
        assertEquals(403, status(delete("/polo/p1"), entrar("prof"), null));
        assertEquals(201, status(post("/polo"), entrar("chefe"), Map.of("nome", "X")));
    }
}
