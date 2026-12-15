package com.vibepilates.controller;

import com.vibepilates.model.dto.AulaResposta;
import com.vibepilates.model.dto.PresencaRequest;
import com.vibepilates.model.dto.ReservaResposta;
import com.vibepilates.security.Perfis;
import com.vibepilates.service.AgendaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class AgendaController {

    private final AgendaService agenda;

    public AgendaController(AgendaService agenda) {
        this.agenda = agenda;
    }

    @GetMapping("/aulas")
    public List<AulaResposta> aulas(@RequestParam String unidade, @RequestParam String de, @RequestParam String ate, Authentication auth) {
        return agenda.listar(unidade, de, ate, auth.getName());
    }

    @PostMapping("/aulas/{id}/reservas")
    public ResponseEntity<ReservaResposta> reservar(@PathVariable String id, Authentication auth) {
        return ResponseEntity.ok(agenda.reservar(id, auth.getName()));
    }

    @GetMapping("/aulas/{id}/reservas")
    public List<ReservaResposta> reservasDaAula(@PathVariable String id) {
        return agenda.reservasDaAula(id);
    }

    @PutMapping("/aulas/{id}/presencas")
    public ResponseEntity<Void> presencas(@PathVariable String id, @RequestBody List<@Valid PresencaRequest> presencas) {
        agenda.registrarPresencas(id, presencas);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/reservas/minhas")
    public List<ReservaResposta> minhas(Authentication auth) {
        return agenda.minhas(auth.getName());
    }

    @DeleteMapping("/reservas/{id}")
    public ResponseEntity<Void> cancelar(@PathVariable String id, Authentication auth) {
        agenda.cancelar(id, auth.getName(), Perfis.tem(auth, Perfis.ADMIN, Perfis.RECEPCIONISTA));
        return ResponseEntity.noContent().build();
    }
}
