package com.vibepilates;

import com.vibepilates.chat.websocket.ChatSocketMessage;
import com.vibepilates.chat.websocket.WebSocketChatController;
import com.vibepilates.chat.websocket.WebSocketConfig;
import com.vibepilates.model.Usuario;
import com.vibepilates.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ChatSegurancaTest {

    Message<byte[]> quadro(StompCommand comando, String destino) {
        StompHeaderAccessor a = StompHeaderAccessor.create(comando);
        a.setDestination(destino);
        a.setUser(() -> "aluna");
        return MessageBuilder.createMessage(new byte[0], a.getMessageHeaders());
    }

    @Test
    void clienteSoAssinaAPropriaFilaESoEnviaParaAAplicacao() {
        var regra = WebSocketConfig.destinosPermitidos();
        assertNotNull(regra.preSend(quadro(StompCommand.SUBSCRIBE, "/user/queue/messages"), null));
        assertNotNull(regra.preSend(quadro(StompCommand.SEND, "/app/chat.privateMessage"), null));
        assertThrows(MessagingException.class, () -> regra.preSend(quadro(StompCommand.SUBSCRIBE, "/topic/room/a-b"), null));
        assertThrows(MessagingException.class, () -> regra.preSend(quadro(StompCommand.SUBSCRIBE, "/queue/messages-userxyz"), null));
        assertThrows(MessagingException.class, () -> regra.preSend(quadro(StompCommand.SEND, "/queue/messages-userxyz"), null));
    }

    Usuario usuario(String id, String permissao) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setNome("Nome " + id);
        u.setPermissao(permissao);
        return u;
    }

    @Test
    void remetenteVemDoLoginEAlunoNaoFalaComAluno() {
        SimpMessagingTemplate envio = mock(SimpMessagingTemplate.class);
        UsuarioRepository repo = mock(UsuarioRepository.class);
        when(repo.findById("aluna")).thenReturn(Optional.of(usuario("aluna", "Aluno")));
        when(repo.findById("outra")).thenReturn(Optional.of(usuario("outra", "Aluno")));
        when(repo.findById("prof")).thenReturn(Optional.of(usuario("prof", "Instrutor")));
        WebSocketChatController chat = new WebSocketChatController(envio, repo,
                mock(com.vibepilates.chat.history.ChatMessageRepository.class), java.time.Clock.systemUTC());

        ChatSocketMessage m = new ChatSocketMessage();
        m.setSender("prof");
        m.setRecipient("outra");
        m.setContent("oi");
        chat.sendPrivateMessage(m, () -> "aluna");
        verifyNoInteractions(envio);

        m.setRecipient("prof");
        chat.sendPrivateMessage(m, () -> "aluna");
        ArgumentCaptor<Object> enviado = ArgumentCaptor.forClass(Object.class);
        verify(envio).convertAndSendToUser(eq("prof"), eq("/queue/messages"), enviado.capture());
        assertEquals("aluna", ((ChatSocketMessage) enviado.getValue()).getSender());
    }
}
