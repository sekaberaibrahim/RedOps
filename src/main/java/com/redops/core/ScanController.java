package com.redops.core;

import com.redops.models.PortResult;
import com.redops.modules.scanner.PortScanner;
import com.redops.modules.scanner.ServiceEnumerator;

import java.util.List;
import java.util.function.Consumer;

public class ScanController {
    private final PortScanner scanner;
    private final ServiceEnumerator enumerator;

    public ScanController(int timeoutMs, int threads) {
        scanner = new PortScanner(timeoutMs, threads);
        enumerator = new ServiceEnumerator();
    }

    public List<PortResult> scanWithBanners(String host, int startPort, int endPort,
                                            Consumer<PortResult> progress) {
        List<PortResult> openPorts = scanner.scan(host, startPort, endPort, progress);
        return enumerator.enumerate(openPorts);
    }
}
