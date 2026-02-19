package com.sudhar.realtimeeditor.repository;

import com.sudhar.realtimeeditor.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<Document, Long> {
}