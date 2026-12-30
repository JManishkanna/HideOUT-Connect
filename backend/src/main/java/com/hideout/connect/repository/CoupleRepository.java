package com.hideout.connect.repository;

import com.hideout.connect.domain.Couple;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

public interface CoupleRepository extends JpaRepository<Couple, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    java.util.Optional<Couple> findLockedById(UUID id);
}
