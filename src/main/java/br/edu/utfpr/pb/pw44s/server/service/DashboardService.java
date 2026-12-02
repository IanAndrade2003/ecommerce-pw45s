package br.edu.utfpr.pb.pw44s.server.service;

import br.edu.utfpr.pb.pw44s.server.dto.DashboardDTO;
import br.edu.utfpr.pb.pw44s.server.model.OrderStatus;
import br.edu.utfpr.pb.pw44s.server.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {
    private final OrderRepository orderRepository;

    public DashboardService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public DashboardDTO getDashboard() {
        Map<OrderStatus, Long> counts = new EnumMap<>(OrderStatus.class);
        long total = 0;
        for (OrderStatus status : OrderStatus.values()) {
            long count = orderRepository.countByStatus(status);
            counts.put(status, count);
            total += count;
        }
        LocalDate firstMonth = LocalDate.now().withDayOfMonth(1).minusMonths(11);
        Map<String, Double> salesByMonth = new HashMap<>();
        orderRepository.findMonthlySales(firstMonth.atStartOfDay()).forEach(row ->
                salesByMonth.put(row.getMonth(), row.getTotal() == null ? 0.0 : row.getTotal()));
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");
        List<DashboardDTO.MonthlySalesDTO> monthlySales = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            String month = firstMonth.plusMonths(i).format(formatter);
            monthlySales.add(new DashboardDTO.MonthlySalesDTO(month, salesByMonth.getOrDefault(month, 0.0)));
        }
        return new DashboardDTO(total, counts, monthlySales);
    }
}
