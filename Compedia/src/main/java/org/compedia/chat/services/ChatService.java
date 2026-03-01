package org.compedia.chat.services;

import lombok.RequiredArgsConstructor;
import org.compedia.chat.dto.ChatSessionInfo;
import org.compedia.chat.dto.MessageDTO;
import org.compedia.chat.repositories.ChatMessageRepository;
import org.compedia.security.authentication.entities.User;
import org.compedia.security.authentication.repositories.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ChatService {
    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    
    public List<ChatSessionInfo> getChatSessionsForUser (String userId) {
        List<String> userSessions = chatMessageRepository.findDistinctSessionIdsContaining(userId);
        return userSessions.stream().map(sessionId -> {
            Optional<User> corespondent = userRepository.findFirstById(
              (sessionId.replace(userId, "").replace("_", "")));
            
            if (corespondent.isEmpty()) {
                return null;
            }
            
            String corespondentName = corespondent.get().getName();
            
            return new ChatSessionInfo(corespondentName, sessionId);
        }).filter(Objects::nonNull).toList();
    }
    
    public List<MessageDTO> getChatHistoryForSession (String sessionId) {
        return chatMessageRepository
          .findBySessionIdOrderByDateSentDesc(sessionId)
          .stream()
          .map(MessageDTO::fromEntity)
          .toList();
    }
    
    public List<String> getAllChatSessions () {
        return chatMessageRepository.findAllDistinctSessionIdsOrderedByLastMessageDate();
    }
    
}

