package com.scc.model;

public record LoyaltyCard(
        int cardId,
        int customerId,
        String customerUsername,
        int pointsBalance,
        String tier
) {}