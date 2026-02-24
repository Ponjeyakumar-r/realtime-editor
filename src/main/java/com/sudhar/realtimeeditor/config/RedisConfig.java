package com.sudhar.realtimeeditor.config;

import com.sudhar.realtimeeditor.service.RedisSubscriber;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

@Configuration
public class RedisConfig {

    // ============================
    // REDIS CONNECTION
    // ============================
    @Bean
    public LettuceConnectionFactory connectionFactory() {
        return new LettuceConnectionFactory();
    }

    // ============================
    // DOCUMENT CHANNEL
    // ============================
    @Bean
    public ChannelTopic topic() {
        return new ChannelTopic("document-updates");
    }

    // ============================
    // REDIS LISTENER CONTAINER
    // ============================
    @Bean
    public RedisMessageListenerContainer redisContainer(
            LettuceConnectionFactory connectionFactory,
            RedisSubscriber redisSubscriber,
            ChannelTopic topic) {

        RedisMessageListenerContainer container = new RedisMessageListenerContainer();

        container.setConnectionFactory(connectionFactory);

        // 🔥 Listen to document edits
        container.addMessageListener(redisSubscriber, topic);

        // 🔥 Listen to ALL presence channels
        container.addMessageListener(redisSubscriber, new PatternTopic("presence:*"));

        return container;
    }
}