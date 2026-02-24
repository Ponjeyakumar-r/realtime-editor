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

        System.out.println(
                "EDIT -> docId=" + message.getDocumentId()
                        + " version=" + message.getVersion()
                        + " pos=" + message.getPosition()
                        + " insert=" + message.getInsertedText()
                        + " delete=" + message.getDeleteLength()
        );

        // 🔥 SERVER IS AUTHORITATIVE:
        // applyEdit() decides final content + final version
        Document authoritativeDoc = documentService.applyEdit(message);

        // 🔥 ONLY publish server-generated document
        redisPublisher.publish(authoritativeDoc);
    }
}