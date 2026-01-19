package com.Nexustart.Naxi_chat_service.repository;

import com.Nexustart.Naxi_chat_service.entity.Conversation;
import com.Nexustart.Naxi_chat_service.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {
    Page<Conversation> findByUserIdAndStatusNot(Long userId, String excludedStatus, Pageable pageable);
    Optional<Conversation> findByIdAndUserId(Long id, Long userId);
}


