package org.compedia.chat.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "chat_messages", schema = "chat_schema")
@NoArgsConstructor
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Integer id;
    @Column(name = "session_id", length = 73, nullable = false)
    private String sessionId;
    @Column(name = "sender_id", length = 36, nullable = false)
    private String senderId;
    @Column(name = "content", length = 5000, nullable = false)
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
