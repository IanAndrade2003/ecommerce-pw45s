package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.Order;
import br.edu.utfpr.pb.pw44s.server.model.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class AdminOrderSummaryDTO {
    private Long id;
    private LocalDateTime date;
    private Double totalValue;
    private OrderStatus status;
    private String customerName;
    private String customerUsername;
    private String customerEmail;
    private String trackingCode;

    public static AdminOrderSummaryDTO from(Order order) {
        return new AdminOrderSummaryDTO(order.getId(), order.getDate(), order.getTotalValue(),
                order.getStatus(), order.getUser().getDisplayName(), order.getUser().getUsername(),
                order.getUser().getEmail(), order.getTrackingCode());
    }
}
