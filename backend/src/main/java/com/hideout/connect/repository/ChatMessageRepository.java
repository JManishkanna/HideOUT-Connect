package com.hideout.connect.repository;

import com.hideout.connect.domain.ChatMessage;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {
    List<ChatMessage> findByConversationIdOrderByCreatedAtDesc(UUID conversationId, Pageable pageable);
    List<ChatMessage> findByConversationIdAndCreatedAtGreaterThanEqualOrderByCreatedAtAsc(
            UUID conversationId, Instant after, Pageable pageable);
}
