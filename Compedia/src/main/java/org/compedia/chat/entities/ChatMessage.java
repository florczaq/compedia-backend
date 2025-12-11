package org.compedia.chat.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

@Entity
public class ChatMessage {
    @Id
    private String id;
    private String session_id;
    private String senderId;
    private String content;
    private LocalDateTime dateSent;
    
}
