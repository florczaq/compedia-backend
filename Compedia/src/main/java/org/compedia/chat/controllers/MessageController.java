package org.compedia.chat.controllers;

import org.compedia.CompediaApplication;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.chat.dto.MessageDTO;
import org.compedia.chat.entities.ChatMessage;
import org.compedia.chat.repositories.ChatMessageRepository;
import org.compedia.chat.services.ChatService;
import org.compedia.chat.services.ChatSessionId;
import org.compedia.common.exceptions.ForbiddenOperationException;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.time.LocalDateTime;

@Slf4j
@Controller
@RequiredArgsConstructor
public class MessageController {
    private final SimpMessagingTemplate messagingTemplate;
    private final ChatMessageRepository chatMessageRepository;
    private final ChatService chatService;

    /**
     * Saves the message and delivers it to both participants on {@code /user/queue/messages}. The sender is the
     * authenticated user; a {@code senderId} in the body is ignored.
     */
    @MessageMapping("/chat")
    public void send (MessageDTO message, @Header("SESSION_ID") String sessionId, Principal principal)
      throws ForbiddenOperationException {
        String senderId = principal.getName();
        chatService.requireParticipant(sessionId, senderId);

        LocalDateTime dateSent = message.dateSent();
        if (dateSent == null) {
            dateSent = LocalDateTime.now(CompediaApplication.ZONE_ID);
        }

        ChatMessage saved = chatMessageRepository.save(new ChatMessage(sessionId, senderId, message.content(), dateSent));
        MessageDTO toSend = MessageDTO.fromEntity(saved);

        log.info("Sending message to session {}: {}", sessionId, toSend);

        for (String participantId : ChatSessionId.participants(sessionId)) {
            messagingTemplate.convertAndSendToUser(participantId, "/queue/messages", toSend);
        }
    }

    /** Tells the sender, on {@code /user/queue/errors}, why a message was refused. */
    @MessageExceptionHandler(ForbiddenOperationException.class)
    @SendToUser("/queue/errors")
    public String handleForbidden (ForbiddenOperationException e) {
        return e.getMessage();
    }
}
