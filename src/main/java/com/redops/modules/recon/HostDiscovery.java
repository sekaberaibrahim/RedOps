package com.redops.modules.recon;

import java.io.IOException;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class HostDiscovery {
    public List<String> discoverRange(String cidrBase, int timeoutMs) {
        if (!cidrBase.matches("\\d{1,3}(\\.\\d{1,3}){2,3}")) {
            throw new IllegalArgumentException("Provide a prefix such as 192.168.1");
        }

        List<String> alive = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(64);
        for (int index = 1; index <= 254; index++) {
            String host = cidrBase + "." + index;
            pool.submit(() -> {
                try {
                    InetAddress address = InetAddress.getByName(host);
                    if (address.isReachable(timeoutMs)) {
                        synchronized (alive) { alive.add(host); }
                    }
                } catch (IOException ignored) {}
            });
        }

        pool.shutdown();
        try {
            if (!pool.awaitTermination(2, TimeUnit.MINUTES)) pool.shutdownNow();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            pool.shutdownNow();
        }

        alive.sort(Comparator.naturalOrder());
        return List.copyOf(alive);
    }
}
