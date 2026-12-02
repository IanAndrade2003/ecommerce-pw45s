package br.edu.utfpr.pb.pw44s.server.service;

import br.edu.utfpr.pb.pw44s.server.dto.OrderAttachmentDTO;
import br.edu.utfpr.pb.pw44s.server.model.AttachmentType;
import br.edu.utfpr.pb.pw44s.server.model.Order;
import br.edu.utfpr.pb.pw44s.server.model.OrderAttachment;
import br.edu.utfpr.pb.pw44s.server.repository.OrderAttachmentRepository;
import br.edu.utfpr.pb.pw44s.server.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Service
public class AttachmentService {
    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("application/pdf", "image/png", "image/jpeg");

    private final OrderRepository orderRepository;
    private final OrderAttachmentRepository attachmentRepository;
    private final AuditService auditService;
    private final Path storagePath;

    public AttachmentService(
            OrderRepository orderRepository,
            OrderAttachmentRepository attachmentRepository,
            AuditService auditService,
            @Value("${app.storage.location:uploads}") String storageLocation
    ) {
        this.orderRepository = orderRepository;
        this.attachmentRepository = attachmentRepository;
        this.auditService = auditService;
        this.storagePath = Path.of(storageLocation).toAbsolutePath().normalize();
    }

    @Transactional
    public OrderAttachmentDTO upload(Long orderId, MultipartFile file, AttachmentType type, String username) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione um arquivo.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O arquivo excede o limite de 10 MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de arquivo não permitido.");
        }
        if (type == AttachmentType.NOTA_FISCAL && !"application/pdf".equals(contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A nota fiscal deve estar em PDF.");
        }
        validateSignature(file, contentType);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado."));
        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename() == null ? "anexo" : file.getOriginalFilename());
        originalFilename = Path.of(originalFilename).getFileName().toString();
        String extension = originalFilename.lastIndexOf('.') < 0 ? "" : originalFilename.substring(originalFilename.lastIndexOf('.')).toLowerCase();
        String storedFilename = UUID.randomUUID() + extension;

        try {
            Files.createDirectories(storagePath);
            Path target = storagePath.resolve(storedFilename).normalize();
            if (!target.startsWith(storagePath)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nome de arquivo inválido.");
            }
            file.transferTo(target);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Não foi possível armazenar o arquivo.");
        }

        OrderAttachment attachment = attachmentRepository.save(OrderAttachment.builder()
                .order(order)
                .type(type)
                .originalFilename(originalFilename)
                .storedFilename(storedFilename)
                .contentType(contentType)
                .sizeBytes(file.getSize())
                .uploadedBy(username)
                .uploadedAt(LocalDateTime.now())
                .build());
        auditService.record("ORDER_ATTACHMENT_UPLOADED", "ORDER", orderId, username,
                "Arquivo: " + originalFilename + "; tipo: " + type, true);
        return OrderAttachmentDTO.from(attachment);
    }

    private void validateSignature(MultipartFile file, String contentType) {
        try (var input = file.getInputStream()) {
            byte[] header = input.readNBytes(8);
            boolean valid = switch (contentType) {
                case "application/pdf" -> header.length >= 5 && header[0] == 0x25 && header[1] == 0x50 && header[2] == 0x44 && header[3] == 0x46 && header[4] == 0x2D;
                case "image/png" -> header.length == 8 && header[0] == (byte) 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47 && header[4] == 0x0D && header[5] == 0x0A && header[6] == 0x1A && header[7] == 0x0A;
                case "image/jpeg" -> header.length >= 3 && header[0] == (byte) 0xFF && header[1] == (byte) 0xD8 && header[2] == (byte) 0xFF;
                default -> false;
            };
            if (!valid) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O conteúdo do arquivo não corresponde ao MIME informado.");
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não foi possível validar o conteúdo do arquivo.");
        }
    }

    @Transactional(readOnly = true)
    public Resource download(Long orderId, Long attachmentId) {
        OrderAttachment attachment = attachmentRepository.findByIdAndOrderId(attachmentId, orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Anexo não encontrado."));
        Path file = storagePath.resolve(attachment.getStoredFilename()).normalize();
        if (!file.startsWith(storagePath) || !Files.exists(file)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Arquivo não encontrado no armazenamento.");
        }
        return new FileSystemResource(file);
    }
}
