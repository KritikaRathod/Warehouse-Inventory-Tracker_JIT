public interface StockObserver {
    /**
     * Called when a product's stock is updated and meets the observer's criteria.
     * Implementation should be non-blocking or manage its own threads.
     */
    void onLowStock(Product product, Warehouse warehouse);
}
