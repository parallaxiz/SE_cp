package com.example.sleepagentapp.sleepguard;

/**
 * Standalone logic class to calculate riskScore based on collector data.
 */
public class RiskPredictor {

    /**
     * Calculates a risk score between 0 and 100.
     * High Screen Time (>120 mins) and High Noise (>50 dB) increase risk.
     */
    public double calculateRiskScore(int screenTimeMinutes, int noiseLevelDb) {
        double screenRisk = Math.min(screenTimeMinutes / 1.8, 50.0); // Max 50 points from screen time
        double noiseRisk = Math.min(noiseLevelDb * 1.0, 50.0);       // Max 50 points from noise
        
        return screenRisk + noiseRisk;
    }
}
