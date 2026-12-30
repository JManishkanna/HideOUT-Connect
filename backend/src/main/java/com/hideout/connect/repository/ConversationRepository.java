package com.hideout.connect.repository;

import com.hideout.connect.domain.Conversation;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {
    Optional<Conversation> findByCoupleId(UUID coupleId);
}
