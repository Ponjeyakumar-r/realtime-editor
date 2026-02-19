package com.sudhar.realtimeeditor.controller;

import com.sudhar.realtimeeditor.dto.EditMessage;
import com.sudhar.realtimeeditor.entity.Document;
import com.sudhar.realtimeeditor.service.DocumentService;
import com.sudhar.realtimeeditor.service.RedisPublisher;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

@Controller
public class RealtimeController {

    private final DocumentService documentService;
    private final RedisPublisher redisPublisher;

    public RealtimeController(DocumentService documentService,
                              RedisPublisher redisPublisher) {
        this.documentService = documentService;
        this.redisPublisher = redisPublisher;
    }

    @MessageMapping("/edit")
    public void handleEdit(EditMessage message) {

        // 1️⃣ Update database first
        Document updated = documentService.updateDocument(
                message.getDocumentId(),
                message.getContent()
        );

        // 2️⃣ Publish to Redis instead of broadcasting directly
        redisPublisher.publish(updated);
    }
}
