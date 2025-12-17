package lab3;

import java.util.*;

/**
 * Многопоточная система моделирования работы ресторана.
 * Система включает клиентов, официантов, поваров и управление заказами.
 */
public class RestaurantSystem {
    private static Restaurant restaurant;
    private static Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        showMainMenu();
    }

    private static void showMainMenu() {
        while (true) {
            System.out.println("\n    УПРАВЛЕНИЕ РЕСТОРАНОМ");
            System.out.println("1. Настроить и открыть ресторан");
            System.out.println("2. Показать текущий статус");
            System.out.println("3. Создать клиента и заказ");
            System.out.println("4. Запустить генерацию клиентов");
            System.out.println("5. Завершить работу ресторана");
            System.out.println("0. Выход");
            System.out.print("Выберите действие: ");

            try {
                int choice = Integer.parseInt(scanner.nextLine());

                switch (choice) {
                    case 1: configureAndOpenRestaurant(); break;
                    case 2: showRestaurantStatus(); break;
                    case 3: createCustomerAndOrder(); break;
                    case 4: startAutomaticGeneration(); break;
                    case 5: shutdownRestaurant(); break;
                    case 0:
                        if (restaurant != null && restaurant.isRunning()) {
                            shutdownRestaurant();
                        }
                        System.out.println("До свидания!");
                        return;
                    default: System.out.println("Неверный выбор.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Пожалуйста, введите число.");
            }
        }
    }

    private static void configureAndOpenRestaurant() {
        if (restaurant != null && restaurant.isRunning()) {
            System.out.println("Ресторан уже открыт.");
            return;
        }

        System.out.println("\n    НАСТРОЙКА РЕСТОРАНА");
        int numberOfWaiters = getInput("Официанты", 1, 10);
        int numberOfChefs = getInput("Повара", 1, 5);
        int maxOrdersInKitchen = getInput("Макс. заказов на кухне", 3, 20);

        restaurant = new Restaurant(numberOfWaiters, numberOfChefs, maxOrdersInKitchen);
        restaurant.start();

        System.out.printf("\nРесторан открыт: %d официантов, %d поваров%n",
                numberOfWaiters, numberOfChefs);
    }

    private static int getInput(String prompt, int min, int max) {
        while (true) {
            try {
                System.out.printf("%s [%d-%d]: ", prompt, min, max);
                int value = Integer.parseInt(scanner.nextLine());
                if (value >= min && value <= max) return value;
                System.out.printf("Введите число от %d до %d%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("Ошибка, введите число.");
            }
        }
    }

    private static void showRestaurantStatus() {
        if (restaurant == null || !restaurant.isRunning()) {
            System.out.println("Ресторан не открыт.");
            return;
        }
        restaurant.printStatus();
    }

    private static void createCustomerAndOrder() {
        if (restaurant == null || !restaurant.isRunning()) {
            System.out.println("Ресторан не открыт.");
            return;
        }

        System.out.println("\n   НОВЫЙ ЗАКАЗ");
        Map<String, Integer> menu = getMenu();
        List<String> dishes = new ArrayList<>(menu.keySet());

        System.out.println("Меню:");
        for (int i = 0; i < dishes.size(); i++) {
            System.out.printf("%d. %s (%d мс)%n",
                    i + 1, dishes.get(i), menu.get(dishes.get(i)));
        }

        int dishChoice = getInput("Выберите блюдо", 1, dishes.size());
        String selectedDish = dishes.get(dishChoice - 1);
        int prepTime = menu.get(selectedDish);

        System.out.print("Имя клиента: ");
        String customerName = scanner.nextLine();
        if (customerName.trim().isEmpty()) {
            customerName = "Клиент-" + new Random().nextInt(1000);
        }

        Customer customer = new Customer(customerName);
        Order order = new Order(selectedDish, prepTime, customer);
        restaurant.placeOrder(order);

        System.out.printf("\nЗаказ создан: %s для %s%n", selectedDish, customerName);
    }

    private static Map<String, Integer> getMenu() {
        Map<String, Integer> menu = new LinkedHashMap<>();
        menu.put("Паста", 2000);
        menu.put("Пицца", 3000);
        menu.put("Стейк", 4000);
        menu.put("Салат", 1500);
        menu.put("Суши", 2500);
        menu.put("Бургер", 2000);
        menu.put("Суп", 1800);
        menu.put("Десерт", 1200);
        menu.put("Рыба", 3500);
        menu.put("Рис", 4200);
        return menu;
    }

    private static void startAutomaticGeneration() {
        if (restaurant == null || !restaurant.isRunning()) {
            System.out.println("Ресторан не открыт.");
            return;
        }

        System.out.print("Количество клиентов для генерации: ");
        try {
            int numberOfCustomers = Integer.parseInt(scanner.nextLine());
            if (numberOfCustomers <= 0) {
                System.out.println("Число должно быть положительным.");
                return;
            }

            new CustomerGenerator(restaurant, numberOfCustomers).start();
            System.out.printf("Запущена генерация %d клиентов.%n", numberOfCustomers);

        } catch (NumberFormatException e) {
            System.out.println("Пожалуйста, введите число.");
        }
    }

    private static void shutdownRestaurant() {
        if (restaurant == null) {
            System.out.println("Ресторан не был открыт.");
            return;
        }

        if (!restaurant.isRunning()) {
            System.out.println("Ресторан уже закрыт.");
            return;
        }

        System.out.print("Закрыть ресторан? (да/нет): ");
        String confirmation = scanner.nextLine().toLowerCase();

        if (confirmation.equals("да") || confirmation.equals("y") || confirmation.equals("yes")) {
            restaurant.shutdown();
            System.out.println("Ресторан закрыт.");
        } else {
            System.out.println("Отмена.");
        }
    }
}

