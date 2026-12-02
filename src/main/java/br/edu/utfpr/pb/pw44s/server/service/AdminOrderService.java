package br.edu.utfpr.pb.pw44s.server.service;

import br.edu.utfpr.pb.pw44s.server.dto.*;
import br.edu.utfpr.pb.pw44s.server.model.*;
import br.edu.utfpr.pb.pw44s.server.repository.OrderAttachmentRepository;
import br.edu.utfpr.pb.pw44s.server.repository.OrderRepository;
import br.edu.utfpr.pb.pw44s.server.repository.OrderStatusHistoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AdminOrderService {
    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
            OrderStatus.AGUARDANDO_PAGAMENTO, Set.of(OrderStatus.PAGO, OrderStatus.CANCELADO),
            OrderStatus.PAGO, Set.of(OrderStatus.EM_SEPARACAO, OrderStatus.CANCELADO),
            OrderStatus.EM_SEPARACAO, Set.of(OrderStatus.EM_TRANSPORTE, OrderStatus.CANCELADO),
            OrderStatus.EM_TRANSPORTE, Set.of(OrderStatus.ENTREGUE, OrderStatus.CANCELADO),
            OrderStatus.ENTREGUE, Set.of(),
            OrderStatus.CANCELADO, Set.of()
    );

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final OrderAttachmentRepository attachmentRepository;
    private final MailNotificationService mailNotificationService;
    private final AuditService auditService;

    public AdminOrderService(
            OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            OrderAttachmentRepository attachmentRepository,
            MailNotificationService mailNotificationService,
            AuditService auditService
    ) {
        this.orderRepository = orderRepository;
        this.historyRepository = historyRepository;
        this.attachmentRepository = attachmentRepository;
        this.mailNotificationService = mailNotificationService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<AdminOrderSummaryDTO> list(OrderStatus status, String customer, LocalDateTime fromDate, LocalDateTime toDate, Pageable pageable) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O período inicial deve ser anterior ao período final.");
        }
        String normalizedCustomer = customer == null || customer.isBlank() ? "" : customer.trim();
        LocalDateTime effectiveFrom = fromDate == null ? LocalDateTime.of(1, 1, 1, 0, 0) : fromDate;
        LocalDateTime effectiveTo = toDate == null ? LocalDateTime.of(9999, 12, 31, 23, 59, 59) : toDate;
        return orderRepository.searchAdminOrders(status, normalizedCustomer, effectiveFrom, effectiveTo, pageable)
                .map(AdminOrderSummaryDTO::from);
    }

    @Transactional(readOnly = true)
    public AdminOrderDetailDTO detail(Long id) {
        Order order = findOrder(id);
        List<OrderAttachmentDTO> attachments = attachmentRepository.findByOrderIdOrderByUploadedAtDesc(id)
                .stream().map(OrderAttachmentDTO::from).toList();
        List<OrderHistoryDTO> history = historyRepository.findByOrderIdOrderByChangedAtDesc(id)
                .stream().map(OrderHistoryDTO::from).toList();
        return AdminOrderDetailDTO.from(order, attachments, history);
    }

    @Transactional
    public AdminOrderDetailDTO updateStatus(Long id, OrderStatusUpdateDTO request, String username) {
        Order order = findOrder(id);
        OrderStatus previousStatus = order.getStatus();
        OrderStatus nextStatus = request.getStatus();
        if (previousStatus == nextStatus) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O pedido já está nesse status.");
        }
        if (!TRANSITIONS.get(previousStatus).contains(nextStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transição de " + previousStatus + " para " + nextStatus + " não permitida.");
        }
        if (nextStatus == OrderStatus.EM_TRANSPORTE &&
                !attachmentRepository.existsByOrderIdAndTypeAndContentType(id, AttachmentType.NOTA_FISCAL, "application/pdf")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Anexe a nota fiscal em PDF antes de enviar o pedido para transporte.");
        }

        order.setStatus(nextStatus);
        if (request.getTrackingCode() != null && !request.getTrackingCode().isBlank()) {
            order.setTrackingCode(request.getTrackingCode().trim());
        }
        orderRepository.save(order);
        historyRepository.save(OrderStatusHistory.builder()
                .order(order)
                .previousStatus(previousStatus)
                .newStatus(nextStatus)
                .changedBy(username)
                .changedAt(LocalDateTime.now())
                .build());
        auditService.record("ORDER_STATUS_UPDATED", "ORDER", id, username, "Status: " + previousStatus + " -> " + nextStatus, true);
        String emailResult = mailNotificationService.sendOrderStatusChanged(order, previousStatus);
        auditService.record("ORDER_STATUS_EMAIL", "ORDER", id, username, emailResult, emailResult.equals("SENT"));
        return detail(id);
    }

    private Order findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado."));
    }
}
