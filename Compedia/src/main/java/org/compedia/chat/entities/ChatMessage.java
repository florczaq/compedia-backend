package org.compedia.chat.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "chat_messages", schema = "chat_schema")
public class ChatMessage {
    @Id
    @Column(name = "id", length = 7, nullable = false, updatable = false)
    private int id;
    @Column(name = "session_id", length = 73, nullable = false)
    private String sessionId;
    @Column(name = "sender_id", length = 36, nullable = false)
    private String senderId;
    @Column(name = "content", length = 5000, nullable = false)
    private String content;
    @Column(name = "date_sent", nullable = false)
    private LocalDateTime dateSent;
    
}
