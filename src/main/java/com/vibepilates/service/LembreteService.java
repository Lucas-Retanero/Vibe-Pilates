package com.vibepilates.service;

import com.vibepilates.model.Reserva;
import com.vibepilates.model.SituacaoReserva;
import com.vibepilates.model.Usuario;
import com.vibepilates.repository.UsuarioRepository;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class LembreteService {

    private final MongoTemplate mongo;
    private final UsuarioRepository usuarios;
    private final EmailService email;
    private final Clock relogio;

    public LembreteService(MongoTemplate mongo, UsuarioRepository usuarios, EmailService email, Clock relogio) {
        this.mongo = mongo;
        this.usuarios = usuarios;
        this.email = email;
        this.relogio = relogio;
    }

    /** Devolve quantos lembretes saíram. Cada reserva recebe um só. */
    public int enviarLembretesDeAmanha() {
        LocalDate amanha = LocalDate.now(relogio).plusDays(1);
        int enviados = 0;
        for (Reserva r : mongo.find(Query.query(where("data").is(amanha.toString()).and("situacao").is(SituacaoReserva.CONFIRMADA)
                .and("lembreteEm").is(null)), Reserva.class)) {
            // marca antes de enviar: se duas execuções se cruzarem, só uma envia
            if (mongo.updateFirst(Query.query(where("_id").is(r.getId()).and("lembreteEm").is(null)),
                    new Update().set("lembreteEm", Instant.now(relogio)), Reserva.class).getModifiedCount() == 0) continue;
            Optional<Usuario> u = usuarios.findById(r.getIdUsuario());
            if (u.isEmpty() || u.get().getEmail() == null) continue;
            email.enviar(u.get().getEmail(), "Lembrete: " + r.getModalidade() + " amanhã às " + r.getHoraInicio(),
                    "Olá, " + u.get().getNome() + "!\n\nSua aula de " + r.getModalidade() + " é amanhã, "
                            + amanha.format(DateTimeFormatter.ofPattern("dd/MM")) + ", às " + r.getHoraInicio()
                            + ".\nSe não puder vir, cancele pelo app até 3 horas antes.\n\nVibe Pilates");
            enviados++;
        }
        return enviados;
    }
}
