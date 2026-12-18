package com.privacyassistant.privacy;

import com.privacyassistant.common.ApiException;
import com.privacyassistant.user.User;
import com.privacyassistant.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PrivacyBudgetService {

    private final UserRepository userRepository;

    public PrivacyBudgetService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public record BudgetCheckResult(
            boolean allowed,
            String message,
            double remainingEpsilon,
            int queryCount,
            int maxQueries
    ) {}

    public BudgetCheckResult checkBudget(User user, double requestedEpsilon, Integer explicitQueryNumber) {
        if (explicitQueryNumber != null && explicitQueryNumber > user.getMaxQueries()) {
            return new BudgetCheckResult(false, "Privacy budget exhausted", user.getRemainingEpsilon(), user.getQueryCount(), user.getMaxQueries());
        }
        if (user.getQueryCount() >= user.getMaxQueries()) {
            return new BudgetCheckResult(false, "Privacy budget exhausted", user.getRemainingEpsilon(), user.getQueryCount(), user.getMaxQueries());
        }
        if (user.getSpentEpsilon() + requestedEpsilon > user.getMaxEpsilonBudget() + 1e-9) {
            return new BudgetCheckResult(false, "Privacy budget exhausted", user.getRemainingEpsilon(), user.getQueryCount(), user.getMaxQueries());
        }
        return new BudgetCheckResult(true, "Privacy budget available", user.getRemainingEpsilon(), user.getQueryCount(), user.getMaxQueries());
    }

    @Transactional
    public User consumeBudget(User user, double epsilonCost) {
        BudgetCheckResult check = checkBudget(user, epsilonCost, null);
        if (!check.allowed()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Privacy budget exhausted");
        }
        user.setSpentEpsilon(round4(user.getSpentEpsilon() + epsilonCost));
        user.setQueryCount(user.getQueryCount() + 1);
        return userRepository.save(user);
    }

    @Transactional
    public User updateSettings(User user, Double defaultEpsilon, String preferredMechanism) {
        if (defaultEpsilon != null) {
            if (defaultEpsilon <= 0.0 || defaultEpsilon > 5.0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Default epsilon must be between 0.05 and 5.0");
            }
            user.setDefaultEpsilon(defaultEpsilon);
        }
        if (preferredMechanism != null && !preferredMechanism.isBlank()) {
            String normalized = preferredMechanism.trim().toUpperCase();
            if (!normalized.equals("LAPLACE") && !normalized.equals("GAUSSIAN")) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Mechanism must be LAPLACE or GAUSSIAN");
            }
            user.setPreferredMechanism(normalized);
        }
        return userRepository.save(user);
    }

    @Transactional
    public User resetUserBudget(User user, Double newMaxEpsilon, Integer newMaxQueries) {
        user.setSpentEpsilon(0.0);
        user.setQueryCount(0);
        if (newMaxEpsilon != null && newMaxEpsilon > 0.0) {
            user.setMaxEpsilonBudget(newMaxEpsilon);
        }
        if (newMaxQueries != null && newMaxQueries > 0) {
            user.setMaxQueries(newMaxQueries);
        }
        return userRepository.save(user);
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }
}
