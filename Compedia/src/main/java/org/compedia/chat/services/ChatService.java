package org.compedia.chat.services;

import lombok.RequiredArgsConstructor;
import org.compedia.chat.dto.ChatSessionInfo;
import org.compedia.chat.dto.MessageDTO;
import org.compedia.chat.repositories.ChatMessageRepository;
import org.compedia.common.exceptions.EntityNotFoundException;
import org.compedia.common.exceptions.ForbiddenOperationException;
import org.compedia.common.exceptions.IllegalArgumentCustomException;
import org.compedia.users.entities.User;
import org.compedia.users.repositories.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ChatService {
    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;

    public List<ChatSessionInfo> getChatSessionsForUser (String userId) {
        return chatMessageRepository.findDistinctSessionIdsContaining(userId).stream()
          .filter(sessionId -> ChatSessionId.isParticipant(sessionId, userId))
          .map(sessionId -> {
              String corespondentId = ChatSessionId.participants(sessionId).stream()
                .filter(id -> !id.equals(userId)).findFirst().orElse(null);
              if (corespondentId == null) return null;
              return userRepository.findFirstById(corespondentId)
                .map(corespondent -> new ChatSessionInfo(corespondent.getName(), sessionId, lastMessage(sessionId)))
                .orElse(null);
          })
          .filter(Objects::nonNull)
          .toList();
    }

    public List<MessageDTO> getChatHistoryForSession (String sessionId, String callerId) throws ForbiddenOperationException {
        requireParticipant(sessionId, callerId);
        return chatMessageRepository
          .findBySessionIdOrderByDateSentDesc(sessionId)
          .stream()
          .map(MessageDTO::fromEntity)
          .toList();
    }

    /**
     * The one conversation between the caller and {@code otherUserId}, whether or not it has messages yet.
     */
    public ChatSessionInfo getSessionWith (String callerId, String otherUserId)
      throws EntityNotFoundException, IllegalArgumentCustomException {
        if (callerId.equals(otherUserId)) {
            throw new IllegalArgumentCustomException("You can't chat with yourself");
        }
        User other = userRepository.findFirstById(otherUserId)
          .orElseThrow(() -> new EntityNotFoundException("User with id: [" + otherUserId + "] does not exist."));
        String sessionId = ChatSessionId.of(callerId, otherUserId);
        return new ChatSessionInfo(other.getName(), sessionId, lastMessage(sessionId));
    }

    private MessageDTO lastMessage (String sessionId) {
        return chatMessageRepository.findFirstBySessionIdOrderByDateSentDesc(sessionId)
          .map(MessageDTO::fromEntity)
          .orElse(null);
    }

    public void requireParticipant (String sessionId, String userId) throws ForbiddenOperationException {
        if (!ChatSessionId.isParticipant(sessionId, userId)) {
            throw new ForbiddenOperationException("You are not a participant of this chat session");
        }
    }

}
