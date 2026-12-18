package com.privacyassistant.ai;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RedactionHistoryRepository extends JpaRepository<RedactionHistory, Long> {
    List<RedactionHistory> findTop20ByUserIdOrderByCreatedAtDesc(Long userId);
}
