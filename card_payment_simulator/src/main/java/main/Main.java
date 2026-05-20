package main;

import java.time.LocalDate;

public class Main {
    static void main(String[] args) {
        User user1 = new StandardUser();
        user1.pay(LocalDate.now());

        User user2 = new BusinessUser();
        user2.pay(LocalDate.now());

        User user3 = new TravelingUser();
        user3.pay(LocalDate.now());
    }
}
