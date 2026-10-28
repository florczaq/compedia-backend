package org.compedia.chat.services;

import org.compedia.chat.dto.ChatSessionInfo;
import org.compedia.chat.entities.ChatMessage;
import org.compedia.chat.repositories.ChatMessageRepository;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.ForbiddenOperationException;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.users.entities.User;
import org.compedia.users.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatServiceTest {
    private static final String ALICE = "d33fc0ba-4882-49fb-a0b0-630169c7d815";
    private static final String BOB = "6b960102-d4f9-41ca-911d-7344f396dc08";

    private ChatMessageRepository repository;
    private UserRepository userRepository;
    private ChatService service;

    @BeforeEach
    void setUp() {
        repository = mock(ChatMessageRepository.class);
        userRepository = mock(UserRepository.class);
        service = new ChatService(repository, userRepository);
    }

    @DisplayName("Should build the same session id whoever opens the conversation")
    @Test
    void sessionIdIsCanonical() {
        assertEquals(ChatSessionId.of(ALICE, BOB), ChatSessionId.of(BOB, ALICE));
        assertEquals(BOB + "_" + ALICE, ChatSessionId.of(ALICE, BOB));
    }

    @DisplayName("Should only treat well-formed ids of two different users as sessions")
    @Test
    void parsesParticipants() {
        assertEquals(List.of(BOB, ALICE), ChatSessionId.participants(BOB + "_" + ALICE));
        assertEquals(List.of(), ChatSessionId.participants(ALICE + "_" + ALICE));
        assertEquals(List.of(), ChatSessionId.participants(ALICE));
        assertEquals(List.of(), ChatSessionId.participants("a_b_c"));
        assertEquals(List.of(), ChatSessionId.participants(null));
    }

    @DisplayName("Should return the history only to a participant")
    @Test
    void historyIsForParticipantsOnly() throws Exception {
        String session = ChatSessionId.of(ALICE, BOB);
        when(repository.findBySessionIdOrderByDateSentDesc(session))
            .thenReturn(List.of(new ChatMessage(session, ALICE, "Hi", LocalDateTime.now())));

        assertEquals(1, service.getChatHistoryForSession(session, BOB).size());
        assertThrows(ForbiddenOperationException.class, () -> service.getChatHistoryForSession(session, "mallory"));
        assertThrows(ForbiddenOperationException.class, () -> service.getChatHistoryForSession("not-a-session", ALICE));
    }

    @DisplayName("Should list the caller's sessions with the other participant's name")
    @Test
    void listsSessionsWithCorespondent() {
        String session = ChatSessionId.of(ALICE, BOB);
        when(repository.findDistinctSessionIdsContaining(ALICE)).thenReturn(List.of(session));
        when(userRepository.findFirstById(BOB)).thenReturn(Optional.of(new User().setId(BOB).setName("Bob")));

        assertEquals(List.of(new ChatSessionInfo("Bob", session, null)), service.getChatSessionsForUser(ALICE));
    }

    @DisplayName("Should return the canonical session with another user, and refuse yourself or an unknown user")
    @Test
    void sessionWith() throws Exception {
        when(userRepository.findFirstById(ALICE)).thenReturn(Optional.of(new User().setId(ALICE).setName("Alice")));
        when(userRepository.findFirstById(BOB)).thenReturn(Optional.of(new User().setId(BOB).setName("Bob")));
        when(userRepository.findFirstById("ghost")).thenReturn(Optional.empty());

        assertEquals(new ChatSessionInfo("Bob", ChatSessionId.of(ALICE, BOB), null), service.getSessionWith(ALICE, BOB));
        assertEquals(new ChatSessionInfo("Alice", ChatSessionId.of(ALICE, BOB), null), service.getSessionWith(BOB, ALICE));
        assertThrows(IllegalArgumentCustomException.class, () -> service.getSessionWith(ALICE, ALICE));
        assertThrows(EntityNotFoundException.class, () -> service.getSessionWith(ALICE, "ghost"));
    }
}
