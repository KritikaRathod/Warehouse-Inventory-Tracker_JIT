import java.util.Objects;

public class Product {
    private final String id;
    private String name;
    private int quantity;
    private int reorderThreshold;

    public Product(String id, String name, int quantity, int reorderThreshold) {
        if (id == null || id.isEmpty()) throw new IllegalArgumentException("Product id required");
        if (name == null) name = "";
        this.id = id;
        this.name = name;
        this.quantity = Math.max(0, quantity);
        this.reorderThreshold = Math.max(0, reorderThreshold);
    }

    public String getId() {
        return id;
    }

    public synchronized String getName() {
        return name;
    }

    public synchronized void setName(String name) {
        this.name = name;
    }

    public synchronized int getQuantity() {
        return quantity;
    }

    // package-private update methods (only Warehouse should call these)
    synchronized void increaseQuantity(int amount) {
        if (amount < 0) throw new IllegalArgumentException("amount must be >= 0");
        this.quantity += amount;
    }

    synchronized void decreaseQuantity(int amount) {
        if (amount < 0) throw new IllegalArgumentException("amount must be >= 0");
        if (amount > this.quantity) throw new IllegalArgumentException("insufficient quantity");
        this.quantity -= amount;
    }

    public synchronized int getReorderThreshold() {
        return reorderThreshold;
    }

    public synchronized void setReorderThreshold(int reorderThreshold) {
        this.reorderThreshold = Math.max(0, reorderThreshold);
    }

    @Override
    public String toString() {
        return String.format("Product{id='%s', name='%s', qty=%d, threshold=%d}", id, name, quantity, reorderThreshold);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        Product product = (Product) o;
        return id.equals(product.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
