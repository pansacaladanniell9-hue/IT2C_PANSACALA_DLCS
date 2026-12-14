package com.scc.dao;

import com.scc.model.LoyaltyCard;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class LoyaltyDao {

    public boolean createOrEnsureCard(int customerId) {
        String sql = "INSERT OR IGNORE INTO loyalty_cards (customer_id, points_balance, tier) VALUES (?, 0, 'REGULAR')";
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return false;
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, customerId);
                return pstmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.err.println("⚠️ Card Creation Error: " + e.getMessage());
            return false;
        }
    }

    public LoyaltyCard getCardByCustomerId(int customerId) {
        String sql = """
            SELECT c.card_id, c.customer_id, u.username, c.points_balance, c.tier
            FROM loyalty_cards c
            JOIN users u ON c.customer_id = u.id
            WHERE c.customer_id = ?
            """;
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return null;
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, customerId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return new LoyaltyCard(
                                rs.getInt("card_id"),
                                rs.getInt("customer_id"),
                                rs.getString("username"),
                                rs.getInt("points_balance"),
                                rs.getString("tier")
                        );
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("⚠️ Error fetching card: " + e.getMessage());
        }
        return null;
    }

    public List<LoyaltyCard> getAllCards() {
        List<LoyaltyCard> cards = new ArrayList<>();
        String sql = """
            SELECT c.card_id, c.customer_id, u.username, c.points_balance, c.tier
            FROM loyalty_cards c
            JOIN users u ON c.customer_id = u.id
            ORDER BY c.card_id
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                cards.add(new LoyaltyCard(
                        rs.getInt("card_id"),
                        rs.getInt("customer_id"),
                        rs.getString("username"),
                        rs.getInt("points_balance"),
                        rs.getString("tier")
                ));
            }
        } catch (SQLException e) {
            System.err.println("⚠️ Error listing cards: " + e.getMessage());
        }
        return cards;
    }

    public boolean earnPoints(int customerId, int pointsToAdd, String purchaseDetails) {
        createOrEnsureCard(customerId);
        LoyaltyCard card = getCardByCustomerId(customerId);
        if (card == null) return false;

        int updatedPoints = card.pointsBalance() + pointsToAdd;
        String newTier = updatedPoints >= 100 ? "GOLD" : (updatedPoints >= 50 ? "SILVER" : "REGULAR");

        String updateSql = "UPDATE loyalty_cards SET points_balance = ?, tier = ? WHERE customer_id = ?";
        String insertTxSql = "INSERT INTO loyalty_transactions (customer_id, tx_type, points, details) VALUES (?, 'EARN', ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return false;
            try (PreparedStatement upStmt = conn.prepareStatement(updateSql);
                 PreparedStatement txStmt = conn.prepareStatement(insertTxSql)) {
                upStmt.setInt(1, updatedPoints);
                upStmt.setString(2, newTier);
                upStmt.setInt(3, customerId);
                upStmt.executeUpdate();

                txStmt.setInt(1, customerId);
                txStmt.setInt(2, pointsToAdd);
                txStmt.setString(3, purchaseDetails);
                txStmt.executeUpdate();
                return true;
            }
        } catch (SQLException e) {
            System.err.println("⚠️ Error adding points: " + e.getMessage());
            return false;
        }
    }

    public boolean redeemReward(int customerId, int pointsCost, String rewardName) {
        LoyaltyCard card = getCardByCustomerId(customerId);
        if (card == null || card.pointsBalance() < pointsCost) {
            return false;
        }

        int updatedPoints = card.pointsBalance() - pointsCost;
        String newTier = updatedPoints >= 100 ? "GOLD" : (updatedPoints >= 50 ? "SILVER" : "REGULAR");

        String updateSql = "UPDATE loyalty_cards SET points_balance = ?, tier = ? WHERE customer_id = ?";
        String insertTxSql = "INSERT INTO loyalty_transactions (customer_id, tx_type, points, details) VALUES (?, 'REDEEM', ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return false;
            try (PreparedStatement upStmt = conn.prepareStatement(updateSql);
                 PreparedStatement txStmt = conn.prepareStatement(insertTxSql)) {
                upStmt.setInt(1, updatedPoints);
                upStmt.setString(2, newTier);
                upStmt.setInt(3, customerId);
                upStmt.executeUpdate();

                txStmt.setInt(1, customerId);
                txStmt.setInt(2, pointsCost);
                txStmt.setString(3, "Redeemed: " + rewardName);
                txStmt.executeUpdate();
                return true;
            }
        } catch (SQLException e) {
            System.err.println("⚠️ Error redeeming reward: " + e.getMessage());
            return false;
        }
    }

    public List<String[]> getTransactionsByCustomerId(int customerId) {
        List<String[]> rows = new ArrayList<>();
        String sql = "SELECT tx_id, tx_type, points, details, timestamp FROM loyalty_transactions WHERE customer_id = ? ORDER BY tx_id DESC";
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) return rows;
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, customerId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        rows.add(new String[]{
                                String.valueOf(rs.getInt("tx_id")),
                                rs.getString("tx_type"),
                                String.valueOf(rs.getInt("points")),
                                rs.getString("details"),
                                rs.getString("timestamp")
                        });
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("⚠️ Error fetching transactions: " + e.getMessage());
        }
        return rows;
    }
}