package org.compedia.chat.controllers;

import org.compedia.CompediaApplication;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.chat.dto.MessageDTO;
import org.compedia.chat.entities.ChatMessage;
import org.compedia.chat.repositories.ChatMessageRepository;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;

import java.time.LocalDateTime;

@Slf4j
@Controller
@RequiredArgsConstructor
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class MessageController {
    private final SimpMessagingTemplate messagingTemplate;
    private final ChatMessageRepository chatMessageRepository;
    
    @MessageMapping("/chat")
    public MessageDTO send (MessageDTO message, @Header("SESSION_ID") String sessionId) {
        LocalDateTime dateSent = message.dateSent();
        if (dateSent == null) {
            dateSent = LocalDateTime.now(CompediaApplication.ZONE_ID);
        }
        
        ChatMessage chatMessage = new ChatMessage(sessionId, message.senderId(), message.content(), dateSent);
        ChatMessage saved = chatMessageRepository.save(chatMessage);
        
        SimpMessageHeaderAccessor headerAccessor = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
        headerAccessor.setSessionId(sessionId);
        headerAccessor.setLeaveMutable(true);
        
        MessageDTO toSend = new MessageDTO(saved.getSenderId(), saved.getContent(), saved.getDateSent());
        
        log.info("Sending message to session {}: {}", sessionId, toSend);
        
        messagingTemplate.convertAndSendToUser(
          sessionId, "/queue/messages", toSend, headerAccessor.getMessageHeaders());
        return toSend;
    }
}
