package br.edu.utfpr.pb.pw44s.server;

import br.edu.utfpr.pb.pw44s.server.dto.OrderStatusUpdateDTO;
import br.edu.utfpr.pb.pw44s.server.model.Order;
import br.edu.utfpr.pb.pw44s.server.model.OrderStatus;
import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.repository.OrderAttachmentRepository;
import br.edu.utfpr.pb.pw44s.server.repository.OrderRepository;
import br.edu.utfpr.pb.pw44s.server.repository.OrderStatusHistoryRepository;
import br.edu.utfpr.pb.pw44s.server.service.AdminOrderService;
import br.edu.utfpr.pb.pw44s.server.service.AuditService;
import br.edu.utfpr.pb.pw44s.server.service.MailNotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminOrderServiceTest {

    @Test
    void shouldRejectTransitionFromDeliveredOrder() {
        OrderRepository orders = mock(OrderRepository.class);
        OrderStatusHistoryRepository history = mock(OrderStatusHistoryRepository.class);
        OrderAttachmentRepository attachments = mock(OrderAttachmentRepository.class);
        MailNotificationService mail = mock(MailNotificationService.class);
        AuditService audit = mock(AuditService.class);
        AdminOrderService service = new AdminOrderService(orders, history, attachments, mail, audit);

        Order order = new Order();
        order.setId(10L);
        order.setStatus(OrderStatus.ENTREGUE);
        when(orders.findById(10L)).thenReturn(Optional.of(order));
        OrderStatusUpdateDTO request = new OrderStatusUpdateDTO();
        request.setStatus(OrderStatus.CANCELADO);

        assertThrows(ResponseStatusException.class, () -> service.updateStatus(10L, request, "operador"));
        verify(orders, never()).save(any(Order.class));
    }

    @Test
    void shouldRequirePdfInvoiceBeforeShipping() {
        OrderRepository orders = mock(OrderRepository.class);
        OrderStatusHistoryRepository history = mock(OrderStatusHistoryRepository.class);
        OrderAttachmentRepository attachments = mock(OrderAttachmentRepository.class);
        MailNotificationService mail = mock(MailNotificationService.class);
        AuditService audit = mock(AuditService.class);
        AdminOrderService service = new AdminOrderService(orders, history, attachments, mail, audit);

        Order order = new Order();
        order.setId(11L);
        order.setStatus(OrderStatus.EM_SEPARACAO);
        when(orders.findById(11L)).thenReturn(Optional.of(order));
        when(attachments.existsByOrderIdAndTypeAndContentType(11L,
                br.edu.utfpr.pb.pw44s.server.model.AttachmentType.NOTA_FISCAL, "application/pdf"))
                .thenReturn(false);
        OrderStatusUpdateDTO request = new OrderStatusUpdateDTO();
        request.setStatus(OrderStatus.EM_TRANSPORTE);

        assertThrows(ResponseStatusException.class, () -> service.updateStatus(11L, request, "operador"));
        verify(orders, never()).save(any(Order.class));
    }

    @Test
    void newUserMustStartDisabledAndWithoutRole() {
        User user = new User();
        assertFalse(user.isEnabled());
        assertNull(user.getRole());
        assertTrue(user.getAuthorities().isEmpty());
    }
}
