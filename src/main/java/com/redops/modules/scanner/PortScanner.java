package com.redops.modules.scanner;

import com.redops.config.AppConfig;
import com.redops.models.PortResult;
import com.redops.utils.ServiceMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class PortScanner {
    private static final Logger log = LoggerFactory.getLogger(PortScanner.class);
    private final int timeoutMs;
    private final int threadCount;

    public PortScanner() {
        this(AppConfig.get().defaultTimeoutMs(), AppConfig.get().defaultThreadCount());
    }

    public PortScanner(int timeoutMs, int threadCount) {
        if (timeoutMs < 50) throw new IllegalArgumentException("timeoutMs must be >= 50");
        if (threadCount < 1 || threadCount > 2000) throw new IllegalArgumentException("threadCount must be in [1, 2000]");
        this.timeoutMs = timeoutMs;
        this.threadCount = threadCount;
    }

    public List<PortResult> scan(String host, int startPort, int endPort, Consumer<PortResult> onResult) {
        validateRange(startPort, endPort);
        ConcurrentLinkedQueue<PortResult> openResults = new ConcurrentLinkedQueue<>();
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);

        log.info("Starting TCP scan: host={} ports={}-{} threads={} timeout={}ms",
                host, startPort, endPort, threadCount, timeoutMs);

        for (int port = startPort; port <= endPort; port++) {
            int candidate = port;
            pool.submit(() -> {
                PortResult result = probe(host, candidate);
                if (result.state() == PortResult.PortState.OPEN) openResults.add(result);
                if (onResult != null) {
                    try { onResult.accept(result); }
                    catch (RuntimeException exception) { log.warn("Result callback failed: {}", exception.getMessage()); }
                }
            });
        }

        pool.shutdown();
        try {
            if (!pool.awaitTermination(10, TimeUnit.MINUTES)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            pool.shutdownNow();
        }

        List<PortResult> results = new ArrayList<>(openResults);
        results.sort((left, right) -> Integer.compare(left.port(), right.port()));
        log.info("Scan complete: {} open port(s)", results.size());
        return Collections.unmodifiableList(results);
    }

    public List<PortResult> scan(String host, int startPort, int endPort) {
        return scan(host, startPort, endPort, null);
    }

    private PortResult probe(String host, int port) {
        long start = System.nanoTime();
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            long latency = (System.nanoTime() - start) / 1_000_000;
            return new PortResult(host, port, PortResult.PortState.OPEN,
                    ServiceMap.lookup(port), null, latency, Instant.now());
        } catch (java.net.SocketTimeoutException exception) {
            return new PortResult(host, port, PortResult.PortState.FILTERED,
                    ServiceMap.lookup(port), null, timeoutMs, Instant.now());
        } catch (java.net.ConnectException exception) {
            return new PortResult(host, port, PortResult.PortState.CLOSED,
                    ServiceMap.lookup(port), null, elapsedMs(start), Instant.now());
        } catch (IOException exception) {
            return new PortResult(host, port, PortResult.PortState.ERROR,
                    ServiceMap.lookup(port), null, elapsedMs(start), Instant.now());
        }
    }

    private long elapsedMs(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }

    private static void validateRange(int start, int end) {
        if (start < 1 || end > 65535 || start > end) {
            throw new IllegalArgumentException("Invalid port range: " + start + "-" + end);
        }
    }
}
