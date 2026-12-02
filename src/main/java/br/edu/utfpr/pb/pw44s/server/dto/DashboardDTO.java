package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
public class DashboardDTO {
    private long totalOrders;
    private Map<OrderStatus, Long> ordersByStatus;
    private List<MonthlySalesDTO> monthlySales;

    @Data
    @AllArgsConstructor
    public static class MonthlySalesDTO {
        private String month;
        private Double total;
    }
}
