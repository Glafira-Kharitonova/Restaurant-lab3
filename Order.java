package lab3;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Заказ в ресторане.
 */
class Order {
    private static final AtomicInteger ID_GENERATOR = new AtomicInteger(1);

    private final int id;
    private final String dishName;
    private final int preparationTime;
    private final Customer customer;
    private Waiter assignedWaiter;
    private OrderStatus status;
    private final long creationTime;
    private final CompletableFuture<Order> readyFuture;

    public enum OrderStatus {
        CREATED, PLACED, COOKING, READY, DELIVERED
    }

    public Order(String dishName, int preparationTime, Customer customer) {
        this.id = ID_GENERATOR.getAndIncrement();
        this.dishName = dishName;
        this.preparationTime = preparationTime;
        this.customer = customer;
        this.status = OrderStatus.CREATED;
        this.creationTime = System.currentTimeMillis();
        this.readyFuture = new CompletableFuture<>();
    }

    public int getId() {
        return id;
    }

    public String getDishName() {
        return dishName;
    }

    public int getPreparationTime() {
        return preparationTime;
    }

    public Customer getCustomer() {
        return customer;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public void setAssignedWaiter(Waiter waiter) {
        this.assignedWaiter = waiter;
    }

    public long getCreationTime() {
        return creationTime;
    }

    public CompletableFuture<Order> getReadyFuture() {
        return readyFuture;
    }

    public void markReady() {
        this.status = OrderStatus.READY;
        readyFuture.complete(this);
    }

    @Override
    public String toString() {
        return String.format("Заказ #%d: %s (%s)", id, dishName, status);
    }
}
