package com.sudhar.realtimeeditor.service;

import com.sudhar.realtimeeditor.dto.EditMessage;
import com.sudhar.realtimeeditor.entity.Document;
import com.sudhar.realtimeeditor.repository.DocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.*;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;

    private final Map<Long, String> liveDocuments = new ConcurrentHashMap<>();
    private final Map<Long, Long> liveVersions = new ConcurrentHashMap<>();
    private final Map<Long, ScheduledFuture<?>> saveTasks = new ConcurrentHashMap<>();

    private final ScheduledExecutorService scheduler =
            Executors.newScheduledThreadPool(1);

    public DocumentService(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    public Document createDocument(String content) {

        Document doc = new Document();
        doc.setContent(content);
        doc.setUpdatedAt(LocalDateTime.now());
        doc.setVersion(0L); // 🔥 IMPORTANT

        Document saved = documentRepository.save(doc);

        liveDocuments.put(saved.getId(), saved.getContent());
        liveVersions.put(saved.getId(), saved.getVersion());

        return saved;
    }

    public Document getDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found"));
    }

    public Document updateDocument(Long id, String content) {

        Document doc = getDocument(id);

        doc.setContent(content);
        doc.setUpdatedAt(LocalDateTime.now());
        doc.setVersion(doc.getVersion() + 1);

        liveDocuments.put(id, content);
        liveVersions.put(id, doc.getVersion());

        return documentRepository.save(doc);
    }

    // 🔥 VERSION-AWARE REALTIME EDIT
    public Document applyEdit(EditMessage message) {

        Long id = message.getDocumentId();

        // Load memory state once
        String content = liveDocuments.computeIfAbsent(id, key -> {
            Document dbDoc = getDocument(key);
            liveVersions.put(key, dbDoc.getVersion());
            return dbDoc.getContent() != null ? dbDoc.getContent() : "";
        });

        Long currentVersion = liveVersions.getOrDefault(id, 0L);

        // Ignore outdated edits
        if (message.getVersion() != null &&
                message.getVersion() < currentVersion) {

            System.out.println("⚠ Ignoring outdated edit version="
                    + message.getVersion()
                    + " current=" + currentVersion);

            Document ignored = new Document();
            ignored.setId(id);
            ignored.setContent(content);
            ignored.setVersion(currentVersion);
            ignored.setUpdatedAt(LocalDateTime.now());

            return ignored;
        }

        StringBuilder sb = new StringBuilder(content);

        int position = message.getPosition() != null ? message.getPosition() : 0;

        if (message.getDeleteLength() != null && message.getDeleteLength() > 0) {
            int end = Math.min(position + message.getDeleteLength(), sb.length());
            if (position >= 0 && position <= sb.length()) {
                sb.delete(position, end);
            }
        }

        if (message.getInsertedText() != null) {
            if (position >= 0 && position <= sb.length()) {
                sb.insert(position, message.getInsertedText());
            }
        }

        String updatedContent = sb.toString();

        Long newVersion = currentVersion + 1;

        liveDocuments.put(id, updatedContent);
        liveVersions.put(id, newVersion);

        scheduleSave(id);

        Document doc = new Document();
        doc.setId(id);
        doc.setContent(updatedContent);
        doc.setVersion(newVersion);
        doc.setUpdatedAt(LocalDateTime.now());

        return doc;
    }

    private void scheduleSave(Long documentId) {

        ScheduledFuture<?> existingTask = saveTasks.get(documentId);

        if (existingTask != null) {
            existingTask.cancel(false);
        }

        ScheduledFuture<?> newTask = scheduler.schedule(() -> {

            System.out.println("💾 Debounced SAVE -> docId=" + documentId);

            saveToDatabase(documentId);

        }, 1200, TimeUnit.MILLISECONDS);

        saveTasks.put(documentId, newTask);
    }

    @Transactional
    public void saveToDatabase(Long documentId) {

        String content = liveDocuments.get(documentId);
        Long version = liveVersions.get(documentId);

        if (content != null && version != null) {

            documentRepository.updateContent(
                    documentId,
                    content,
                    LocalDateTime.now(),
                    version
            );
        }
    }
}