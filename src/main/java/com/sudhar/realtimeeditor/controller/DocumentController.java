package com.sudhar.realtimeeditor.controller;

import com.sudhar.realtimeeditor.entity.Document;
import com.sudhar.realtimeeditor.service.DocumentService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping
    public Document createDocument(@RequestBody Document doc) {
        return documentService.createDocument(doc.getContent());
    }

    @GetMapping("/{id}")
    public Document getDocument(@PathVariable Long id) {
        return documentService.getDocument(id);
    }

    @PutMapping("/{id}")
    public Document updateDocument(@PathVariable Long id, @RequestBody Document doc) {
        return documentService.updateDocument(id, doc.getContent());
    }
}