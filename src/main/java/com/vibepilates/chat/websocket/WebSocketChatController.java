package com.vibepilates.chat.websocket;

import com.vibepilates.model.Usuario;
import com.vibepilates.repository.UsuarioRepository;
import com.vibepilates.security.Perfis;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.time.Clock;
import java.util.Date;
import com.vibepilates.chat.history.ChatMessageDocument;
import com.vibepilates.chat.history.ChatMessageRepository;

@Controller
public class WebSocketChatController {

    private final SimpMessagingTemplate messagingTemplate;
    private final UsuarioRepository usuarios;
    private final ChatMessageRepository historico;
    private final Clock relogio;

    public WebSocketChatController(SimpMessagingTemplate messagingTemplate, UsuarioRepository usuarios,
                                   ChatMessageRepository historico, Clock relogio) {
        this.messagingTemplate = messagingTemplate;
        this.usuarios = usuarios;
        this.historico = historico;
        this.relogio = relogio;
    }

    @MessageMapping("/chat.privateMessage")
    public void sendPrivateMessage(@Payload ChatSocketMessage message, Principal principal) {
        Usuario remetente = usuarios.findById(principal.getName()).orElse(null);
        Usuario destinatario = message.getRecipient() == null ? null
                : usuarios.findById(message.getRecipient()).orElse(null);
        if (remetente == null || destinatario == null) {
            return;
        }
        // aluno conversa com a equipe, não com outros alunos
        if (Perfis.ALUNO.equals(remetente.getPermissao()) && Perfis.ALUNO.equals(destinatario.getPermissao())) {
            return;
        }
        message.setSender(remetente.getIdUsuario());
        message.setSenderName(remetente.getNome());
        ChatMessageDocument salva = new ChatMessageDocument();
        salva.setIdUsuarioRemetente(remetente.getIdUsuario());
        salva.setIdUsuarioDestinatario(destinatario.getIdUsuario());
        salva.setMensagem(message.getContent());
        salva.setDataHora(Date.from(relogio.instant()));
        historico.save(salva);
        messagingTemplate.convertAndSendToUser(destinatario.getIdUsuario(), "/queue/messages", message);
    }
}
