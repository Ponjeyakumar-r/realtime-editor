package com.sudhar.realtimeeditor.dto;

import lombok.Data;

import java.util.Set;

@Data
public class PresenceMessage {

    private Long documentId;

    // 🔥 list of active users
    private Set<String> users;
}