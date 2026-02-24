package com.instamart.simulation;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalTime;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * INSTAMART PORUR CLUSTER - ADVANCED MONITORING
 * 1. Mugalivakkam: Starts with Arun, George, Devika. Adds Vimal, Chandru on stress.
 * 2. Virugampakkam: Starts with Fathima, Ganesh, Ram. Adds Siva, Vijay on stress.
 * 3. Manapakkam: Starts with Madhan, Eshwar, Srinath. Adds Ajay, Deepak on stress.
 * NEW: Individual "UNSERVICEABLE" alerts when the entire cluster is at Max Capacity.
 */

class Order {
    private final int id;
    public Order(int id) { this.id = id; }
    public int getId() { return id; }
}

class Worker {
    private final String name;
    private boolean loggedIn;
    private int ordersHandled = 0;
    private boolean isBusy = false;

    public Worker(String name, boolean loggedIn) {
        this.name = name;
        this.loggedIn = loggedIn;
    }

    public String getName() { return name; }
    public boolean isLoggedIn() { return loggedIn; }
    public void setLoggedIn(boolean loggedIn) { this.loggedIn = loggedIn; }
    public boolean isBusy() { return isBusy; }
    public void setBusy(boolean busy) { isBusy = busy; }
    public void incrementOrders() { ordersHandled++; }
    public int getOrdersHandled() { return ordersHandled; }
}

class Store {
    private final String name;
    private final int maxCapacity;
    private final int stressThreshold;
    private final List<Worker> workers = new CopyOnWriteArrayList<>();
    private final Queue<Order> backlog = new ConcurrentLinkedQueue<>();
    private int totalReceivedToday = 0;
    private boolean promptActive = false;

    // UI Components
    private JPanel card;
    private JLabel countLabel;
    private JProgressBar progressBar;
    private JTextArea workerStats;
    private JLabel statusLabel;
    private JLabel totalLabel;

    private final Color DEFAULT_BG = new Color(30, 30, 35);
    private final Color STRESS_RED = new Color(180, 0, 0);

    public Store(String name, int stress, int max, Color themeColor) {
        this.name = name;
        this.stressThreshold = stress;
        this.maxCapacity = max;
        initializeUI(themeColor);
    }

    public void addWorker(Worker w) { workers.add(w); }

