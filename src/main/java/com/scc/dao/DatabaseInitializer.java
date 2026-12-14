package com.scc.dao;

import java.sql.Connection;
import java.sql.Statement;

public class DatabaseInitializer {
    public static void initialize() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) {
                System.err.println("No database connection.");
                return;
            }
            Statement stmt = conn.createStatement();

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT UNIQUE NOT NULL,
                    password TEXT NOT NULL,
                    role TEXT NOT NULL CHECK(role IN ('ADMIN','CASHIER','CUSTOMER')),
                    status TEXT NOT NULL DEFAULT 'PENDING' CHECK(status IN ('PENDING','APPROVED','DEACTIVATED'))
                )
                """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS loyalty_cards (
                    card_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    customer_id INTEGER UNIQUE NOT NULL,
                    points_balance INTEGER NOT NULL DEFAULT 0,
                    tier TEXT NOT NULL DEFAULT 'REGULAR',
                    FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE
                )
                """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS loyalty_transactions (
                    tx_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    customer_id INTEGER NOT NULL,
                    tx_type TEXT NOT NULL CHECK(tx_type IN ('EARN','REDEEM')),
                    points INTEGER NOT NULL,
                    details TEXT NOT NULL,
                    timestamp DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE
                )
                """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS activity_logs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    action_type TEXT NOT NULL,
                    description TEXT NOT NULL,
                    timestamp DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                )
                """);

            stmt.execute("""
                INSERT OR IGNORE INTO users (username, password, role, status)
                VALUES ('admin', 'admin123', 'ADMIN', 'APPROVED')
                """);

            stmt.close();
            System.out.println("✅ Database ready");
        } catch (Exception e) {
            System.err.println("❌ Init Error: " + e.getMessage());
        }
    }
}