package com.vibepilates.service;

import com.vibepilates.model.Matrícula;
import com.vibepilates.model.Pagamento;
import com.vibepilates.model.SituacaoPagamento;
import com.vibepilates.model.Usuario;
import com.vibepilates.model.dto.PagamentoResposta;
import com.vibepilates.repository.UsuarioRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class FinanceiroService {

    static final Set<String> MEIOS = Set.of("DINHEIRO", "CARTAO", "PIX", "TRANSFERENCIA");

    private final MongoTemplate mongo;
    private final UsuarioRepository usuarios;
    private final Clock relogio;

    public FinanceiroService(MongoTemplate mongo, UsuarioRepository usuarios, Clock relogio) {
        this.mongo = mongo;
        this.usuarios = usuarios;
        this.relogio = relogio;
    }

    /** O plano vale por N meses (4 semanas cada); o preço do plano é o de cada mensalidade. */
    public void gerarMensalidades(Matrícula m) {
        if (m.getPlano() == null || m.getPlano().getPreco() == null) return;
        BigDecimal valor;
        try { valor = new BigDecimal(m.getPlano().getPreco().replace(",", ".")); }
        catch (NumberFormatException e) { return; }
        int parcelas = switch (m.getPlano().getRecorrencia() == null ? "" : m.getPlano().getRecorrencia().toLowerCase()) {
            case "bimestral" -> 2; case "trimestral" -> 3; case "semestral" -> 6; case "anual" -> 12; default -> 1;
        };
        LocalDate primeiro = LocalDate.now(relogio).plusDays(5);
        for (int i = 0; i < parcelas; i++) {
            Pagamento p = new Pagamento();
            p.setIdMatricula(m.getIdMatricula());
            p.setIdUsuario(m.getIdUsuario());
            p.setIdPolo(m.getIdPolo());
            p.setValor(valor.setScale(2));
            p.setVencimento(primeiro.plusWeeks(4L * i).toString());
            p.setSituacao(SituacaoPagamento.PENDENTE);
            mongo.insert(p);
        }
    }

    public int marcarAtrasados() {
        return (int) mongo.updateMulti(
                Query.query(where("situacao").is(SituacaoPagamento.PENDENTE).and("vencimento").lt(LocalDate.now(relogio).toString())),
                new Update().set("situacao", SituacaoPagamento.ATRASADO), Pagamento.class).getModifiedCount();
    }

    public List<PagamentoResposta> meus(String idUsuario) {
        marcarAtrasados();
        return mongo.find(Query.query(where("idUsuario").is(idUsuario)).with(Sort.by("vencimento")), Pagamento.class)
                .stream().map(p -> PagamentoResposta.de(p, null)).toList();
    }

    public List<PagamentoResposta> listar(String situacao) {
        marcarAtrasados();
        Query q = new Query().with(Sort.by("vencimento"));
        if (situacao != null && !situacao.isBlank()) {
            try { q.addCriteria(where("situacao").is(SituacaoPagamento.valueOf(situacao.toUpperCase()))); }
            catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Situação inválida."); }
        }
        return mongo.find(q, Pagamento.class).stream()
                .map(p -> PagamentoResposta.de(p, usuarios.findById(p.getIdUsuario()).map(Usuario::getNome).orElse("—"))).toList();
    }

    public PagamentoResposta pagar(String id, String meio) {
        String m = meio == null ? "" : meio.toUpperCase();
        if (!MEIOS.contains(m)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escolha dinheiro, cartão, Pix ou transferência.");
        Pagamento p = mongo.findAndModify(
                Query.query(where("_id").is(id).and("situacao").ne(SituacaoPagamento.PAGO)),
                new Update().set("situacao", SituacaoPagamento.PAGO).set("meio", m).set("pagoEm", LocalDate.now(relogio).toString()),
                FindAndModifyOptions.options().returnNew(true), Pagamento.class);
        if (p == null) {
            if (mongo.findById(id, Pagamento.class) == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pagamento não encontrado.");
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este pagamento já foi registrado.");
        }
        return PagamentoResposta.de(p, null);
    }
}
