package org.compedia.chat.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.chat.dto.ChatSessionInfo;
import org.compedia.chat.dto.MessageDTO;
import org.compedia.chat.services.ChatService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class ChatSessionResolver {
    private final ChatService chatService;
    
    @QueryMapping
    public List<ChatSessionInfo> chatSessions (@Argument String userId) {
        return chatService.getChatSessionsForUser(userId);
    }
    
    @QueryMapping
    public List<MessageDTO> chatHistory (@Argument String sessionId) {
        return chatService.getChatHistoryForSession(sessionId);
    }
    
    //TODO delete in production, only for testing
    @QueryMapping
    public List<String> allChatSessions(){
        return chatService.getAllChatSessions();
    }
    
}
