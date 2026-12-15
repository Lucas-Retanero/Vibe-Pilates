package com.vibepilates.chat.websocket;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/** A identidade no chat é a do login (cookie), nunca um nome enviado pelo navegador. */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    public static ChannelInterceptor destinosPermitidos() {
        return new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
                StompCommand comando = accessor.getCommand();
                String destino = accessor.getDestination();
                boolean assinaturaAlheia = comando == StompCommand.SUBSCRIBE
                        && (destino == null || !destino.startsWith("/user/queue/"));
                boolean envioDireto = comando == StompCommand.SEND
                        && (destino == null || !destino.startsWith("/app/"));
                if (assinaturaAlheia || envioDireto) {
                    throw new MessagingException("Destino não permitido.");
                }
                return message;
            }
        };
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(destinosPermitidos());
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/queue");
        config.setApplicationDestinationPrefixes("/app");
        config.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // sem origens extras: só páginas servidas por este servidor conectam
        registry.addEndpoint("/ws").withSockJS();
    }
}
