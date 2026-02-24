package com.sudhar.realtimeeditor.dto;

import lombok.Data;

@Data
public class EditMessage {

    private Long documentId;

    // 🔥 NEW — document state version
    private Long version;

    // cursor position where change happens
    private Integer position;

    // text inserted by user (can be null)
    private String insertedText;

    // number of characters deleted (0 if none)
    private Integer deleteLength;
    private String username;
}