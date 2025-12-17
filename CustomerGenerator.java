package lab3;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Генератор клиентов.
 */
class CustomerGenerator extends Thread {
    private final Restaurant restaurant;
    private final int numberOfCustomers;
    private static final Map<String, Integer> MENU = new LinkedHashMap<>();

    static {
        MENU.put("Паста", 2000);
        MENU.put("Пицца", 3000);
        MENU.put("Стейк", 4000);
        MENU.put("Салат", 1500);
        MENU.put("Суши", 2500);
        MENU.put("Бургер", 2000);
        MENU.put("Суп", 1800);
        MENU.put("Десерт", 1200);
        MENU.put("Рыба", 3500);
        MENU.put("Рис", 4200);
    }

    private static final List<String> DISH_LIST = new ArrayList<>(MENU.keySet());
    private static final AtomicInteger CUSTOMER_COUNTER = new AtomicInteger(1);

    public CustomerGenerator(Restaurant restaurant, int numberOfCustomers) {
        this.restaurant = restaurant;
        this.numberOfCustomers = numberOfCustomers;
    }

    @Override
    public void run() {
        Random random = new Random();

        for (int i = 0; i < numberOfCustomers; i++) {
            try {
                Thread.sleep(random.nextInt(1000) + 500);

                int customerNumber = CUSTOMER_COUNTER.getAndIncrement();
                Customer customer = new Customer("Клиент-" + customerNumber);

                String dish = DISH_LIST.get(random.nextInt(DISH_LIST.size()));
                int prepTime = MENU.get(dish);

                Order order = new Order(dish, prepTime, customer);
                System.out.printf("Новый: %s, заказ: %s%n", customer.getName(), dish);

                restaurant.placeOrder(order);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("Генератор прерван");
                break;
            }
        }

        System.out.printf("Генерация завершена (%d клиентов)%n", numberOfCustomers);
    }
}
