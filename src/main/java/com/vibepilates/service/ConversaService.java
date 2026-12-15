package com.vibepilates.service;

import com.vibepilates.chat.history.ChatMessageDocument;
import com.vibepilates.model.Usuario;
import com.vibepilates.model.dto.ConversaResposta;
import com.vibepilates.model.dto.MensagemResposta;
import com.vibepilates.repository.UsuarioRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.util.*;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class ConversaService {

    private final MongoTemplate mongo;
    private final UsuarioRepository usuarios;

    public ConversaService(MongoTemplate mongo, UsuarioRepository usuarios) {
        this.mongo = mongo;
        this.usuarios = usuarios;
    }

    private static final Sort ORDEM = Sort.by("dataHora", "idMensagemChat");

    public List<ConversaResposta> listar(String eu) {
        List<ChatMessageDocument> todas = mongo.find(new Query(new Criteria().orOperator(
                where("idUsuarioRemetente").is(eu), where("idUsuarioDestinatario").is(eu))).with(ORDEM), ChatMessageDocument.class);
        Map<String, ChatMessageDocument> ultima = new LinkedHashMap<>();
        Map<String, Long> naoLidas = new HashMap<>();
        for (ChatMessageDocument m : todas) {
            String outro = m.getIdUsuarioRemetente().equals(eu) ? m.getIdUsuarioDestinatario() : m.getIdUsuarioRemetente();
            ultima.remove(outro);
            ultima.put(outro, m);
            if (m.getIdUsuarioDestinatario().equals(eu) && !m.isLida()) naoLidas.merge(outro, 1L, Long::sum);
        }
        List<ConversaResposta> lista = new ArrayList<>();
        for (Map.Entry<String, ChatMessageDocument> e : ultima.entrySet()) {
            String nome = usuarios.findById(e.getKey()).map(Usuario::getNome).orElse("—");
            lista.add(new ConversaResposta(e.getKey(), nome, e.getValue().getMensagem(), e.getValue().getDataHora(), naoLidas.getOrDefault(e.getKey(), 0L)));
        }
        Collections.reverse(lista);
        return lista;
    }

    /** Só devolve a conversa entre quem pediu e o outro, e marca como lidas as que chegaram. */
    public List<MensagemResposta> mensagens(String eu, String outro) {
        Criteria entre = new Criteria().orOperator(
                where("idUsuarioRemetente").is(eu).and("idUsuarioDestinatario").is(outro),
                where("idUsuarioRemetente").is(outro).and("idUsuarioDestinatario").is(eu));
        List<ChatMessageDocument> lista = mongo.find(new Query(entre).with(ORDEM), ChatMessageDocument.class);
        mongo.updateMulti(Query.query(where("idUsuarioRemetente").is(outro).and("idUsuarioDestinatario").is(eu).and("lida").is(false)),
                new Update().set("lida", true), ChatMessageDocument.class);
        return lista.stream().map(m -> new MensagemResposta(m.getIdMensagemChat(), m.getIdUsuarioRemetente(),
                m.getIdUsuarioDestinatario(), m.getMensagem(), m.getDataHora(), m.isLida())).toList();
    }
}
