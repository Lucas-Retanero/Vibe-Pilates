package com.vibepilates.service;

import com.vibepilates.model.FichaSaude;
import com.vibepilates.model.dto.FichaRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDate;

@Service
public class FichaService {

    private final MongoTemplate mongo;
    private final Clock relogio;

    public FichaService(MongoTemplate mongo, Clock relogio) {
        this.mongo = mongo;
        this.relogio = relogio;
    }

    public FichaSaude ler(String idAluno) {
        FichaSaude f = mongo.findById(idAluno, FichaSaude.class);
        if (f == null) { f = new FichaSaude(); f.setIdUsuario(idAluno); }
        return f;
    }

    public FichaSaude salvar(String idAluno, FichaRequest req) {
        FichaSaude f = ler(idAluno);
        f.setRestricoes(req.restricoes() == null ? "" : req.restricoes().trim());
        f.setObservacoes(req.observacoes() == null ? "" : req.observacoes().trim());
        if (req.consentimento() && !f.isConsentimento()) f.setConsentimentoEm(LocalDate.now(relogio).toString());
        if (!req.consentimento()) f.setConsentimentoEm(null);
        f.setConsentimento(req.consentimento());
        return mongo.save(f);
    }
}
