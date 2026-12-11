package com.codesupreme.sifarisqrupu.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final com.codesupreme.sifarisqrupu.social.SocialSocketAuth socialAuth;
    public WebSocketConfig(com.codesupreme.sifarisqrupu.social.SocialSocketAuth socialAuth){this.socialAuth=socialAuth;}

    @Override public void configureClientInboundChannel(org.springframework.messaging.simp.config.ChannelRegistration registration){registration.interceptors(socialAuth);}

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic", "/queue");
        config.setApplicationDestinationPrefixes("/app");
    }

    @Override
public void registerStompEndpoints(StompEndpointRegistry registry) {
    registry.addEndpoint("/ws")
            .setAllowedOriginPatterns("*");
}
}
