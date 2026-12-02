package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.OrderStatus;
import br.edu.utfpr.pb.pw44s.server.model.OrderStatusHistory;
import lombok.AllArgsConstructor;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class OrderHistoryDTO {
    private OrderStatus previousStatus;
    private OrderStatus newStatus;
    private String changedBy;
    private LocalDateTime changedAt;

    public static OrderHistoryDTO from(OrderStatusHistory history) {
        return new OrderHistoryDTO(history.getPreviousStatus(), history.getNewStatus(),
                history.getChangedBy(), history.getChangedAt());
    }
}
