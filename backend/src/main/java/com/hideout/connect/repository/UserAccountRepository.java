package com.hideout.connect.repository;

import com.hideout.connect.domain.UserAccount;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
    Optional<UserAccount> findByEmail(String email);
    java.util.List<UserAccount> findAllByCoupleIdOrderByCreatedAtAsc(UUID coupleId);
    long countByCoupleId(UUID coupleId);
}
