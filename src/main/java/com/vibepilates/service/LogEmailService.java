package com.vibepilates.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;

/** Sem chave do Resend, o e-mail só é registrado no log (nada sai do computador). */
@Service
@ConditionalOnExpression("'${app.resend.api-key:}' == ''")
public class LogEmailService implements EmailService {
    private static final Logger log = LoggerFactory.getLogger(LogEmailService.class);

    @Override
    public void enviar(String para, String assunto, String texto) {
        log.info("[e-mail simulado] para={} assunto={}", para, assunto);
    }
}