    private void initializeUI(Color theme) {
        card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(DEFAULT_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(60, 60, 65), 1),
                new EmptyBorder(20, 20, 20, 20)
        ));

        JLabel nameLabel = new JLabel(name.toUpperCase());
        nameLabel.setForeground(Color.WHITE);
        nameLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        countLabel = new JLabel("0");
        countLabel.setForeground(theme);
        countLabel.setFont(new Font("SansSerif", Font.BOLD, 54));
        countLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        progressBar = new JProgressBar(0, maxCapacity);
        progressBar.setForeground(theme);
        progressBar.setBackground(new Color(20, 20, 25));
        progressBar.setBorderPainted(false);
        progressBar.setMaximumSize(new Dimension(200, 10));

        statusLabel = new JLabel("HEALTHY");
        statusLabel.setForeground(new Color(100, 255, 100));
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        totalLabel = new JLabel("Total orders: 0");
        totalLabel.setForeground(Color.LIGHT_GRAY);
        totalLabel.setFont(new Font("SansSerif", Font.ITALIC, 14));
        totalLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        workerStats = new JTextArea(8, 15);
        workerStats.setEditable(false);
        workerStats.setBackground(DEFAULT_BG);
        workerStats.setForeground(new Color(200, 200, 200));
        workerStats.setFont(new Font("Monospaced", Font.PLAIN, 11));

        card.add(nameLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(countLabel);
        card.add(Box.createVerticalStrut(5));
        card.add(progressBar);
        card.add(Box.createVerticalStrut(10));
        card.add(statusLabel);
        card.add(Box.createVerticalStrut(5));
        card.add(totalLabel);
        card.add(Box.createVerticalStrut(20));
        card.add(new JLabel("Worker Statistics:"));
        card.add(Box.createVerticalStrut(5));
        card.add(new JScrollPane(workerStats));
    }

    public void updateUI() {
        SwingUtilities.invokeLater(() -> {
            int currentSize = backlog.size();
            countLabel.setText(String.valueOf(currentSize));
            progressBar.setValue(currentSize);
            totalLabel.setText("Processed Today: " + totalReceivedToday);

            if (currentSize >= maxCapacity) {
                statusLabel.setText("UNSERVICEABLE");
                statusLabel.setForeground(Color.YELLOW);
                card.setBackground(STRESS_RED);
            } else if (currentSize >= stressThreshold) {
                card.setBackground(STRESS_RED);
                workerStats.setBackground(STRESS_RED);
                statusLabel.setText("STRESSED - REROUTING");
                statusLabel.setForeground(Color.WHITE);
                countLabel.setForeground(Color.WHITE);

                long standbyCount = workers.stream().filter(w -> !w.isLoggedIn()).count();
                if (standbyCount > 0 && !promptActive) {
                    promptActive = true;
                    handleEmergencyActivation();
                }
            } else {
                card.setBackground(DEFAULT_BG);
                workerStats.setBackground(DEFAULT_BG);
                statusLabel.setText("HEALTHY");
                statusLabel.setForeground(new Color(100, 255, 100));
                countLabel.setForeground(new Color(255, 150, 50));

                if (currentSize < stressThreshold / 2) {
                    promptActive = false;
                }
            }

            StringBuilder sb = new StringBuilder();
            for (Worker w : workers) {
                String state = w.isLoggedIn() ? (w.isBusy() ? "[BUSY]" : "[IDLE]") : "[STANDBY]";
                sb.append(String.format("%-10s %-8s : %d\n", w.getName(), state, w.getOrdersHandled()));
            }
            workerStats.setText(sb.toString());
        });
    }

    private void handleEmergencyActivation() {
        new Thread(() -> {
            int response = JOptionPane.showConfirmDialog(null,
                    "Store " + name + " is highly stressed!\nAssign additional workers?",
                    "RESOURCE ASSIGNMENT", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

            if (response == JOptionPane.YES_OPTION) {
                for (Worker w : workers) {
                    if (!w.isLoggedIn()) {
                        w.setLoggedIn(true);
                    }
                }
                updateUI();
            }
        }).start();
    }

    public void acceptOrder(Order order) {
        backlog.add(order);
        updateUI();
    }

    public void processOrders(ScheduledExecutorService executor) {
        executor.scheduleAtFixedRate(() -> {
            if (!backlog.isEmpty()) {
                for (Worker w : workers) {
                    if (w.isLoggedIn() && !w.isBusy()) {
                        Order order = backlog.poll();
                        if (order != null) {
                            w.setBusy(true);
                            updateUI();
                            executor.schedule(() -> {
                                w.incrementOrders();
                                totalReceivedToday++;
                                w.setBusy(false);
                                updateUI();
                            }, 4000, TimeUnit.MILLISECONDS);
                        }
                        break;
                    }
                }
            }
        }, 0, 300, TimeUnit.MILLISECONDS);
    }

    public JPanel getPanel() { return card; }
    public String getName() { return name; }
    public int getBacklogSize() { return backlog.size(); }
    public boolean isStressed() { return backlog.size() >= stressThreshold; }
    public boolean isAtFullCapacity() { return backlog.size() >= maxCapacity; }
}

public class InstamartSystem extends JFrame {
    private final JTextArea logArea;
    private final List<Store> cluster = new ArrayList<>();
    private final ScheduledExecutorService executor = Executors.newScheduledThreadPool(20);
    private final AtomicInteger idGen = new AtomicInteger(10000);
    private boolean globalUnserviceableAlertShown = false;

