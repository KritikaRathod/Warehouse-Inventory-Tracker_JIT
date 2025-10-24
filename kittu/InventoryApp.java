import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

/**
 * Demo application showing example workflow + multithreaded updates.
 */
public class InventoryApp {
    public static void main(String[] args) throws Exception {
        WarehouseManager manager = new WarehouseManager();

        // Create 2 warehouses (demonstrates multiple warehouses and persistence files)
        Warehouse wh1 = manager.createWarehouse("MainWarehouse", "main_warehouse_inventory.csv");
        Warehouse wh2 = manager.createWarehouse("OverflowWarehouse", "overflow_warehouse_inventory.csv");

        // Register an alert service to both warehouses
        AlertService consoleAlert = new AlertService("ConsoleNotifier");
        wh1.registerObserver(consoleAlert);
        wh2.registerObserver(consoleAlert);

        // Example workflow from problem statement:
        // 1) Add new product "Laptop" with threshold 5
        String laptopId = "P-LAP-001";
        try {
            wh1.addProduct(laptopId, "Laptop", 0, 5);
            System.out.println("Added product Laptop.");
        } catch (InventoryException e) {
            // If already exists (due to persistence), ignore
            System.out.println("Could not add product: " + e.getMessage());
        }

        // 2) Receive shipment of 10 units (total = 10)
        wh1.receiveShipment(laptopId, 10);
        System.out.println("Received shipment of 10 Laptops.");

        // 3) Fulfill 6 orders (remaining = 4) -> should trigger alert
        wh1.fulfillOrder(laptopId, 6);
        System.out.println("Fulfilled 6 Laptop orders.");

        // Show current product state
        Product p = wh1.getProduct(laptopId);
        System.out.println("After operations: " + p);

        // Demonstrate error handling: fulfilling more than available
        try {
            wh1.fulfillOrder(laptopId, 10);
        } catch (InventoryException e) {
            System.out.println("Expected error: " + e.getMessage());
        }

        // Demo multithreading: simultaneous shipments and orders on different products
        // Add another product
        String phoneId = "P-PHN-001";
        try {
            wh1.addProduct(phoneId, "Smartphone", 20, 3);
        } catch (InventoryException ignore) {}

        ExecutorService exec = Executors.newFixedThreadPool(6);
        CountDownLatch latch = new CountDownLatch(10);

        // 5 tasks will attempt to fulfill orders of smartphones (3 each)
        for (int i = 0; i < 5; i++) {
            exec.submit(() -> {
                try {
                    wh1.fulfillOrder(phoneId, 3);
                    System.out.println("[thread] Fulfilled 3 smartphones");
                } catch (Exception e) {
                    System.out.println("[thread] Could not fulfill smartphone order: " + e.getMessage());
                } finally {
                    latch.countDown();
                }
            });
        }

        // 5 tasks will receive shipments of smartphones (2 each)
        for (int i = 0; i < 5; i++) {
            exec.submit(() -> {
                try {
                    wh1.receiveShipment(phoneId, 2);
                    System.out.println("[thread] Received shipment of 2 smartphones");
                } catch (Exception e) {
                    System.out.println("[thread] Shipment error: " + e.getMessage());
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        exec.shutdown();

        System.out.println("Final phone product state: " + wh1.getProduct(phoneId));

        // Show listing of products in warehouse
        List<Product> list = wh1.listProducts();
        System.out.println("Products in " + wh1.getName() + ":");
        for (Product prod : list) {
            System.out.println(" - " + prod);
        }

        // Persisted automatically on each operation; program exit
        System.out.println("Done. Inventory persisted to CSV files.");
    }
}
