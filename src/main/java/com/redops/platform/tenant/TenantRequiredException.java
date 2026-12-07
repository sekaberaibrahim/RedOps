package com.redops.platform.tenant;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class TenantRequiredException extends RuntimeException {
    public TenantRequiredException() {
        super("X-Tenant-ID is required");
    }
}
