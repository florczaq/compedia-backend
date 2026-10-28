package org.compedia.chat.controllers;

import org.compedia.chat.dto.MessageDTO;
import org.compedia.chat.entities.ChatMessage;
import org.compedia.chat.repositories.ChatMessageRepository;
import org.compedia.chat.services.ChatService;
import org.compedia.chat.services.ChatSessionId;
import org.compedia.common.exceptions.ForbiddenOperationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.security.Principal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("MessageController WebSocket Tests")
class MessageControllerTest {
    private static final String ALICE = "d33fc0ba-4882-49fb-a0b0-630169c7d815";
    private static final String BOB = "6b960102-d4f9-41ca-911d-7344f396dc08";
    private static final String SESSION = ChatSessionId.of(ALICE, BOB);

    private SimpMessagingTemplate messagingTemplate;
    private ChatMessageRepository repository;
    private MessageController controller;

    @BeforeEach
    void setUp() {
        messagingTemplate = mock(SimpMessagingTemplate.class);
        repository = mock(ChatMessageRepository.class);
        controller = new MessageController(messagingTemplate, repository, new ChatService(repository, null));
        when(repository.save(any(ChatMessage.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static Principal user(String id) {
        return () -> id;
    }

    @DisplayName("Should save the message as the authenticated user, ignoring the senderId in the body")
    @Test
    void usesAuthenticatedSender() throws Exception {
        controller.send(new MessageDTO("someone-else", "Hello", null, null), SESSION, user(ALICE));

        var saved = ArgumentCaptor.forClass(ChatMessage.class);
        verify(repository).save(saved.capture());
        assertEquals(ALICE, saved.getValue().getSenderId());
        assertEquals(SESSION, saved.getValue().getSessionId());
        assertEquals("Hello", saved.getValue().getContent());
        assertNotNull(saved.getValue().getDateSent());
    }

    @DisplayName("Should deliver the message to both participants on their user queue")
    @Test
    void deliversToBothParticipants() throws Exception {
        LocalDateTime sent = LocalDateTime.of(2026, 2, 24, 10, 30);

        controller.send(new MessageDTO(null, "Hi Bob", sent, null), SESSION, user(ALICE));

        var dto = ArgumentCaptor.forClass(MessageDTO.class);
        verify(messagingTemplate).convertAndSendToUser(eq(ALICE), eq("/queue/messages"), dto.capture());
        verify(messagingTemplate).convertAndSendToUser(eq(BOB), eq("/queue/messages"), any(MessageDTO.class));
        assertEquals(new MessageDTO(ALICE, "Hi Bob", sent, SESSION), dto.getValue());
    }

    @DisplayName("Should refuse a message to a conversation the user is not part of")
    @Test
    void refusesNonParticipant() {
        assertThrows(ForbiddenOperationException.class,
            () -> controller.send(new MessageDTO(ALICE, "Hi", null, null), SESSION, user("mallory")));
        assertThrows(ForbiddenOperationException.class,
            () -> controller.send(new MessageDTO(ALICE, "Hi", null, null), "not-a-session", user(ALICE)));

        verify(repository, never()).save(any());
        verify(messagingTemplate, never()).convertAndSendToUser(any(), any(), any());
    }

    @DisplayName("Should not deliver anything when saving fails")
    @Test
    void doesNotDeliverWhenSaveFails() {
        when(repository.save(any(ChatMessage.class))).thenThrow(new RuntimeException("Database error"));

        assertThrows(RuntimeException.class,
            () -> controller.send(new MessageDTO(null, "Hi", null, null), SESSION, user(ALICE)));

        verify(messagingTemplate, never()).convertAndSendToUser(any(), any(), any());
    }

    @DisplayName("Should keep unicode and special characters intact")
    @Test
    void keepsContentIntact() throws Exception {
        String content = "Test 世界 🌍 <>&\"'";

        controller.send(new MessageDTO(null, content, null, null), SESSION, user(BOB));

        verify(repository).save(org.mockito.ArgumentMatchers.argThat(message -> message.getContent().equals(content)));
    }
}
