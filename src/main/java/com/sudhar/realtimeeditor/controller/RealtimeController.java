package com.sudhar.realtimeeditor.controller;

import com.sudhar.realtimeeditor.dto.EditMessage;
import com.sudhar.realtimeeditor.dto.PresenceMessage;
import com.sudhar.realtimeeditor.entity.Document;
import com.sudhar.realtimeeditor.service.DocumentService;
import com.sudhar.realtimeeditor.service.PresenceService;
import com.sudhar.realtimeeditor.service.RedisPublisher;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

@Controller
public class RealtimeController {

    private final DocumentService documentService;
    private final RedisPublisher redisPublisher;
    private final PresenceService presenceService;

    public RealtimeController(DocumentService documentService,
                              RedisPublisher redisPublisher,
                              PresenceService presenceService) {
        this.documentService = documentService;
        this.redisPublisher = redisPublisher;
        this.presenceService = presenceService;
    }

    // ============================
    // 🔥 REALTIME EDIT
    // ============================
    @MessageMapping("/edit")
    public void handleEdit(EditMessage message) {

        System.out.println(
                "EDIT -> docId=" + message.getDocumentId()
                        + " version=" + message.getVersion()
                        + " user=" + message.getUsername()
                        + " pos=" + message.getPosition()
                        + " insert=" + message.getInsertedText()
                        + " delete=" + message.getDeleteLength()
        );

        Document authoritativeDoc = documentService.applyEdit(message);

        redisPublisher.publish(authoritativeDoc);
    }

    // ============================
    // 👤 USER JOIN
    // ============================
    @MessageMapping("/join")
    public void join(PresenceMessage message) {

        Long docId = message.getDocumentId();
        String username = message.getUsers().iterator().next();

        System.out.println("JOIN -> " + username + " docId=" + docId);

        presenceService.join(docId, username);

        redisPublisher.publishPresence(
                docId,
                presenceService.getUsers(docId)
        );
    }

    // ============================
    // 👋 USER LEAVE
    // ============================
    @MessageMapping("/leave")
    public void leave(PresenceMessage message) {

        Long docId = message.getDocumentId();
        String username = message.getUsers().iterator().next();

        System.out.println("LEAVE -> " + username + " docId=" + docId);

        presenceService.leave(docId, username);

        redisPublisher.publishPresence(
                docId,
                presenceService.getUsers(docId)
        );
    }
}