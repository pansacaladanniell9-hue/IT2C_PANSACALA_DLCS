package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.LoyaltyDao;
import com.scc.model.LoyaltyCard;
import com.scc.model.User;
import java.util.List;
import java.util.Scanner;

public class CustomerMenu {
    private final LoyaltyDao loyaltyDao;
    private final ActivityLogDao activityLogDao;
    private final Scanner scanner;

    public CustomerMenu(LoyaltyDao loyaltyDao, ActivityLogDao activityLogDao, Scanner scanner) {
        this.loyaltyDao = loyaltyDao;
        this.activityLogDao = activityLogDao;
        this.scanner = scanner;
    }

    public void display(User customer) {
        loyaltyDao.createOrEnsureCard(customer.id());
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n==================================================");
            System.out.println("                CUSTOMER DASHBOARD                ");
            System.out.println("==================================================");
            System.out.println("(1). View My Loyalty Card & Points Balance");
            System.out.println("(2). Redeem a Reward");
            System.out.println("(3). View My Points Transaction History");
            System.out.println("(4). Logout");
            System.out.println("==================================================");
            System.out.print("Choose an option (1-4): ");

            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1" -> viewMyCard(customer);
                case "2" -> redeemMyReward(customer);
                case "3" -> viewMyTransactions(customer);
                case "4" -> {
                    System.out.println("🔓 Logging out...");
                    loggedIn = false;
                }
                default -> System.out.println("❌ Invalid option! Please choose 1-4.");
            }
        }
    }

    private void viewMyCard(User customer) {
        LoyaltyCard card = loyaltyDao.getCardByCustomerId(customer.id());
        if (card == null) {
            System.out.println("❌ Loyalty card not found.");
            return;
        }
        System.out.println("\n--- My Digital Loyalty Card ---");
        System.out.println("Card Number   : #" + card.cardId());
        System.out.println("Account Holder: " + card.customerUsername());
        System.out.println("Points Balance: " + card.pointsBalance() + " pts");
        System.out.println("Member Tier   : " + card.tier());
    }

    private void redeemMyReward(User customer) {
        LoyaltyCard card = loyaltyDao.getCardByCustomerId(customer.id());
        if (card == null) return;

        System.out.println("\n--- Redeem a Reward ---");
        System.out.println("Your Available Points: " + card.pointsBalance() + " pts");
        System.out.println("  [1] Free Brewed Coffee (10 pts)");
        System.out.println("  [2] Free Iced Latte    (25 pts)");
        System.out.println("  [3] Free Pastry Combo  (50 pts)");
        System.out.print("Choose reward (1-3, or 0 to cancel): ");

        String choice = scanner.nextLine().trim();
        String rewardName;
        int cost;
        switch (choice) {
            case "1" -> { rewardName = "Free Brewed Coffee"; cost = 10; }
            case "2" -> { rewardName = "Free Iced Latte"; cost = 25; }
            case "3" -> { rewardName = "Free Pastry Combo"; cost = 50; }
            case "0" -> { return; }
            default -> {
                System.out.println("❌ Invalid option.");
                return;
            }
        }

        if (loyaltyDao.redeemReward(customer.id(), cost, rewardName)) {
            System.out.println("✅ Successfully redeemed: " + rewardName + " (-" + cost + " pts)!");
            activityLogDao.logAction(
                    customer.id(),
                    "REWARD_REDEEMED",
                    "Customer " + customer.id() + " redeemed " + rewardName + " (-" + cost + " pts)"
            );
        } else {
            System.out.println("❌ Not enough points to redeem this reward.");
        }
    }

    private void viewMyTransactions(User customer) {
        System.out.println("\n--- My Points History ---");
        List<String[]> txs = loyaltyDao.getTransactionsByCustomerId(customer.id());
        if (txs.isEmpty()) {
            System.out.println("No transactions recorded yet.");
            return;
        }
        System.out.println("--------------------------------------------------------------------------------");
        System.out.printf("%-6s | %-8s | %-8s | %-30s | %-20s%n",
                "TX ID", "TYPE", "POINTS", "DETAILS", "TIMESTAMP");
        System.out.println("--------------------------------------------------------------------------------");
        for (String[] row : txs) {
            System.out.printf("%-6s | %-8s | %-8s | %-30s | %-20s%n",
                    row[0], row[1], row[2], row[3], row[4]);
        }
        System.out.println("--------------------------------------------------------------------------------");
    }
}