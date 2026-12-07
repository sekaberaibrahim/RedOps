package com.redops;

import com.redops.audit.AuditService;
import com.redops.identity.UserController;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertThrows;

class UserControllerTest {
    @Test
    void rejectsProvisioningWithoutTenantContext() {
        JdbcTemplate jdbc = org.mockito.Mockito.mock(JdbcTemplate.class);
        AuditService audit = org.mockito.Mockito.mock(AuditService.class);
        UserController controller = new UserController(jdbc, new BCryptPasswordEncoder(), audit);

        assertThrows(com.redops.platform.tenant.TenantRequiredException.class,
                () -> controller.provision(new UserController.ProvisionRequest(
                        "analyst@example.com", "Analyst", "A-long-secure-password!")));
    }
}
