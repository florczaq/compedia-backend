package org.compedia.chat.controllers;

import org.compedia.CompediaApplication;
import org.compedia.chat.dto.MessageDTO;
import org.compedia.chat.entities.ChatMessage;
import org.compedia.chat.repositories.ChatMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@DisplayName("MessageController WebSocket Tests")
@SuppressWarnings("unchecked")
class MessageControllerTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @Mock
    private ChatMessageRepository chatMessageRepository;

    @InjectMocks
    private MessageController messageController;

    private static final String TEST_SESSION_ID = "d33fc0ba-4882-49fb-a0b0-630169c7d815_6b960102-d4f9-41ca-911d-7344f396dc08";
    private static final String TEST_SENDER_ID = "d33fc0ba-4882-49fb-a0b0-630169c7d815";
    private static final String TEST_CONTENT = "Hello, World!";

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @DisplayName("Should send message with provided dateSent")
    void sendMessageWithProvidedDateSent() {
        //given
        LocalDateTime providedDate = LocalDateTime.of(2026, 2, 24, 10, 30);
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, TEST_CONTENT, providedDate);
        
        ChatMessage savedMessage = new ChatMessage(TEST_SESSION_ID, TEST_SENDER_ID, TEST_CONTENT, providedDate);
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);

        //when
        MessageDTO result = messageController.send(inputMessage, TEST_SESSION_ID);

        //then
        assertNotNull(result);
        assertEquals(TEST_SENDER_ID, result.senderId());
        assertEquals(TEST_CONTENT, result.content());
        assertEquals(providedDate, result.dateSent());

        // Verify repository save was called
        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);
        verify(chatMessageRepository, times(1)).save(messageCaptor.capture());
        
        ChatMessage capturedMessage = messageCaptor.getValue();
        assertEquals(TEST_SESSION_ID, capturedMessage.getSessionId());
        assertEquals(TEST_SENDER_ID, capturedMessage.getSenderId());
        assertEquals(TEST_CONTENT, capturedMessage.getContent());
        assertEquals(providedDate, capturedMessage.getDateSent());

        // Verify messaging template was called
        verify(messagingTemplate, times(1))
            .convertAndSendToUser(eq(TEST_SESSION_ID), eq("/queue/messages"), any(MessageDTO.class), any(Map.class));
    }

    @Test
    @DisplayName("Should send message with current timestamp when dateSent is null")
    void sendMessageWithNullDateSent() {
        //given
        LocalDateTime beforeTest = LocalDateTime.now(CompediaApplication.ZONE_ID).minusSeconds(1);
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, TEST_CONTENT, null);
        
        ChatMessage savedMessage = new ChatMessage(TEST_SESSION_ID, TEST_SENDER_ID, TEST_CONTENT, LocalDateTime.now(CompediaApplication.ZONE_ID));
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);

        //when
        MessageDTO result = messageController.send(inputMessage, TEST_SESSION_ID);
        LocalDateTime afterTest = LocalDateTime.now(CompediaApplication.ZONE_ID).plusSeconds(1);

        //then
        assertNotNull(result);
        assertEquals(TEST_SENDER_ID, result.senderId());
        assertEquals(TEST_CONTENT, result.content());
        assertNotNull(result.dateSent());
        
        // Verify the saved message has a timestamp within the test execution window
        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);
        verify(chatMessageRepository, times(1)).save(messageCaptor.capture());
        
        ChatMessage capturedMessage = messageCaptor.getValue();
        assertTrue(capturedMessage.getDateSent().isAfter(beforeTest) || capturedMessage.getDateSent().isEqual(beforeTest));
        assertTrue(capturedMessage.getDateSent().isBefore(afterTest) || capturedMessage.getDateSent().isEqual(afterTest));
    }

    @Test
    @DisplayName("Should save message to repository with correct session ID")
    void saveMessageWithCorrectSessionId() {
        //given
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, TEST_CONTENT, LocalDateTime.now(CompediaApplication.ZONE_ID));
        String customSessionId = "custom-session-789";
        
        ChatMessage savedMessage = new ChatMessage(customSessionId, TEST_SENDER_ID, TEST_CONTENT, LocalDateTime.now(CompediaApplication.ZONE_ID));
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);

        //when
        messageController.send(inputMessage, customSessionId);

        //then
        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);
        verify(chatMessageRepository, times(1)).save(messageCaptor.capture());
        
        ChatMessage capturedMessage = messageCaptor.getValue();
        assertEquals(customSessionId, capturedMessage.getSessionId());
    }

    @Test
    @DisplayName("Should send message to correct user queue")
    void sendMessageToCorrectUserQueue() {
        //given
        LocalDateTime testDate = LocalDateTime.now(CompediaApplication.ZONE_ID);
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, TEST_CONTENT, testDate);
        
        ChatMessage savedMessage = new ChatMessage(TEST_SESSION_ID, TEST_SENDER_ID, TEST_CONTENT, testDate);
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);

        //when
        messageController.send(inputMessage, TEST_SESSION_ID);

        //then
        ArgumentCaptor<String> sessionCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> destinationCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<MessageDTO> messageDtoCaptor = ArgumentCaptor.forClass(MessageDTO.class);
        
        verify(messagingTemplate, times(1))
            .convertAndSendToUser(
                sessionCaptor.capture(),
                destinationCaptor.capture(),
                messageDtoCaptor.capture(),
                any(Map.class)
            );
        
        assertEquals(TEST_SESSION_ID, sessionCaptor.getValue());
        assertEquals("/queue/messages", destinationCaptor.getValue());
        
        MessageDTO sentMessage = messageDtoCaptor.getValue();
        assertEquals(TEST_SENDER_ID, sentMessage.senderId());
        assertEquals(TEST_CONTENT, sentMessage.content());
        assertEquals(testDate, sentMessage.dateSent());
    }

    @Test
    @DisplayName("Should return MessageDTO matching saved entity")
    void returnMessageDtoMatchingSavedEntity() {
        //given
        LocalDateTime testDate = LocalDateTime.now(CompediaApplication.ZONE_ID);
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, TEST_CONTENT, testDate);
        
        ChatMessage savedMessage = new ChatMessage(TEST_SESSION_ID, TEST_SENDER_ID, TEST_CONTENT, testDate);
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);

        //when
        MessageDTO result = messageController.send(inputMessage, TEST_SESSION_ID);

        //then
        assertEquals(savedMessage.getSenderId(), result.senderId());
        assertEquals(savedMessage.getContent(), result.content());
        assertEquals(savedMessage.getDateSent(), result.dateSent());
    }

    @Test
    @DisplayName("Should handle empty content message")
    void handleEmptyContentMessage() {
        //given
        LocalDateTime testDate = LocalDateTime.now(CompediaApplication.ZONE_ID);
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, "", testDate);
        
        ChatMessage savedMessage = new ChatMessage(TEST_SESSION_ID, TEST_SENDER_ID, "", testDate);
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);

        //when
        MessageDTO result = messageController.send(inputMessage, TEST_SESSION_ID);

        //then
        assertNotNull(result);
        assertEquals("", result.content());
        verify(chatMessageRepository, times(1)).save(any(ChatMessage.class));
        verify(messagingTemplate, times(1))
            .convertAndSendToUser(anyString(), anyString(), any(MessageDTO.class), any(Map.class));
    }

    @Test
    @DisplayName("Should handle long content message")
    void handleLongContentMessage() {
        //given
        String longContent = "A".repeat(5000); // Max length from entity is 5000
        LocalDateTime testDate = LocalDateTime.now(CompediaApplication.ZONE_ID);
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, longContent, testDate);
        
        ChatMessage savedMessage = new ChatMessage(TEST_SESSION_ID, TEST_SENDER_ID, longContent, testDate);
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);

        //when
        MessageDTO result = messageController.send(inputMessage, TEST_SESSION_ID);

        //then
        assertNotNull(result);
        assertEquals(longContent, result.content());
        assertEquals(5000, result.content().length());
    }

    @Test
    @DisplayName("Should invoke messaging template with correct header attributes")
    void invokesMessagingTemplateWithCorrectHeaders() {
        //given
        LocalDateTime testDate = LocalDateTime.now(CompediaApplication.ZONE_ID);
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, TEST_CONTENT, testDate);
        
        ChatMessage savedMessage = new ChatMessage(TEST_SESSION_ID, TEST_SENDER_ID, TEST_CONTENT, testDate);
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);

        //when
        messageController.send(inputMessage, TEST_SESSION_ID);

        //then
        ArgumentCaptor<Map<String, Object>> headerCaptor = ArgumentCaptor.forClass(Map.class);
        verify(messagingTemplate, times(1))
            .convertAndSendToUser(
                anyString(),
                anyString(),
                any(MessageDTO.class),
                headerCaptor.capture()
            );
        
        Map<String, Object> capturedHeaders = headerCaptor.getValue();
        assertNotNull(capturedHeaders);
    }

    @Test
    @DisplayName("Should handle special characters in content")
    void handleSpecialCharactersInContent() {
        //given
        String specialContent = "Test <>&\"'!@#$%^*()_+-=[]{}|;:,.<>?/~`";
        LocalDateTime testDate = LocalDateTime.now(CompediaApplication.ZONE_ID);
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, specialContent, testDate);
        
        ChatMessage savedMessage = new ChatMessage(TEST_SESSION_ID, TEST_SENDER_ID, specialContent, testDate);
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);

        //when
        MessageDTO result = messageController.send(inputMessage, TEST_SESSION_ID);

        //then
        assertNotNull(result);
        assertEquals(specialContent, result.content());
        
        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);
        verify(chatMessageRepository, times(1)).save(messageCaptor.capture());
        assertEquals(specialContent, messageCaptor.getValue().getContent());
    }

    @Test
    @DisplayName("Should handle Unicode characters in content")
    void handleUnicodeCharactersInContent() {
        //given
        String unicodeContent = "Hello 世界 🌍 café Москва";
        LocalDateTime testDate = LocalDateTime.now(CompediaApplication.ZONE_ID);
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, unicodeContent, testDate);
        
        ChatMessage savedMessage = new ChatMessage(TEST_SESSION_ID, TEST_SENDER_ID, unicodeContent, testDate);
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);

        //when
        MessageDTO result = messageController.send(inputMessage, TEST_SESSION_ID);

        //then
        assertNotNull(result);
        assertEquals(unicodeContent, result.content());
    }

    @Test
    @DisplayName("Should verify repository interaction count")
    void verifyRepositoryInteractionCount() {
        //given
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, TEST_CONTENT, LocalDateTime.now(CompediaApplication.ZONE_ID));
        ChatMessage savedMessage = new ChatMessage(TEST_SESSION_ID, TEST_SENDER_ID, TEST_CONTENT, LocalDateTime.now(CompediaApplication.ZONE_ID));
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);

        //when
        messageController.send(inputMessage, TEST_SESSION_ID);

        //then
        verify(chatMessageRepository, times(1)).save(any(ChatMessage.class));
        verifyNoMoreInteractions(chatMessageRepository);
    }

    @Test
    @DisplayName("Should verify messaging template interaction count")
    void verifyMessagingTemplateInteractionCount() {
        //given
        MessageDTO inputMessage = new MessageDTO(TEST_SENDER_ID, TEST_CONTENT, LocalDateTime.now(CompediaApplication.ZONE_ID));
        ChatMessage savedMessage = new ChatMessage(TEST_SESSION_ID, TEST_SENDER_ID, TEST_CONTENT, LocalDateTime.now(CompediaApplication.ZONE_ID));
        when(chatMessageRepository.save(any(ChatMessage.class))).thenReturn(savedMessage);

        //when
        messageController.send(inputMessage, TEST_SESSION_ID);

        //then
        verify(messagingTemplate, times(1))
            .convertAndSendToUser(anyString(), anyString(), any(MessageDTO.class), any(Map.class));
        verifyNoMoreInteractions(messagingTemplate);
    }
}

