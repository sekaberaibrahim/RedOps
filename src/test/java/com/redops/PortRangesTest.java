package com.redops;

import com.redops.utils.PortRanges;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PortRangesTest {
    @Test
    void parsesRangesAndDeduplicatesPorts() {
        assertEquals(List.of(22, 80, 443, 8080, 8081),
                PortRanges.parse("22,80,443,8080-8081"));
    }
}
