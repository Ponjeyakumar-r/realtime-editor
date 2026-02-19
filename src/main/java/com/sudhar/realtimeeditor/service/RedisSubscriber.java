package com.sudhar.realtimeeditor.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sudhar.realtimeeditor.entity.Document;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedisSubscriber implements MessageListener {

    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;

    public RedisSubscriber(SimpMessagingTemplate messagingTemplate,
                           ObjectMapper objectMapper) {
        this.messagingTemplate = messagingTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {

        try {
            String body = new String(message.getBody());

            Document doc = objectMapper.readValue(body, Document.class);

            messagingTemplate.convertAndSend(
                    "/topic/document/" + doc.getId(),
                    doc
            );

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}