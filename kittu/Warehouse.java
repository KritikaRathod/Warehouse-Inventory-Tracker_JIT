import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe Warehouse class which implements an observer notification when product quantity drops below threshold.
 */
public class Warehouse {
    private final String name;
    private final Map<String, Product> products = new ConcurrentHashMap<>();
    private final List<StockObserver> observers = Collections.synchronizedList(new ArrayList<>());
    private final Path persistenceFile; // file path for persistence (CSV)

    public Warehouse(String name, String persistenceFilePath) {
        this.name = name;
        this.persistenceFile = persistenceFilePath != null ? Paths.get(persistenceFilePath) : null;
        if (this.persistenceFile != null) {
            try {
                if (!Files.exists(this.persistenceFile)) Files.createFile(this.persistenceFile);
                loadFromFile(); // load initial state
            } catch (IOException e) {
                System.err.println("Warning: unable to create/load persistence file: " + e.getMessage());
            }
        }
    }

    public String getName() {
        return name;
    }

    // Observer management
    public void registerObserver(StockObserver o) {
        if (o == null) return;
        observers.add(o);
    }

    public void unregisterObserver(StockObserver o) {
        observers.remove(o);
    }

    private void notifyLowStock(Product product) {
        // copy to avoid ConcurrentModificationException
        List<StockObserver> snapshot;
        synchronized (observers) {
            snapshot = new ArrayList<>(observers);
        }
        for (StockObserver o : snapshot) {
            try {
                o.onLowStock(product, this);
            } catch (Exception e) {
                System.err.println("Observer threw exception: " + e.getMessage());
            }
        }
    }

    // Product operations — all operations are through methods
    public void addProduct(String id, String name, int initialQty, int reorderThreshold) throws InventoryException {
        if (id == null || id.isEmpty()) throw new InventoryException("Product id required");
        if (products.containsKey(id)) throw new InventoryException("Product with id already exists: " + id);
        Product p = new Product(id, name, initialQty, reorderThreshold);
        products.put(id, p);
        persistSafe();
    }

    public Product getProduct(String id) throws InventoryException {
        Product p = products.get(id);
        if (p == null) throw new InventoryException("Invalid product id: " + id);
        return p;
    }

    public void receiveShipment(String id, int amount) throws InventoryException {
        if (amount < 0) throw new InventoryException("amount must be >= 0");
        Product p = getProduct(id);
        synchronized (p) {
            p.increaseQuantity(amount);
            // no alert on increase (unless you want to notify on reaching above threshold)
        }
        persistSafe();
    }

    public void fulfillOrder(String id, int amount) throws InventoryException {
        if (amount < 0) throw new InventoryException("amount must be >= 0");
        Product p = getProduct(id);
        boolean shouldAlert = false;
        synchronized (p) {
            int before = p.getQuantity();
            if (amount > before) throw new InventoryException("Insufficient stock for product: " + id);
            p.decreaseQuantity(amount);
            int after = p.getQuantity();
            if (after < p.getReorderThreshold()) shouldAlert = true;
        }
        persistSafe();

        if (shouldAlert) {
            notifyLowStock(p);
        }
    }

    public List<Product> listProducts() {
        return new ArrayList<>(products.values());
    }

    // Persistence: simple CSV (id,name,quantity,threshold)
    public synchronized void saveToFile() throws IOException {
        if (persistenceFile == null) return;
        try (BufferedWriter writer = Files.newBufferedWriter(persistenceFile)) {
            for (Product p : products.values()) {
                // escape commas naive way by replacing with \,
                String safeName = p.getName().replace(",", "\\,");
                writer.write(String.format("%s,%s,%d,%d%n", p.getId(), safeName, p.getQuantity(), p.getReorderThreshold()));
            }
        }
    }

    public synchronized void loadFromFile() throws IOException {
        if (persistenceFile == null) return;
        List<String> lines = Files.readAllLines(persistenceFile);
        for (String line : lines) {
            if (line.trim().isEmpty()) continue;
            // naive CSV parse with escaped commas
            // split first two commas; then parse quantity and threshold
            // handle escaped commas in name
            String[] parts = line.split(",", 4);
            if (parts.length < 4) continue;
            String id = parts[0];
            String rawName = parts[1];
            // if name ended with escape char, combine
            String name = rawName.replace("\\,", ",");
            int qty = Integer.parseInt(parts[2]);
            int threshold = Integer.parseInt(parts[3]);
            Product p = new Product(id, name, qty, threshold);
            products.put(id, p);
        }
    }

    // helper to persist swallowing exceptions so normal operations don't crash
    private void persistSafe() {
        if (persistenceFile == null) return;
        try {
            saveToFile();
        } catch (IOException e) {
            System.err.println("Warning: failed to persist warehouse '" + name + "': " + e.getMessage());
        }
    }

    @Override
    public String toString() {
        return "Warehouse{" + name + ", products=" + products.size() + "}";
    }
}
