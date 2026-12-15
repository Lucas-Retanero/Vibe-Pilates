package com.vibepilates.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** Envia pelo Resend. A chave vem da variável RESEND_API_KEY e nunca é registrada. */
@Service
@ConditionalOnExpression("'${app.resend.api-key:}' != ''")
public class ResendEmailService implements EmailService {
    private static final Logger log = LoggerFactory.getLogger(ResendEmailService.class);

    private final String chave;
    private final String remetente;
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public ResendEmailService(@Value("${app.resend.api-key}") String chave,
                              @Value("${app.resend.from:Vibe Pilates <onboarding@resend.dev>}") String remetente,
                              ObjectMapper json) {
        this.chave = chave;
        this.remetente = remetente;
        this.json = json;
    }

    @Override
    public void enviar(String para, String assunto, String texto) {
        try {
            String corpo = json.writeValueAsString(Map.of("from", remetente, "to", new String[]{para}, "subject", assunto, "text", texto));
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.resend.com/emails"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer " + chave)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(corpo)).build();
            HttpResponse<String> r = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() >= 300) log.warn("Resend recusou o e-mail: HTTP {}", r.statusCode());
        } catch (Exception e) {
            log.warn("Não foi possível enviar o e-mail: {}", e.getClass().getSimpleName());
        }
    }
}
