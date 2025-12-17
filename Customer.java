package lab3;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Клиент ресторана.
 */
class Customer {
    private static final AtomicInteger ID_GENERATOR = new AtomicInteger(1);

    private final int id;
    private final String name;

    public Customer(String name) {
        this.id = ID_GENERATOR.getAndIncrement();
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void receiveOrder(Order order) {
        System.out.printf("Клиент %s получил: %s%n", name, order.getDishName());
    }
}
