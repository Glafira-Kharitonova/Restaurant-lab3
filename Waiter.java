package lab3;

import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Официант, принимает и доставляет заказы.
 */
class Waiter implements Runnable {
    private static final AtomicInteger ID_GENERATOR = new AtomicInteger(1);

    private final int id;
    private final String name;
    private final BlockingQueue<Order> kitchenQueue;
    private final Map<Integer, Order> pendingOrders;
    private final CountDownLatch startLatch;
    private volatile boolean isWorking;
    private int ordersDelivered;
    private final ExecutorService callbackExecutor;

    public Waiter(String name, BlockingQueue<Order> kitchenQueue, CountDownLatch startLatch) {
        this.id = ID_GENERATOR.getAndIncrement();
        this.name = name;
        this.kitchenQueue = kitchenQueue;
        this.pendingOrders = new ConcurrentHashMap<>();
        this.startLatch = startLatch;
        this.isWorking = true;
        this.ordersDelivered = 0;
        this.callbackExecutor = Executors.newSingleThreadExecutor();
    }

    public String getName() {
        return name;
    }

    public void takeOrder(Order order) {
        order.setAssignedWaiter(this);
        order.setStatus(Order.OrderStatus.PLACED);
        pendingOrders.put(order.getId(), order);
        order.getReadyFuture().thenAcceptAsync(this::deliverOrder, callbackExecutor);

        try {
            System.out.printf("%s принял: %s%n", name, order.getDishName());

            if (kitchenQueue.remainingCapacity() == 0) {
                System.out.printf("%s: кухня перегружена%n", name);
            }

            kitchenQueue.put(order);
            System.out.printf("%s передал на кухню: %s%n", name, order.getDishName());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.printf("%s прерван%n", name);
        }
    }

    public void deliverOrder(Order order) {
        if (order.getStatus() == Order.OrderStatus.DELIVERED) return;

        order.setStatus(Order.OrderStatus.DELIVERED);
        pendingOrders.remove(order.getId());
        order.getCustomer().receiveOrder(order);
        ordersDelivered++;

        long deliveryTime = System.currentTimeMillis() - order.getCreationTime();
        System.out.printf("%s доставил: %s (время: %d мс)%n",
                name, order.getDishName(), deliveryTime);
    }

    public void stop() {
        isWorking = false;
        callbackExecutor.shutdown();
        try {
            if (!callbackExecutor.awaitTermination(2, TimeUnit.SECONDS)) {
                callbackExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            callbackExecutor.shutdownNow();
        }
    }

    @Override
    public void run() {
        try {
            startLatch.await();
            System.out.printf("%s начал работу%n", name);

            while (isWorking || !pendingOrders.isEmpty()) {
                try {
                    Thread.sleep(500);

                    if (!pendingOrders.isEmpty() && !isWorking) {
                        System.out.printf("%s ожидает %d заказов%n",
                                name, pendingOrders.size());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }

            System.out.printf("%s завершил работу (доставлено: %d)%n", name, ordersDelivered);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.printf("%s прерван%n", name);
        }
    }

    public int getPendingOrdersCount() {
        return pendingOrders.size();
    }

    public int getOrdersDelivered() {
        return ordersDelivered;
    }
}
