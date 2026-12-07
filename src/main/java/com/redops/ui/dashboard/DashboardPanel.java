package com.redops.ui.dashboard;

import com.redops.core.ScanController;
import com.redops.models.Finding;
import com.redops.models.PortResult;
import com.redops.modules.web.HttpSecurityChecker;
import com.redops.reports.ReportEngine;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class DashboardPanel extends JPanel {
    private final JTextField targetField = new JTextField("127.0.0.1");
    private final JTextField rangeField = new JTextField("1-1024");
    private final JSpinner timeoutSpinner = new JSpinner(new SpinnerNumberModel(800, 50, 10000, 50));
    private final JSpinner threadsSpinner = new JSpinner(new SpinnerNumberModel(200, 1, 1000, 10));
    private final JButton scanButton = new JButton("Scan Ports");
    private final JButton httpButton = new JButton("HTTP Header Audit");
    private final JButton reportButton = new JButton("Export HTML & JSON");
    private final JTextArea output = new JTextArea();
    private final DefaultTableModel portTableModel = new DefaultTableModel(
            new Object[]{"Port", "State", "Service", "Banner", "Latency ms"}, 0);
    private final List<PortResult> scannedPorts = new ArrayList<>();
    private final List<Finding> findings = new ArrayList<>();

    public DashboardPanel() {
        super(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        add(buildToolbar(), BorderLayout.NORTH);

        JTable table = new JTable(portTableModel);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);

        output.setEditable(false);
        output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(table), new JScrollPane(output));
        split.setResizeWeight(0.65);
        add(split, BorderLayout.CENTER);

        scanButton.addActionListener(event -> startScan());
        httpButton.addActionListener(event -> startHttpAudit());
        reportButton.addActionListener(event -> exportReport());
    }

    private JPanel buildToolbar() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0; c.gridy = 0; panel.add(new JLabel("Target"), c);
        c.gridx = 1; c.weightx = 1; panel.add(targetField, c);
        c.gridx = 2; c.weightx = 0; panel.add(new JLabel("Ports"), c);
        c.gridx = 3; c.weightx = 0.5; panel.add(rangeField, c);
        c.gridx = 4; panel.add(new JLabel("Timeout ms"), c);
        c.gridx = 5; panel.add(timeoutSpinner, c);
        c.gridx = 6; panel.add(new JLabel("Threads"), c);
        c.gridx = 7; panel.add(threadsSpinner, c);

        c.gridy = 1; c.gridx = 0; c.gridwidth = 2; panel.add(scanButton, c);
        c.gridx = 2; c.gridwidth = 2; panel.add(httpButton, c);
        c.gridx = 4; c.gridwidth = 4; panel.add(reportButton, c);
        return panel;
    }

    private void startScan() {
        String target = targetField.getText().trim();
        String range = rangeField.getText().trim();
        if (target.isEmpty() || range.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Target and port range are required.");
            return;
        }

        try {
            int dash = range.indexOf('-');
            int start = dash < 0 ? Integer.parseInt(range) : Integer.parseInt(range.substring(0, dash));
            int end = dash < 0 ? start : Integer.parseInt(range.substring(dash + 1));

            scanButton.setEnabled(false);
            portTableModel.setRowCount(0);
            scannedPorts.clear();
            output.setText("Scanning " + target + " on ports " + start + "-" + end + "...\n");

            ScanController controller = new ScanController(
                    (Integer) timeoutSpinner.getValue(), (Integer) threadsSpinner.getValue());

            SwingWorker<List<PortResult>, PortResult> worker = new SwingWorker<>() {
                @Override
                protected List<PortResult> doInBackground() {
                    return controller.scanWithBanners(target, start, end, this::publish);
                }

                @Override
                protected void process(List<PortResult> chunks) {
                    for (PortResult result : chunks) {
                        if (result.state() == PortResult.PortState.OPEN) {
                            portTableModel.addRow(new Object[]{result.port(), result.state(), result.service(),
                                    result.banner(), result.latencyMs()});
                        }
                    }
                }

                @Override
                protected void done() {
                    try {
                        scannedPorts.addAll(get());
                        output.append("Scan complete. Open ports: " + scannedPorts.size() + "\n");
                    } catch (Exception exception) {
                        output.append("Scan failed: " + exception.getMessage() + "\n");
                    } finally {
                        scanButton.setEnabled(true);
                    }
                }
            };
            worker.execute();
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, "Invalid port range: " + exception.getMessage());
        }
    }

    private void startHttpAudit() {
        String target = targetField.getText().trim();
        if (target.isEmpty()) return;
        httpButton.setEnabled(false);
        output.setText("Running passive HTTP header audit...\n");

        SwingWorker<List<Finding>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Finding> doInBackground() {
                return new HttpSecurityChecker().check(target);
            }

            @Override
            protected void done() {
                try {
                    List<Finding> results = get();
                    findings.addAll(results);
                    for (Finding finding : results) {
                        output.append("[" + finding.getSeverity().getLabel() + "] "
                                + finding.getTitle() + "\n");
                    }
                } catch (Exception exception) {
                    output.append("HTTP audit failed: " + exception.getMessage() + "\n");
                } finally {
                    httpButton.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private void exportReport() {
        String target = targetField.getText().trim();
        try {
            ReportEngine engine = new ReportEngine();
            Path html = engine.writeHtml(target, scannedPorts, findings);
            Path json = engine.writeJson(target, scannedPorts, findings);
            output.append("Reports written:\n" + html.toAbsolutePath() + "\n" + json.toAbsolutePath() + "\n");
        } catch (Exception exception) {
            JOptionPane.showMessageDialog(this, "Could not export report: " + exception.getMessage());
        }
    }
}
