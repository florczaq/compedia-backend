package org.compedia.chat.controllers;

import org.compedia.chat.dto.MessageDTO;
import org.compedia.chat.entities.ChatMessage;
import org.compedia.chat.repositories.ChatMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;


@SpringBootTest
@TestPropertySource(properties = {
  "spring.datasource.url=jdbc:h2:mem:testdb",
  "spring.jpa.hibernate.ddl-auto=create-drop"
})
@DisplayName("MessageController WebSocket Integration Tests")
@SuppressWarnings("unchecked")
class MessageControllerIntegrationTest {
    
    @MockitoBean
    private ChatMessageRepository chatMessageRepository;
    
    @MockitoBean
    private SimpMessagingTemplate messagingTemplate;
    
    private MessageController messageController;
    
    private static final String TEST_SESSION_ID = "d33fc0ba-4882-49fb-a0b0-630169c7d815_6b960102-d4f9-41ca-911d-7344f396dc08";
    private static final String TEST_SENDER_ID = "d33fc0ba-4882-49fb-a0b0-630169c7d815";
    
    @BeforeEach
    void setUp () {
        messageController = new MessageController(messagingTemplate, chatMessageRepository);
    }
    
    @Test
    @DisplayName("Should handle message flow in Spring context")
    void shouldHandleMessageFlowInSpringContext () {
        // Arrange
        LocalDateTime testDate = LocalDateTime.now();
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, "Integration test message", testDate);
        
        ChatMessage savedMessage = new ChatMessage(
          TEST_SESSION_ID, TEST_SENDER_ID, "Integration test message", testDate);
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);
        
        // Act
        MessageDTO result = messageController.send(inputMessage, TEST_SESSION_ID);
        
        // Assert
        assertNotNull(result);
        assertEquals(TEST_SENDER_ID, result.senderId());
        assertEquals("Integration test message", result.content());
        assertEquals(testDate, result.dateSent());
        
        verify(chatMessageRepository, times(1)).save(any(ChatMessage.class));
        verify(messagingTemplate, times(1))
          .convertAndSendToUser(
            eq(TEST_SESSION_ID), eq("/queue/messages"), any(MessageDTO.class), any(Map.class));
    }
    
    @Test
    @DisplayName("Should handle null dateSent in Spring context")
    void shouldHandleNullDateSentInSpringContext () {
        // given
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, "Message without date", null);
        
        when(chatMessageRepository.save(any(ChatMessage.class))).thenAnswer(invocation -> {
            ChatMessage message = invocation.getArgument(0);
            assertNotNull(message.getDateSent(), "DateSent should be set before saving");
            return message;
        });
        
        // when
        MessageDTO result = messageController.send(inputMessage, TEST_SESSION_ID);
        
        // then
        assertNotNull(result);
        assertNotNull(result.dateSent(), "Result should have dateSent set");
        assertEquals("Message without date", result.content());
    }
    
    @Test
    @DisplayName("Should save messages sequentially")
    void shouldSaveMessagesSequentially () {
        // given
        LocalDateTime testDate = LocalDateTime.now();
        when(chatMessageRepository.save(any(ChatMessage.class))).thenAnswer(
          invocation -> invocation.getArgument(0));
        
        MessageDTO message1 = new MessageDTO(TEST_SENDER_ID, "First message", testDate);
        MessageDTO message2 = new MessageDTO(TEST_SENDER_ID, "Second message", testDate);
        MessageDTO message3 = new MessageDTO(TEST_SENDER_ID, "Third message", testDate);
        
        // when
        MessageDTO result1 = messageController.send(message1, TEST_SESSION_ID);
        MessageDTO result2 = messageController.send(message2, TEST_SESSION_ID);
        MessageDTO result3 = messageController.send(message3, TEST_SESSION_ID);
        
        // then
        assertNotNull(result1);
        assertNotNull(result2);
        assertNotNull(result3);
        
        assertEquals("First message", result1.content());
        assertEquals("Second message", result2.content());
        assertEquals("Third message", result3.content());
        
        verify(chatMessageRepository, times(3)).save(any(ChatMessage.class));
        verify(messagingTemplate, times(3))
          .convertAndSendToUser(anyString(), anyString(), any(MessageDTO.class), any(Map.class));
    }
    
    @Test
    @DisplayName("Should handle repository save failure gracefully")
    void shouldHandleRepositorySaveFailure () {
        // given
        LocalDateTime testDate = LocalDateTime.now();
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, "Test message", testDate);
        
        when(chatMessageRepository.save(any(ChatMessage.class)))
          .thenThrow(new RuntimeException("Database error"));
        
        // when & then
        assertThrows(
          RuntimeException.class, () -> messageController.send(inputMessage, TEST_SESSION_ID)
        );
        
        verify(chatMessageRepository, times(1)).save(any(ChatMessage.class));
        
        verify(messagingTemplate, never())
          .convertAndSendToUser(anyString(), anyString(), any(MessageDTO.class), any(Map.class));
    }
    
    @Test
    @DisplayName("Should handle different session IDs correctly")
    void shouldHandleDifferentSessionIds () {
        //given
        LocalDateTime testDate = LocalDateTime.now();
        String session1 = "session-1";
        String session2 = "session-2";
        
        when(chatMessageRepository.save(any(ChatMessage.class))).thenAnswer(
          invocation -> invocation.getArgument(0));
        
        MessageDTO message1 = new MessageDTO(TEST_SENDER_ID, "Message for session 1", testDate);
        MessageDTO message2 = new MessageDTO(TEST_SENDER_ID, "Message for session 2", testDate);
        
        //when
        MessageDTO result1 = messageController.send(message1, session1);
        MessageDTO result2 = messageController.send(message2, session2);
        
        //then
        assertNotNull(result1);
        assertNotNull(result2);
        
        verify(messagingTemplate, times(1))
          .convertAndSendToUser(eq(session1), eq("/queue/messages"), any(MessageDTO.class), any(Map.class));
        verify(messagingTemplate, times(1))
          .convertAndSendToUser(eq(session2), eq("/queue/messages"), any(MessageDTO.class), any(Map.class));
    }
    
    @Test
    @DisplayName("Should preserve message content integrity through the flow")
    void shouldPreserveMessageContentIntegrity () {
        //given
        String specialContent = "Test 世界 🌍 <>&\"'";
        LocalDateTime testDate = LocalDateTime.now();
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, specialContent, testDate);
        
        ChatMessage savedMessage = new ChatMessage(TEST_SESSION_ID, TEST_SENDER_ID, specialContent, testDate);
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);
        
        //when
        MessageDTO result = messageController.send(inputMessage, TEST_SESSION_ID);
        
        //then
        assertEquals(specialContent, result.content());
        
        // Verify the content was saved correctly
        verify(chatMessageRepository).save(argThat(message ->
          message.getContent().equals(specialContent) &&
            message.getSenderId().equals(TEST_SENDER_ID) &&
            message.getSessionId().equals(TEST_SESSION_ID)
        ));
    }
}


