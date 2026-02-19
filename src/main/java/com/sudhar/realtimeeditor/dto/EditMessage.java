package com.sudhar.realtimeeditor.dto;

import lombok.Data;

@Data
public class EditMessage {

    private Long documentId;
    private String content;
}