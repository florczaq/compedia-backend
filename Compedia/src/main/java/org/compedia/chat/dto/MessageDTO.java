package org.compedia.chat.dto;


import lombok.NonNull;
import org.compedia.chat.entities.ChatMessage;

import java.time.LocalDateTime;
import java.util.List;

public record MessageDTO(String senderId, String content, LocalDateTime dateSent) {
    public static List<MessageDTO> fromEntities (List<ChatMessage> history) {
        return history.stream().map(
          msg -> new MessageDTO(
            msg.getSenderId(),
            msg.getContent(),
            msg.getDateSent()
          )
        ).toList();
    }
    
    public static MessageDTO fromEntity (ChatMessage msg) {
        return new MessageDTO(
          msg.getSenderId(),
          msg.getContent(),
          msg.getDateSent()
        );
    }
    
    @Override
    @NonNull
    public String toString() {
        return "MessageDTO{" +
          "senderId='" + senderId + '\'' +
          ", content='" + content + '\'' +
          ", dateSent=" + dateSent +
          '}';
    }
}
