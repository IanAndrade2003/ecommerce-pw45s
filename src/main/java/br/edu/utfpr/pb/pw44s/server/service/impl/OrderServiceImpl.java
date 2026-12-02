package br.edu.utfpr.pb.pw44s.server.service.impl;

import br.edu.utfpr.pb.pw44s.server.model.*;
import br.edu.utfpr.pb.pw44s.server.repository.*;
import br.edu.utfpr.pb.pw44s.server.service.AuditService;
import br.edu.utfpr.pb.pw44s.server.service.IOrderService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderServiceImpl implements IOrderService {
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final AuditService auditService;

    public OrderServiceImpl(OrderRepository orderRepository, UserRepository userRepository,
                            ProductRepository productRepository, OrderStatusHistoryRepository historyRepository,
                            AuditService auditService) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.historyRepository = historyRepository;
        this.auditService = auditService;
    }

    @Override
    @Transactional
    public Order checkout(Order order) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findUserByUsername(username);
        order.setUser(user);
        order.setDate(LocalDateTime.now());
        order.setStatus(OrderStatus.AGUARDANDO_PAGAMENTO);
        order.setTrackingCode(null);
        double total = 0;
        for (OrderItem item : order.getItems()) {
            Product product = productRepository.findById(item.getProduct().getId()).orElseThrow();
            item.setPrice(product.getPrice());
            item.setOrder(order);
            total += item.getPrice() * item.getQuantity();
        }
        order.setTotalValue(total);
        Order saved = orderRepository.save(order);
        historyRepository.save(OrderStatusHistory.builder()
                .order(saved)
                .previousStatus(null)
                .newStatus(OrderStatus.AGUARDANDO_PAGAMENTO)
                .changedBy(username)
                .changedAt(LocalDateTime.now())
                .build());
        auditService.record("ORDER_CREATED", "ORDER", saved.getId(), username,
                "Pedido criado com status AGUARDANDO_PAGAMENTO", true);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Order> findAllFromCurrentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findUserByUsername(username);
        return orderRepository.findByUser(user);
    }
}
