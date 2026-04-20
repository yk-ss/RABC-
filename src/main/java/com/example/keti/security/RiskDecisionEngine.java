package com.example.keti.security;

import org.springframework.stereotype.Service;

@Service
public class RiskDecisionEngine {

    public RiskDecision decide(int riskScore) {
        if (riskScore >= 95) {
            return new RiskDecision(riskScore, RiskAction.BLOCK, "高风险行为，已拦截");
        }
        if (riskScore >= 80) {
            return new RiskDecision(riskScore, RiskAction.CHALLENGE, "中风险行为，需要二次验证");
        }
        return new RiskDecision(riskScore, RiskAction.ALLOW, "风险可控，允许访问");
    }
}
