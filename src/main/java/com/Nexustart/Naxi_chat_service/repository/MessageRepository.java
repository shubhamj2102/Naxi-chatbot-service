package com.Nexustart.Naxi_chat_service.repository;

import com.Nexustart.Naxi_chat_service.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    @Query("SELECT COALESCE(MAX(m.sequence), 0) FROM Message m WHERE m.conversationId = :conversationId")
    Long findMaxSequence(@Param("conversationId") Long conversationId);

    Page<Message> findByConversationIdOrderBySequenceAsc(Long conversationId, Pageable pageable);

    List<Message> findTop50ByConversationIdOrderBySequenceDesc(Long conversationId); // for quick context window
}