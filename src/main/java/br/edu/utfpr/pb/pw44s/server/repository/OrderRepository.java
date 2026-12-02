package br.edu.utfpr.pb.pw44s.server.repository;

import br.edu.utfpr.pb.pw44s.server.model.Order;
import br.edu.utfpr.pb.pw44s.server.model.OrderStatus;
import br.edu.utfpr.pb.pw44s.server.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @EntityGraph(attributePaths = {"items", "items.product"})
    List<Order> findByUser(User user);
    long countByStatus(OrderStatus status);

    @Query("""
        select o from Order o
        where (:status is null or o.status = :status)
          and (:customer = ''
               or lower(o.user.displayName) like lower(concat('%', :customer, '%'))
               or lower(o.user.username) like lower(concat('%', :customer, '%'))
               or lower(o.user.email) like lower(concat('%', :customer, '%')))
          and o.date >= :fromDate
          and o.date <= :toDate
        """)
    Page<Order> searchAdminOrders(
            @Param("status") OrderStatus status,
            @Param("customer") String customer,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            Pageable pageable
    );

    @Query(value = """
        select to_char(date_trunc('month', date), 'YYYY-MM') as month,
               coalesce(sum(total_value), 0) as total
        from tb_order
        where date >= :fromDate
          and status in ('PAGO', 'EM_SEPARACAO', 'EM_TRANSPORTE', 'ENTREGUE')
        group by date_trunc('month', date)
        order by date_trunc('month', date)
        """, nativeQuery = true)
    List<MonthlySalesProjection> findMonthlySales(@Param("fromDate") LocalDateTime fromDate);

    interface MonthlySalesProjection {
        String getMonth();
        Double getTotal();
    }
}
