package com.vibepilates.controller;

import com.vibepilates.model.Usuario;
import com.vibepilates.model.dto.AtualizacaoUsuarioRequest;
import com.vibepilates.model.dto.CadastroRequest;
import com.vibepilates.model.dto.UsuarioResposta;
import com.vibepilates.repository.UsuarioRepository;
import com.vibepilates.security.JwtService;
import com.vibepilates.security.Perfis;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.Date;
import java.util.Map;

@RestController
@RequestMapping("/usuario")
public class UsuarioController {

    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final boolean cookieSeguro;

    public UsuarioController(UsuarioRepository repository, PasswordEncoder encoder, JwtService jwt,
                             @Value("${app.cookie.secure:false}") boolean cookieSeguro) {
        this.repository = repository;
        this.encoder = encoder;
        this.jwt = jwt;
        this.cookieSeguro = cookieSeguro;
    }

    @GetMapping
    public ResponseEntity<?> getAll() {
        var usuarios = repository.findAll().stream().map(UsuarioResposta::completa).toList();
        if (usuarios.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nenhum usuário encontrado.");
        }
        return ResponseEntity.ok(usuarios);
    }

    @GetMapping("/eu")
    public UsuarioResposta eu(Authentication auth) {
        return UsuarioResposta.completa(buscar(auth.getName()));
    }

    @GetMapping("/{id}")
    public UsuarioResposta getById(@PathVariable String id, Authentication auth) {
        if (id.equals(auth.getName()) || Perfis.tem(auth, Perfis.ADMIN, Perfis.RECEPCIONISTA)) {
            return UsuarioResposta.completa(buscar(id));
        }
        return repository.findById(id)
                .filter(u -> !Perfis.ALUNO.equals(u.getPermissao()))
                .map(UsuarioResposta::publica)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem acesso a isto."));
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> create(@Valid @RequestBody CadastroRequest dados) {
        String email = normalizar(dados.email());
        exigirEmailLivre(email);
        Usuario usuario = new Usuario();
        usuario.setNome(dados.nome().trim());
        usuario.setEmail(email);
        usuario.setTelefone(dados.telefone());
        usuario.setSenha(encoder.encode(dados.senha()));
        usuario.setPermissao(Perfis.ALUNO);
        usuario.setDataCad(new Date());
        repository.save(usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("mensagem", "✅ Usuário criado com sucesso!"));
    }

    @PutMapping("/{id}")
    public Map<String, String> update(@PathVariable String id,
                                      @Valid @RequestBody AtualizacaoUsuarioRequest dados, Authentication auth) {
        boolean admin = Perfis.tem(auth, Perfis.ADMIN);
        if (!admin && !id.equals(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem acesso a isto.");
        }
        Usuario u = buscar(id);
        if (dados.nome() != null) u.setNome(dados.nome());
        if (dados.telefone() != null) u.setTelefone(dados.telefone());
        if (dados.cpf() != null) u.setCpf(dados.cpf());
        if (dados.dataNasc() != null) u.setDataNasc(dados.dataNasc());
        if (dados.endereco() != null) u.setEndereco(dados.endereco());
        if (admin) {
            if (dados.email() != null && !normalizar(dados.email()).equalsIgnoreCase(u.getEmail())) {
                exigirEmailLivre(normalizar(dados.email()));
                u.setEmail(normalizar(dados.email()));
            }
            if (dados.senha() != null) u.setSenha(encoder.encode(dados.senha()));
            if (dados.permissao() != null) {
                if (!Perfis.TODOS.contains(dados.permissao())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Perfil inválido.");
                }
                u.setPermissao(dados.permissao());
            }
            if (dados.estado() != null) u.setEstado(dados.estado());
        }
        repository.save(u);
        return Map.of("mensagem", "✅ Usuário atualizado com sucesso!");
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable String id) {
        buscar(id);
        repository.deleteById(id);
        return Map.of("mensagem", "✅ Usuário deletado com sucesso!");
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> data) {
        String email = data.get("email");
        String senha = data.get("senha");
        if (email == null || senha == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email e senha são necessários para o login.");
        }

        // contas antigas podem ter sido gravadas com maiúsculas
        Usuario usuario = repository.findByEmail(email.trim())
                .or(() -> repository.findByEmail(normalizar(email)))
                .filter(u -> encoder.matches(senha, u.getSenha()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos."));

        if (!usuario.isEstado()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Sua conta está inativa. Por favor, entre em contato conosco para reativá-la!");
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(jwt.gerar(usuario.getIdUsuario()), JwtService.VALIDADE))
                .body(Map.of(
                        "message", "✅ Login bem-sucedido.",
                        "usuario", Map.of(
                                "idUsuario", usuario.getIdUsuario(),
                                "nome", usuario.getNome(),
                                "email", usuario.getEmail(),
                                "permissao", usuario.getPermissao())));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    private String cookie(String valor, Duration duracao) {
        return ResponseCookie.from(JwtService.COOKIE, valor)
                .httpOnly(true).secure(cookieSeguro).sameSite("Lax").path("/").maxAge(duracao)
                .build().toString();
    }

    private Usuario buscar(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
    }

    private void exigirEmailLivre(String email) {
        if (repository.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma conta com este e-mail.");
        }
    }

    private static String normalizar(String email) {
        return email.trim().toLowerCase();
    }
}
