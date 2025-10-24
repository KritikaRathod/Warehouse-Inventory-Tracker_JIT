import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manage multiple warehouses (bonus requirement).
 */
public class WarehouseManager {
    private final Map<String, Warehouse> warehouses = new ConcurrentHashMap<>();

    public Warehouse createWarehouse(String name, String persistenceFilePath) {
        Warehouse w = new Warehouse(name, persistenceFilePath);
        warehouses.put(name, w);
        return w;
    }

    public Warehouse getWarehouse(String name) {
        return warehouses.get(name);
    }

    public Collection<Warehouse> listWarehouses() {
        return warehouses.values();
    }
}
