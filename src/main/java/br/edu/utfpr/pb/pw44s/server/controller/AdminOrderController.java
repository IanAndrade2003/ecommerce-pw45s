package br.edu.utfpr.pb.pw44s.server.controller;

import br.edu.utfpr.pb.pw44s.server.dto.*;
import br.edu.utfpr.pb.pw44s.server.model.AttachmentType;
import br.edu.utfpr.pb.pw44s.server.model.OrderAttachment;
import br.edu.utfpr.pb.pw44s.server.repository.OrderAttachmentRepository;
import br.edu.utfpr.pb.pw44s.server.service.AdminOrderService;
import br.edu.utfpr.pb.pw44s.server.service.AttachmentService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/admin/orders")
public class AdminOrderController {
    private final AdminOrderService adminOrderService;
    private final AttachmentService attachmentService;
    private final OrderAttachmentRepository attachmentRepository;

    public AdminOrderController(AdminOrderService adminOrderService, AttachmentService attachmentService,
                                OrderAttachmentRepository attachmentRepository) {
        this.adminOrderService = adminOrderService;
        this.attachmentService = attachmentService;
        this.attachmentRepository = attachmentRepository;
    }

    @GetMapping
    public Page<AdminOrderSummaryDTO> list(
            @RequestParam(required = false) br.edu.utfpr.pb.pw44s.server.model.OrderStatus status,
            @RequestParam(required = false) String customer,
            @RequestParam(required = false) LocalDateTime fromDate,
            @RequestParam(required = false) LocalDateTime toDate,
            @PageableDefault(size = 20, sort = "date", direction = Sort.Direction.DESC) Pageable pageable) {
        return adminOrderService.list(status, customer, fromDate, toDate, pageable);
    }

    @GetMapping("/{id}")
    public AdminOrderDetailDTO detail(@PathVariable Long id) {
        return adminOrderService.detail(id);
    }

    @PatchMapping("/{id}/status")
    public AdminOrderDetailDTO updateStatus(@PathVariable Long id, @RequestBody @Valid OrderStatusUpdateDTO request,
                                            Authentication authentication) {
        return adminOrderService.updateStatus(id, request, authentication.getName());
    }

    @PostMapping(value = "/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public OrderAttachmentDTO upload(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                                     @RequestParam("type") AttachmentType type, Authentication authentication) {
        return attachmentService.upload(id, file, type, authentication.getName());
    }

    @GetMapping("/{id}/attachments/{attachmentId}")
    public ResponseEntity<Resource> download(@PathVariable Long id, @PathVariable Long attachmentId) {
        Resource resource = attachmentService.download(id, attachmentId);
        OrderAttachment attachment = attachmentRepository.findByIdAndOrderId(attachmentId, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Anexo não encontrado."));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(attachment.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(attachment.getOriginalFilename(), StandardCharsets.UTF_8).build().toString())
                .body(resource);
    }
}
