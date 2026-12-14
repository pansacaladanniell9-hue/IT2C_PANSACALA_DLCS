package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.LoyaltyDao;
import com.scc.dao.UserDao;
import com.scc.model.LoyaltyCard;
import com.scc.model.User;
import java.util.List;
import java.util.Scanner;

public class CashierMenu {
    private final UserDao userDao;
    private final LoyaltyDao loyaltyDao;
    private final ActivityLogDao activityLogDao;
    private final Scanner scanner;

    public CashierMenu(UserDao userDao, LoyaltyDao loyaltyDao, ActivityLogDao activityLogDao, Scanner scanner) {
        this.userDao = userDao;
        this.loyaltyDao = loyaltyDao;
        this.activityLogDao = activityLogDao;
        this.scanner = scanner;
    }

    public void display(User cashier) {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n==================================================");
            System.out.println("                 CASHIER DASHBOARD                ");
            System.out.println("==================================================");
            System.out.println("(1). Issue / Activate Customer Loyalty Card");
            System.out.println("(2). Record Purchase & Add Points");
            System.out.println("(3). Redeem Customer Reward");
            System.out.println("(4). View All Loyalty Cards");
            System.out.println("(5). Logout");
            System.out.println("==================================================");
            System.out.print("Choose an option (1-5): ");

            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1" -> issueLoyaltyCard(cashier);
                case "2" -> recordPurchaseAndEarnPoints(cashier);
                case "3" -> processRewardRedemption(cashier);
                case "4" -> viewAllCards();
                case "5" -> {
                    System.out.println("🔓 Logging out...");
                    loggedIn = false;
                }
                default -> System.out.println("❌ Invalid option! Please choose 1-5.");
            }
        }
    }

    private void issueLoyaltyCard(User cashier) {
        System.out.println("\n--- Issue / Activate Loyalty Card ---");
        List<User> customers = userDao.getAllUsers().stream()
                .filter(u -> "CUSTOMER".equals(u.role()) && "APPROVED".equals(u.status()))
                .toList();

        if (customers.isEmpty()) {
            System.out.println("No approved customer accounts found.");
            return;
        }

        for (User c : customers) {
            System.out.printf("ID: %-4d | Username: %s%n", c.id(), c.username());
        }

        int customerId = readIntInput("Enter Customer ID (or 0 to cancel): ");
        if (customerId == 0) return;

        boolean validCustomer = customers.stream().anyMatch(c -> c.id() == customerId);
        if (!validCustomer) {
            System.out.println("❌ Invalid or unapproved Customer ID.");
            return;
        }

        if (loyaltyDao.createOrEnsureCard(customerId)) {
            System.out.println("✅ Loyalty card issued for Customer ID " + customerId);
            activityLogDao.logAction(
                    cashier.id(),
                    "CARD_ISSUED",
                    "Cashier " + cashier.id() + " issued card for Customer ID " + customerId
            );
        } else {
            System.out.println("ℹ️ Customer already has an active loyalty card.");
        }
    }

    private void recordPurchaseAndEarnPoints(User cashier) {
        System.out.println("\n--- Record Purchase & Add Loyalty Points ---");
        int customerId = readIntInput("Enter Customer ID (or 0 to cancel): ");
        if (customerId == 0) return;

        User customer = userDao.getAllUsers().stream()
                .filter(u -> u.id() == customerId && "CUSTOMER".equals(u.role()) && "APPROVED".equals(u.status()))
                .findFirst()
                .orElse(null);

        if (customer == null) {
            System.out.println("❌ Approved Customer not found.");
            return;
        }

        int amountSpent = readIntInput("Enter purchase amount in PHP (e.g., 250): ");
        if (amountSpent <= 0) {
            System.out.println("❌ Amount must be greater than 0.");
            return;
        }

        // 1 point per PHP 50 spent (minimum 1 point)
        int pointsEarned = Math.max(1, amountSpent / 50);
        String details = "Purchase PHP " + amountSpent + " (+" + pointsEarned + " pts)";

        if (loyaltyDao.earnPoints(customerId, pointsEarned, details)) {
            System.out.println("✅ Added " + pointsEarned + " points to " + customer.username() + "!");
            activityLogDao.logAction(
                    cashier.id(),
                    "POINTS_EARNED",
                    "Cashier " + cashier.id() + " added " + pointsEarned + " pts to Customer " + customerId
            );
        } else {
            System.out.println("❌ Failed to record points.");
        }
    }

    private void processRewardRedemption(User cashier) {
        System.out.println("\n--- Redeem Customer Reward ---");
        int customerId = readIntInput("Enter Customer ID (or 0 to cancel): ");
        if (customerId == 0) return;

        LoyaltyCard card = loyaltyDao.getCardByCustomerId(customerId);
        if (card == null) {
            System.out.println("❌ Loyalty card not found for this customer.");
            return;
        }

        System.out.println("Customer: " + card.customerUsername() + " | Current Points: " + card.pointsBalance() + " | Tier: " + card.tier());
        System.out.println("Available Rewards:");
        System.out.println("  [1] Free Brewed Coffee (10 pts)");
        System.out.println("  [2] Free Iced Latte    (25 pts)");
        System.out.println("  [3] Free Pastry Combo  (50 pts)");
        System.out.print("Select reward (1-3, or 0 to cancel): ");

        String choice = scanner.nextLine().trim();
        String rewardName;
        int cost;
        switch (choice) {
            case "1" -> { rewardName = "Free Brewed Coffee"; cost = 10; }
            case "2" -> { rewardName = "Free Iced Latte"; cost = 25; }
            case "3" -> { rewardName = "Free Pastry Combo"; cost = 50; }
            case "0" -> { return; }
            default -> {
                System.out.println("❌ Invalid reward selection.");
                return;
            }
        }

        if (loyaltyDao.redeemReward(customerId, cost, rewardName)) {
            System.out.println("✅ Redeemed '" + rewardName + "' (-" + cost + " pts)!");
            activityLogDao.logAction(
                    cashier.id(),
                    "REWARD_REDEEMED",
                    "Customer " + customerId + " redeemed " + rewardName + " (-" + cost + " pts)"
            );
        } else {
            System.out.println("❌ Insufficient points for this reward.");
        }
    }

    private void viewAllCards() {
        System.out.println("\n--- All Customer Loyalty Cards ---");
        List<LoyaltyCard> cards = loyaltyDao.getAllCards();
        if (cards.isEmpty()) {
            System.out.println("No loyalty cards issued yet.");
            return;
        }
        System.out.println("------------------------------------------------------------");
        System.out.printf("%-8s | %-12s | %-15s | %-8s | %-10s%n",
                "CARD ID", "CUSTOMER ID", "USERNAME", "POINTS", "TIER");
        System.out.println("------------------------------------------------------------");
        for (LoyaltyCard c : cards) {
            System.out.printf("%-8d | %-12d | %-15s | %-8d | %-10s%n",
                    c.cardId(), c.customerId(), c.customerUsername(), c.pointsBalance(), c.tier());
        }
        System.out.println("------------------------------------------------------------");
    }

    private int readIntInput(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("❌ Please enter a valid number.");
            }
        }
    }
}