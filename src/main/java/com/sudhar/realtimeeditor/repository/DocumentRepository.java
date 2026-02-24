package com.sudhar.realtimeeditor.repository;

import com.sudhar.realtimeeditor.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    // 🔥 Direct update INCLUDING version (CRITICAL FIX)
    @Modifying
    @Query("""
            update Document d
            set d.content = :content,
                d.updatedAt = :updatedAt,
                d.version = :version
            where d.id = :id
           """)
    void updateContent(Long id,
                       String content,
                       LocalDateTime updatedAt,
                       Long version);
}