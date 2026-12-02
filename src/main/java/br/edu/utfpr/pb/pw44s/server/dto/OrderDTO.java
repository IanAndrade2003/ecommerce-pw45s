package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.OrderStatus;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderDTO {
    private Long id;
    private LocalDateTime date;
    private Double totalValue;
    private OrderStatus status;
    private String trackingCode;
    private List<OrderItemDTO> items;
}
