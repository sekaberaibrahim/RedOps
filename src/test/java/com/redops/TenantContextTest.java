package com.redops;

import com.redops.platform.tenant.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TenantContextTest {
    @AfterEach
    void clearTenant() { TenantContext.clear(); }

    @Test
    void storesTenantForRequestThread() {
        UUID tenant = UUID.randomUUID();
        TenantContext.set(tenant);
        assertEquals(tenant, TenantContext.get());
    }
}
