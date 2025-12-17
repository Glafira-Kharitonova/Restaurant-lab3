package lab3;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Повар, готовит заказы.
 */
class Chef implements Runnable {
    private static final AtomicInteger ID_GENERATOR = new AtomicInteger(1);

    private final int id;
    private final String name;
    private final BlockingQueue<Order> kitchenQueue;
    private final CountDownLatch startLatch;
    private volatile boolean isWorking;
    private int ordersCooked;

    public Chef(String name, BlockingQueue<Order> kitchenQueue, CountDownLatch startLatch) {
        this.id = ID_GENERATOR.getAndIncrement();
        this.name = name;
        this.kitchenQueue = kitchenQueue;
        this.startLatch = startLatch;
        this.isWorking = true;
        this.ordersCooked = 0;
    }

    public String getName() {
        return name;
    }

    public void stop() {
        isWorking = false;
    }

    public int getOrdersCooked() {
        return ordersCooked;
    }

    @Override
    public void run() {
        try {
            startLatch.await();
            System.out.printf("%s начал работу%n", name);

            while (isWorking || !kitchenQueue.isEmpty()) {
                try {
                    Order order = kitchenQueue.poll(100, TimeUnit.MILLISECONDS);
                    if (order != null) {
                        processOrder(order);
                        ordersCooked++;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }

            System.out.printf("%s завершил работу (приготовлено: %d)%n", name, ordersCooked);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.printf("%s прерван%n", name);
        }
    }

    private void processOrder(Order order) throws InterruptedException {
        order.setStatus(Order.OrderStatus.COOKING);
        System.out.printf("%s готовит: %s (#%d)%n",
                name, order.getDishName(), order.getId());

        Thread.sleep(order.getPreparationTime());

        order.markReady();
        System.out.printf("%s приготовил: %s (#%d)%n",
                name, order.getDishName(), order.getId());
    }
}
