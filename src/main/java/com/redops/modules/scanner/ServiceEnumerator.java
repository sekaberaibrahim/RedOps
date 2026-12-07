package com.redops.modules.scanner;

import com.redops.models.PortResult;
import com.redops.utils.BannerGrabber;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class ServiceEnumerator {
    public List<PortResult> enumerate(List<PortResult> openPorts) {
        if (openPorts == null || openPorts.isEmpty()) return List.of();

        ExecutorService pool = Executors.newFixedThreadPool(Math.min(10, openPorts.size()));
        List<PortResult> enriched = new ArrayList<>();

        for (PortResult result : openPorts) {
            pool.submit(() -> {
                String banner = BannerGrabber.grab(result.host(), result.port(), result.service());
                synchronized (enriched) {
                    enriched.add(banner.isEmpty() ? result : result.withBanner(banner));
                }
            });
        }

        pool.shutdown();
        try {
            if (!pool.awaitTermination(2, TimeUnit.MINUTES)) pool.shutdownNow();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            pool.shutdownNow();
        }

        enriched.sort(Comparator.comparingInt(PortResult::port));
        return List.copyOf(enriched);
    }
}
