package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.AttachmentType;
import br.edu.utfpr.pb.pw44s.server.model.OrderAttachment;
import lombok.AllArgsConstructor;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class OrderAttachmentDTO {
    private Long id;
    private AttachmentType type;
    private String originalFilename;
    private String contentType;
    private long sizeBytes;
    private String uploadedBy;
    private LocalDateTime uploadedAt;

    public static OrderAttachmentDTO from(OrderAttachment attachment) {
        return new OrderAttachmentDTO(attachment.getId(), attachment.getType(),
                attachment.getOriginalFilename(), attachment.getContentType(),
                attachment.getSizeBytes(), attachment.getUploadedBy(), attachment.getUploadedAt());
    }
}
