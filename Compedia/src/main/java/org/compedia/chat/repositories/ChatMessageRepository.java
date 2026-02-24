package org.compedia.chat.repositories;

import org.compedia.chat.entities.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Integer> {
    @Query("select c.sessionId from ChatMessage c where c.sessionId like concat('%', :part, '%') group by c.sessionId order by max(c.dateSent) desc")
    List<String> findDistinctSessionIdsContaining (@Param("part") String part);
    
    @Query("select c from ChatMessage c where c.sessionId = :sessionId order by c.dateSent desc")
    List<ChatMessage> findBySessionIdOrderByDateSentDesc (String sessionId);

    @Query("select c.sessionId from ChatMessage c group by c.sessionId order by max(c.dateSent) desc")
    List<String> findAllDistinctSessionIdsOrderedByLastMessageDate ();
}
