package com.redops;

import com.formdev.flatlaf.FlatDarkLaf;
import com.redops.config.AppConfig;
import com.redops.core.ScanController;
import com.redops.models.PortResult;
import com.redops.ui.MainFrame;

import javax.swing.*;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        if (args.length == 0) {
            launchGui();
            return;
        }

        if (args.length < 2) {
            System.out.println("Usage: java -jar redops.jar <host> <startPort-endPort> [timeoutMs] [threads]");
            return;
        }

        String host = args[0];
        String[] range = args[1].split("-", 2);
        int start = Integer.parseInt(range[0]);
        int end = range.length == 2 ? Integer.parseInt(range[1]) : start;
        int timeout = args.length >= 3 ? Integer.parseInt(args[2]) : AppConfig.get().defaultTimeoutMs();
        int threads = args.length >= 4 ? Integer.parseInt(args[3]) : AppConfig.get().defaultThreadCount();

        ScanController controller = new ScanController(timeout, threads);
        List<PortResult> openPorts = controller.scanWithBanners(host, start, end, result -> {
            if (result.state() == PortResult.PortState.OPEN) {
                System.out.printf("OPEN %d/%s%n", result.port(), result.service());
            }
        });

        System.out.println("Open ports: " + openPorts.size());
        for (PortResult port : openPorts) {
            System.out.printf("%d/%s banner=%s latency=%dms%n",
                    port.port(), port.service(),
                    port.banner() == null ? "" : port.banner(), port.latencyMs());
        }
    }

    private static void launchGui() {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(new FlatDarkLaf());
            } catch (Exception exception) {
                System.err.println("Could not load FlatLaf: " + exception.getMessage());
            }
            new MainFrame();
        });
    }
}
