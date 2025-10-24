public class AlertService implements StockObserver {
    private final String name;

    public AlertService(String name) {
        this.name = name;
    }

    @Override
    public void onLowStock(Product product, Warehouse warehouse) {
        // Simple alert: print to console. In real app, could email, send webhook, etc.
        System.out.printf("[ALERT - %s] Low stock for '%s' in warehouse '%s' — only %d left! (threshold=%d)%n",
                name, product.getName(), warehouse.getName(), product.getQuantity(), product.getReorderThreshold());
    }

    @Override
    public String toString() {
        return "AlertService{" + name + "}";
    }
}
