package br.edu.utfpr.pb.pw44s.server.repository;

import br.edu.utfpr.pb.pw44s.server.model.AttachmentType;
import br.edu.utfpr.pb.pw44s.server.model.OrderAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrderAttachmentRepository extends JpaRepository<OrderAttachment, Long> {
    List<OrderAttachment> findByOrderIdOrderByUploadedAtDesc(Long orderId);
    Optional<OrderAttachment> findByIdAndOrderId(Long id, Long orderId);
    boolean existsByOrderIdAndTypeAndContentType(Long orderId, AttachmentType type, String contentType);
}
