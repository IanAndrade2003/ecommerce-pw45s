package br.edu.utfpr.pb.pw44s.server.service;

import br.edu.utfpr.pb.pw44s.server.model.AuditLog;
import br.edu.utfpr.pb.pw44s.server.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

@Service
public class AuditService {
    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    public void record(String operation, String entityType, Long entityId, String username, String details, boolean success) {
        repository.save(AuditLog.builder()
                .operation(operation)
                .entityType(entityType)
                .entityId(entityId)
                .username(username == null ? "sistema" : username)
                .details(details)
                .success(success)
                .createdAt(LocalDateTime.now())
                .build());
    }
}
