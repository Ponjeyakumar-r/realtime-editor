package com.sudhar.realtimeeditor.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(columnDefinition = "TEXT")
    private String content;

    private LocalDateTime updatedAt;

    // 🔥 NEW — version number for edit ordering
    @Column(nullable = false)
    private Long version = 0L;
}