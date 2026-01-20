package com.Nexustart.Naxi_chat_service.repository;

import com.Nexustart.Naxi_chat_service.entity.Conversation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {
    Optional<Conversation> findByIdAndUserId(Long id, String userId);
    Page<Conversation> findByUserIdOrderByUpdatedAtDesc(String userId, Pageable pageable);

    // If you want title search (optional)
    Page<Conversation> findByUserIdAndTitleContainingIgnoreCaseOrderByUpdatedAtDesc(
            String userId, String title, Pageable pageable
    );

}


