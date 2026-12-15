package com.vibepilates.controller;

import com.vibepilates.model.FichaSaude;
import com.vibepilates.model.dto.*;
import com.vibepilates.security.Perfis;
import com.vibepilates.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class GestaoController {

    private final ConversaService conversas;
    private final FichaService fichas;
    private final FinanceiroService financeiro;
    private final PainelService painel;

    public GestaoController(ConversaService conversas, FichaService fichas, FinanceiroService financeiro, PainelService painel) {
        this.conversas = conversas;
        this.fichas = fichas;
        this.financeiro = financeiro;
        this.painel = painel;
    }

    @GetMapping("/conversas")
    public List<ConversaResposta> conversas(Authentication auth) {
        return conversas.listar(auth.getName());
    }

    @GetMapping("/conversas/{idOutro}/mensagens")
    public List<MensagemResposta> mensagens(@PathVariable String idOutro, Authentication auth) {
        return conversas.mensagens(auth.getName(), idOutro);
    }

    @GetMapping("/alunos/{id}/ficha")
    public FichaSaude ficha(@PathVariable String id, Authentication auth) {
        if (!id.equals(auth.getName()) && !Perfis.tem(auth, Perfis.ADMIN, Perfis.RECEPCIONISTA, Perfis.INSTRUTOR)) throw negado();
        return fichas.ler(id);
    }

    @PutMapping("/alunos/{id}/ficha")
    public FichaSaude salvarFicha(@PathVariable String id, @Valid @RequestBody FichaRequest req, Authentication auth) {
        if (!id.equals(auth.getName()) && !Perfis.tem(auth, Perfis.ADMIN, Perfis.RECEPCIONISTA)) throw negado();
        return fichas.salvar(id, req);
    }

    @GetMapping("/pagamentos/meus")
    public List<PagamentoResposta> meusPagamentos(Authentication auth) {
        return financeiro.meus(auth.getName());
    }

    @GetMapping("/pagamentos")
    public List<PagamentoResposta> pagamentos(@RequestParam(required = false) String situacao) {
        return financeiro.listar(situacao);
    }

    @PutMapping("/pagamentos/{id}/pagar")
    public PagamentoResposta pagar(@PathVariable String id, @Valid @RequestBody PagarRequest req) {
        return financeiro.pagar(id, req.meio());
    }

    @GetMapping("/painel/resumo")
    public PainelResumo resumo() {
        return painel.resumo();
    }

    private static ResponseStatusException negado() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem acesso a isto.");
    }
}
