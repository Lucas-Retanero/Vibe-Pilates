package com.vibepilates.chat.websocket;

import com.vibepilates.model.Usuario;
import com.vibepilates.repository.UsuarioRepository;
import com.vibepilates.security.Perfis;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
public class WebSocketChatController {

    private final SimpMessagingTemplate messagingTemplate;
    private final UsuarioRepository usuarios;

    public WebSocketChatController(SimpMessagingTemplate messagingTemplate, UsuarioRepository usuarios) {
        this.messagingTemplate = messagingTemplate;
        this.usuarios = usuarios;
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
        messagingTemplate.convertAndSendToUser(destinatario.getIdUsuario(), "/queue/messages", message);
    }
}
