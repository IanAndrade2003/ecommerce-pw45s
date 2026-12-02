package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.Order;
import br.edu.utfpr.pb.pw44s.server.model.OrderStatus;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class AdminOrderDetailDTO {
    private Long id;
    private LocalDateTime date;
    private Double totalValue;
    private OrderStatus status;
    private String trackingCode;
    private String customerName;
    private String customerUsername;
    private String customerEmail;
    private List<OrderItemDTO> items;
    private List<OrderAttachmentDTO> attachments;
    private List<OrderHistoryDTO> history;

    public static AdminOrderDetailDTO from(Order order, List<OrderAttachmentDTO> attachments, List<OrderHistoryDTO> history) {
        AdminOrderDetailDTO dto = new AdminOrderDetailDTO();
        dto.setId(order.getId());
        dto.setDate(order.getDate());
        dto.setTotalValue(order.getTotalValue());
        dto.setStatus(order.getStatus());
        dto.setTrackingCode(order.getTrackingCode());
        dto.setCustomerName(order.getUser().getDisplayName());
        dto.setCustomerUsername(order.getUser().getUsername());
        dto.setCustomerEmail(order.getUser().getEmail());
        dto.setItems(order.getItems().stream().map(item -> {
            OrderItemDTO itemDTO = new OrderItemDTO();
            itemDTO.setProductId(item.getProduct().getId());
            itemDTO.setProductName(item.getProduct().getName());
            itemDTO.setQuantity(item.getQuantity());
            itemDTO.setPrice(item.getPrice());
            return itemDTO;
        }).toList());
        dto.setAttachments(attachments);
        dto.setHistory(history);
        return dto;
    }
}
