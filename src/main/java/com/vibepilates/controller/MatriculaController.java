package com.vibepilates.controller;

import com.vibepilates.model.Matrícula;
import com.vibepilates.model.Polo;
import com.vibepilates.model.embedded.PlanoPreco;
import com.vibepilates.model.Usuario;
import com.vibepilates.model.dto.MatriculaDTO;
import com.vibepilates.repository.MatriculaRepository;
import com.vibepilates.repository.PoloRepository;
import com.vibepilates.repository.UsuarioRepository;
import com.vibepilates.security.Perfis;
import com.vibepilates.service.MatriculaService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@RestController
@RequestMapping("/matricula")
public class MatriculaController {

    @Autowired
    private MatriculaRepository repository;
    @Autowired
    private MatriculaService service;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private PoloRepository poloRepository;
    @Autowired
    private java.time.Clock relogio;
    @Autowired
    private com.vibepilates.service.FinanceiroService financeiro;

    private static void exigirDonoOuEquipe(Authentication auth, String idUsuario) {
        if (!auth.getName().equals(idUsuario) && !Perfis.tem(auth, Perfis.ADMIN, Perfis.RECEPCIONISTA)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem acesso a isto.");
        }
    }
    
    @GetMapping
    public ResponseEntity<?> getAll() {
        List<Matrícula> matriculas = repository.findAll();
        if (matriculas.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("❌ Nenhuma matrícula encontrada.");
        }
        return ResponseEntity.ok(matriculas);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable String id, Authentication auth) {
        Optional<Matrícula> matricula = repository.findById(id);
        if (matricula.isPresent()) {
            exigirDonoOuEquipe(auth, matricula.get().getIdUsuario());
            return ResponseEntity.ok(matricula.get());
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("❌ Matrícula com ID " + id + " não encontrada.");
        }
    }
    
    @GetMapping("/usuario/{id}")
    public ResponseEntity<?> getMatriculasPorId(@PathVariable String id, Authentication auth) {
        exigirDonoOuEquipe(auth, id);
        Optional<Usuario> usuario = usuarioRepository.findById(id);
        if (usuario.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("❌ Usuário com nome " + id + " não encontrado.");
        }

        List<Matrícula> matriculas = repository.findByIdUsuario(usuario.get().getIdUsuario());
        if (matriculas.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("❌ Nenhuma matrícula encontrada para o usuário " + id + ".");
        }

        return ResponseEntity.ok(matriculas);
    }

    @PostMapping
    public ResponseEntity<String> criarMatricula(@RequestBody MatriculaDTO dto, Authentication auth) {
        // aluno só matricula a si mesmo
        if (!Perfis.tem(auth, Perfis.ADMIN, Perfis.RECEPCIONISTA)) {
            dto.setIdUsuario(auth.getName());
        }
        dto.setPlano(planoDoEstudio(dto));
        Matrícula nova = service.converterDtoParaEntidade(dto);
        service.aplicarVigencia(nova, relogio);
        service.salvar(nova);
        financeiro.gerarMensalidades(nova);
        return ResponseEntity.ok("Matrícula criada com sucesso!");
    }

    /** O preço vem do cadastro do polo, nunca do navegador. */
    private PlanoPreco planoDoEstudio(MatriculaDTO dto) {
        PlanoPreco pedido = dto.getPlano();
        if (pedido == null || dto.getIdPolo() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escolha o polo e o plano.");
        }
        return poloRepository.findById(dto.getIdPolo())
                .map(Polo::getPlanosDisponiveis)
                .flatMap(planos -> planos.stream()
                        .filter(p -> Objects.equals(p.getNome(), pedido.getNome())
                                && Objects.equals(p.getRecorrencia(), pedido.getRecorrencia()))
                        .findFirst())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Plano não encontrado neste polo."));
    }

    @PutMapping("/{id}")
    public ResponseEntity<String> update(@PathVariable String id, @RequestBody Matrícula matricula) {
        if (!repository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("❌ Matrícula com ID " + id + " não encontrada.");
        }
        matricula.setIdMatricula(id);
        repository.save(matricula);
        return ResponseEntity.ok("✅ Matrícula atualizada com sucesso!");
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> delete(@PathVariable String id) {
        if (!repository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("❌ Matrícula com ID " + id + " não encontrada.");
        }
        repository.deleteById(id);
        return ResponseEntity.ok("✅ Matrícula deletada com sucesso!");
    }
}
