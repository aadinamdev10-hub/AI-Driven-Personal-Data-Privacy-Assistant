package com.privacyassistant.privacy;

import com.privacyassistant.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

/**
 * Pure-Java Differential Privacy Engine implementing the Laplace (epsilon-DP)
 * and Gaussian ((epsilon, delta)-DP) mechanisms with sensitivity calibration.
 */
@Service
public class DifferentialPrivacyEngine {

    private final SecureRandom secureRandom = new SecureRandom();

    public record DpQueryResult(
            double trueValue,
            double noisyValue,
            double noiseAdded,
            double epsilon,
            double delta,
            double sensitivity,
            String mechanism
    ) {}

    public void validateEpsilon(double epsilon) {
        if (Double.isNaN(epsilon) || Double.isInfinite(epsilon) || epsilon <= 0.0 || epsilon > 10.0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Epsilon must be between 0.01 and 10.0");
        }
    }

    public double sampleLaplace(double scale) {
        // Draw u in (-0.5, 0.5), avoiding exact 0 or +-0.5 to prevent log(0)
        double u;
        do {
            u = secureRandom.nextDouble() - 0.5;
        } while (Math.abs(u) >= 0.499999999);
        double sign = u < 0 ? -1.0 : 1.0;
        return -scale * sign * Math.log(1.0 - 2.0 * Math.abs(u));
    }

    public double sampleGaussian(double sigma) {
        return secureRandom.nextGaussian() * sigma;
    }

    public DpQueryResult applyLaplace(double trueValue, double sensitivity, double epsilon) {
        validateEpsilon(epsilon);
        double scale = sensitivity / epsilon;
        double noise = sampleLaplace(scale);
        double noisyValue = Math.max(0.0, round2(trueValue + noise));
        return new DpQueryResult(trueValue, noisyValue, round4(noise), epsilon, 0.0, sensitivity, "LAPLACE");
    }

    public DpQueryResult applyGaussian(double trueValue, double sensitivity, double epsilon, double delta) {
        validateEpsilon(epsilon);
        double safeDelta = (delta > 0.0 && delta < 1.0) ? delta : 1e-5;
        double sigma = (sensitivity * Math.sqrt(2.0 * Math.log(1.25 / safeDelta))) / epsilon;
        double noise = sampleGaussian(sigma);
        double noisyValue = Math.max(0.0, round2(trueValue + noise));
        return new DpQueryResult(trueValue, noisyValue, round4(noise), epsilon, safeDelta, sensitivity, "GAUSSIAN");
    }

    public DpQueryResult applyMechanism(String mechanism, double trueValue, double sensitivity, double epsilon, double delta) {
        if ("GAUSSIAN".equalsIgnoreCase(mechanism)) {
            return applyGaussian(trueValue, sensitivity, epsilon, delta);
        }
        return applyLaplace(trueValue, sensitivity, epsilon);
    }

    /**
     * Applies Laplace noise to a discrete count and rounds to nearest non-negative integer for count queries.
     */
    public long applyLaplaceCount(long trueCount, double epsilon) {
        DpQueryResult res = applyLaplace((double) trueCount, 1.0, epsilon);
        return Math.max(0L, Math.round(res.noisyValue()));
    }

    public double computeRiskScore(int truePiiCount, double epsilon) {
        validateEpsilon(epsilon);
        double scale = 1.0 / epsilon;
        double noise = sampleLaplace(scale);
        return Math.max(0.0, round2(truePiiCount + noise));
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }
}
