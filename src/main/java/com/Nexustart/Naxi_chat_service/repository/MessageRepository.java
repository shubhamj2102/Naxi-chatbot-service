
package com.Nexustart.Naxi_chat_service.repository;

import com.Nexustart.Naxi_chat_service.entity.Conversation;
import com.Nexustart.Naxi_chat_service.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {

    // Load last 30 messages for the conversation (ascending order)
    List<Message> findTop30ByConversationOrderByTimestampAsc(Conversation conversation);

    Page<Message> findByConversationOrderByTimestampDesc(
            Conversation conversation,
            Pageable pageable
    );

    Optional<Message> findTop1ByConversationOrderByTimestampDesc(Conversation conversation);

}
