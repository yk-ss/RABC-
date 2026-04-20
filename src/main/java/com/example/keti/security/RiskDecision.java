package com.example.keti.security;

public record RiskDecision(int score, RiskAction action, String reason) {
}
