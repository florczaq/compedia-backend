package org.compedia.chat.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "chat_messages", schema = "chat_schema")
@NoArgsConstructor
@SuppressWarnings("JpaDataSourceORMInspection")
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Integer id;

    @Column(name = "session_id", length = 73, nullable = false)
    private String sessionId;

    @Column(name = "sender_id", length = 36, nullable = false)
    private String senderId;

    // Not @Lob: on PostgreSQL that is an oid large object, which can't be read outside a transaction
    @Column(name = "content", nullable = false, columnDefinition = "text")
    private String content;

    @Column(name = "date_sent", nullable = false)
    private LocalDateTime dateSent;
    
    public ChatMessage(String sessionId, String senderId, String content, LocalDateTime dateSent) {
        this.sessionId = sessionId;
        this.senderId = senderId;
        this.content = content;
        this.dateSent = dateSent;
    }
}


