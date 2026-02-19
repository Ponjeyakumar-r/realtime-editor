package com.sudhar.realtimeeditor.service;

import com.sudhar.realtimeeditor.entity.Document;
import com.sudhar.realtimeeditor.repository.DocumentRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;

    public DocumentService(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    public Document createDocument(String content) {
        Document doc = new Document();
        doc.setContent(content);
        doc.setUpdatedAt(LocalDateTime.now());
        return documentRepository.save(doc);
    }

    public Document getDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found"));
    }

    public Document updateDocument(Long id, String content) {
        Document doc = getDocument(id);
        doc.setContent(content);
        doc.setUpdatedAt(LocalDateTime.now());
        return documentRepository.save(doc);
    }
}