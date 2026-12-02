package br.edu.utfpr.pb.pw44s.server.service;

import br.edu.utfpr.pb.pw44s.server.model.Order;
import br.edu.utfpr.pb.pw44s.server.model.OrderStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailNotificationService {
    private static final Logger log = LoggerFactory.getLogger(MailNotificationService.class);
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String fromAddress;

    public MailNotificationService(ObjectProvider<JavaMailSender> mailSenderProvider,
                                   @Value("${app.mail.from:no-reply@ecommerce.local}") String fromAddress) {
        this.mailSenderProvider = mailSenderProvider;
        this.fromAddress = fromAddress;
    }

    public String sendOrderStatusChanged(Order order, OrderStatus previousStatus) {
        if (order.getUser().getEmail() == null || order.getUser().getEmail().isBlank()) {
            return "SKIPPED_NO_EMAIL";
        }
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            return "FAILED_MAIL_SENDER_UNAVAILABLE";
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(order.getUser().getEmail());
            message.setSubject("Atualização do pedido #" + order.getId());
            message.setText("Olá, " + order.getUser().getDisplayName() + ".\n\n" +
                    "O status do pedido #" + order.getId() + " foi atualizado de " +
                    previousStatus.name() + " para " + order.getStatus().name() + ".\n" +
                    (order.getTrackingCode() == null ? "" : "Código de rastreio: " + order.getTrackingCode() + "\n") +
                    "\nEquipe de atendimento");
            mailSender.send(message);
            return "SENT";
        } catch (MailException exception) {
            log.error("Falha no envio de e-mail do pedido {}", order.getId(), exception);
            return "FAILED: " + exception.getMessage();
        }
    }
}
