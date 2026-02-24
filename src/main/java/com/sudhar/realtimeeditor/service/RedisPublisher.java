package com.sudhar.realtimeeditor.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sudhar.realtimeeditor.dto.PresenceMessage;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class RedisPublisher {

    private final StringRedisTemplate redisTemplate;
    private final ChannelTopic topic;
    private final ObjectMapper objectMapper;

    public RedisPublisher(StringRedisTemplate redisTemplate,
                          ChannelTopic topic,
                          ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.topic = topic;
        this.objectMapper = objectMapper;
    }

    // 🔥 Publish document edits
    public void publish(Object message) {

        try {
            String json = objectMapper.writeValueAsString(message);
            redisTemplate.convertAndSend(topic.getTopic(), json);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 🔥 Publish presence state (FIXED JSON SERIALIZATION)
    public void publishPresence(Long docId, Set<String> users) {

        try {
            PresenceMessage msg = new PresenceMessage();
            msg.setDocumentId(docId);
            msg.setUsers(users);

            String json = objectMapper.writeValueAsString(msg);

            redisTemplate.convertAndSend("presence:" + docId, json);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}