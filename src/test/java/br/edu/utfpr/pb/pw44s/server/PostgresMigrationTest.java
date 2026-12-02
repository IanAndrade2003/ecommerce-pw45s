package br.edu.utfpr.pb.pw44s.server;

import br.edu.utfpr.pb.pw44s.server.dto.DashboardDTO;
import br.edu.utfpr.pb.pw44s.server.service.AdminOrderService;
import br.edu.utfpr.pb.pw44s.server.service.DashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("postgres-test")
class PostgresMigrationTest {

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private AdminOrderService adminOrderService;

    @Test
    void migrationsAndPostgresQueriesWork() {
        DashboardDTO dashboard = dashboardService.getDashboard();
        assertEquals(0, dashboard.getTotalOrders());
        assertEquals(12, dashboard.getMonthlySales().size());
        assertNotNull(adminOrderService.list(null, null, null, null, PageRequest.of(0, 10)));
    }
}