    public InstamartSystem() {
        setTitle("Instamart Mesh Load Balancer - Porur Cluster Logic");
        setSize(1100, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        getContentPane().setBackground(new Color(20, 20, 25));
        setLayout(new BorderLayout(10, 10));

        Store mugalivakkam = createMugalivakkam();
        Store virugampakkam = createVirugampakkam();
        Store manapakkam = createManapakkam();

        cluster.addAll(Arrays.asList(mugalivakkam, virugampakkam, manapakkam));

        JPanel dashboard = new JPanel(new GridLayout(1, 3, 15, 0));
        dashboard.setBackground(new Color(20, 20, 25));
        dashboard.setBorder(new EmptyBorder(20, 20, 20, 20));
        for (Store s : cluster) dashboard.add(s.getPanel());
        add(dashboard, BorderLayout.CENTER);

        logArea = new JTextArea(8, 50);
        logArea.setEditable(false);
        logArea.setBackground(Color.BLACK);
        logArea.setForeground(new Color(0, 255, 0));
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Color.DARK_GRAY), "Live Routing Logs", 0, 0, null, Color.WHITE));
        add(scroll, BorderLayout.SOUTH);

        cluster.forEach(s -> s.processOrders(executor));
        startSimulation();

        setLocationRelativeTo(null);
        setVisible(true);
    }

    private Store createMugalivakkam() {
        Store store = new Store("Mugalivakkam", 8, 15, new Color(255, 150, 50));
        store.addWorker(new Worker("Arun", true));
        store.addWorker(new Worker("George", true));
        store.addWorker(new Worker("Devika", true));
        store.addWorker(new Worker("Vimal", false));
        store.addWorker(new Worker("Chandru", false));
        return store;
    }

    private Store createVirugampakkam() {
        Store store = new Store("Virugampakkam", 6, 12, new Color(200, 100, 255));
        store.addWorker(new Worker("Fathima", true));
        store.addWorker(new Worker("Ganesh", true));
        store.addWorker(new Worker("Ram", true));
        store.addWorker(new Worker("Siva", false));
        store.addWorker(new Worker("Vijay", false));
        return store;
    }

    private Store createManapakkam() {
        Store store = new Store("Manapakkam", 6, 12, new Color(50, 200, 255));
        store.addWorker(new Worker("Madhan", true));
        store.addWorker(new Worker("Eshwar", true));
        store.addWorker(new Worker("Srinath", true));
        store.addWorker(new Worker("Ajay", false));
        store.addWorker(new Worker("Deepak", false));
        return store;
    }

    private void log(String msg) {
        SwingUtilities.invokeLater(() -> {
            logArea.append("[" + LocalTime.now().toString().substring(0, 8) + "] " + msg + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    private void routeOrder(Order order, Store target) {
        if (!target.isStressed()) {
            target.acceptOrder(order);
            log("Order #" + order.getId() + " -> " + target.getName());
        } else {
            Store best = cluster.stream()
                    .filter(s -> !s.isAtFullCapacity())
                    .min(Comparator.comparingInt(Store::getBacklogSize))
                    .orElse(null);

            if (best != null && best != target) {
                best.acceptOrder(order);
                log("REROUTE #" + order.getId() + ": " + target.getName() + " [STRESSED] -> Sent to " + best.getName());
            } else if (!target.isAtFullCapacity()) {
                target.acceptOrder(order);
                log("WARNING #" + order.getId() + ": Forced to " + target.getName());
            } else {
                log("CRITICAL: Order #" + order.getId() + " REJECTED - Cluster Saturated!");
                checkClusterWideFailure();
            }
        }
    }

    private void checkClusterWideFailure() {
        boolean allFull = cluster.stream().allMatch(Store::isAtFullCapacity);
        if (allFull && !globalUnserviceableAlertShown) {
            globalUnserviceableAlertShown = true;
            new Thread(() -> {
                for (Store s : cluster) {
                    JOptionPane.showMessageDialog(null,
                            "Store " + s.getName() + " is now UNSERVICEABLE.\nAll stores are at max capacity!",
                            "CRITICAL FAILURE", JOptionPane.ERROR_MESSAGE);
                }
            }).start();
        } else if (!allFull) {
            globalUnserviceableAlertShown = false;
        }
    }

    private void startSimulation() {
        executor.scheduleAtFixedRate(() -> {
            Order order = new Order(idGen.incrementAndGet());
            Store target = Math.random() < 0.7 ? cluster.get(0) :
                    (Math.random() < 0.5 ? cluster.get(1) : cluster.get(2));
            routeOrder(order, target);
        }, 0, 300, TimeUnit.MILLISECONDS);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        new InstamartSystem();
    }
}