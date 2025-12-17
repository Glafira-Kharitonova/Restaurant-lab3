package lab3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.*;

/**
 * Ресторан, управляет всеми компонентами системы.
 */
class Restaurant {
    private final List<Waiter> waiters;
    private final List<Chef> chefs;
    private final ExecutorService waiterExecutor;
    private final ExecutorService chefExecutor;
    private final BlockingQueue<Order> kitchenQueue;
    private final CountDownLatch startLatch;
    private volatile boolean isRunning;
    private int totalOrdersPlaced;
    private final PriorityBlockingQueue<Order> priorityKitchenQueue;

    public Restaurant(int numberOfWaiters, int numberOfChefs, int maxOrdersInKitchen) {
        this.kitchenQueue = new LinkedBlockingQueue<>(maxOrdersInKitchen);
        this.priorityKitchenQueue = new PriorityBlockingQueue<>(
                maxOrdersInKitchen, Comparator.comparingLong(Order::getCreationTime));

        this.waiters = new ArrayList<>();
        this.chefs = new ArrayList<>();
        this.startLatch = new CountDownLatch(1);
        this.isRunning = false;
        this.totalOrdersPlaced = 0;

        this.waiterExecutor = Executors.newFixedThreadPool(numberOfWaiters);
        this.chefExecutor = Executors.newFixedThreadPool(numberOfChefs);

        for (int i = 1; i <= numberOfWaiters; i++) {
            waiters.add(new Waiter("Официант-" + i, kitchenQueue, startLatch));
        }
        for (int i = 1; i <= numberOfChefs; i++) {
            chefs.add(new Chef("Повар-" + i, kitchenQueue, startLatch));
        }

        startQueueManager();
    }

    private void startQueueManager() {
        Thread queueManager = new Thread(() -> {
            while (isRunning || !priorityKitchenQueue.isEmpty()) {
                try {
                    Order order = priorityKitchenQueue.poll(100, TimeUnit.MILLISECONDS);
                    if (order != null) kitchenQueue.put(order);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
        queueManager.setDaemon(true);
        queueManager.start();
    }

    public void start() {
        if (isRunning) return;

        isRunning = true;
        System.out.println("\nРесторан открывается...");

        for (Waiter waiter : waiters) waiterExecutor.execute(waiter);
        for (Chef chef : chefs) chefExecutor.execute(chef);

        startLatch.countDown();
        System.out.printf("Ресторан открыт: %d официантов, %d поваров%n",
                waiters.size(), chefs.size());
    }

    public void placeOrder(Order order) {
        if (!isRunning) {
            System.out.println("Ресторан закрыт");
            return;
        }

        totalOrdersPlaced++;
        Waiter waiter = waiters.get((totalOrdersPlaced - 1) % waiters.size());

        try {
            priorityKitchenQueue.put(order);
            System.out.printf("Заказ #%d добавлен, официант: %s%n",
                    order.getId(), waiter.getName());
            waiter.takeOrder(order);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Ошибка добавления заказа");
        }
    }

    public void shutdown() {
        isRunning = false;
        System.out.println("\nРесторан закрывается...");

        int queueSize = kitchenQueue.size() + priorityKitchenQueue.size();
        int pendingOrders = waiters.stream().mapToInt(Waiter::getPendingOrdersCount).sum();
        System.out.printf("Очередь: %d, Ожидает: %d%n", queueSize, pendingOrders);

        for (Waiter waiter : waiters) waiter.stop();
        for (Chef chef : chefs) chef.stop();

        waiterExecutor.shutdown();
        chefExecutor.shutdown();

        try {
            System.out.println("Завершение работы...");

            if (!waiterExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
                waiterExecutor.shutdownNow();
            }
            if (!chefExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
                chefExecutor.shutdownNow();
            }

            System.out.println("Ресторан закрыт.");
            printStatistics();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            waiterExecutor.shutdownNow();
            chefExecutor.shutdownNow();
        }
    }

    public void printStatus() {
        System.out.println("\n    СТАТУС РЕСТОРАНА");
        System.out.printf("Статус: %s%n", isRunning ? "ОТКРЫТ" : "ЗАКРЫТ");
        System.out.printf("Очередь: %d/%d + %d приоритетных%n",
                kitchenQueue.size(), kitchenQueue.size() + kitchenQueue.remainingCapacity(),
                priorityKitchenQueue.size());

        int totalPending = waiters.stream().mapToInt(Waiter::getPendingOrdersCount).sum();
        System.out.printf("Ожидает: %d, Всего заказов: %d%n", totalPending, totalOrdersPlaced);

        System.out.println("\nОфицианты:");
        for (Waiter waiter : waiters) {
            System.out.printf("  %s: активно %d, доставлено %d%n",
                    waiter.getName(), waiter.getPendingOrdersCount(), waiter.getOrdersDelivered());
        }

        System.out.println("\nПовара:");
        for (Chef chef : chefs) {
            System.out.printf("  %s: приготовлено %d%n", chef.getName(), chef.getOrdersCooked());
        }
    }

    private void printStatistics() {
        System.out.println("\n СТАТИСТИКА ");

        int totalCooked = chefs.stream().mapToInt(Chef::getOrdersCooked).sum();
        int totalDelivered = waiters.stream().mapToInt(Waiter::getOrdersDelivered).sum();

        System.out.printf("Принято: %d%n", totalOrdersPlaced);
        System.out.printf("Приготовлено: %d%n", totalCooked);
        System.out.printf("Доставлено: %d%n", totalDelivered);

        System.out.println("\nОфицианты:");
        for (Waiter waiter : waiters) {
            System.out.printf("  %s: %d заказов%n", waiter.getName(), waiter.getOrdersDelivered());
        }

        System.out.println("\nПовара:");
        for (Chef chef : chefs) {
            System.out.printf("  %s: %d заказов%n", chef.getName(), chef.getOrdersCooked());
        }
    }

    public boolean isRunning() {
        return isRunning;
    }
}
