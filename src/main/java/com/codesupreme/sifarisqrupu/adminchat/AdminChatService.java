package com.codesupreme.sifarisqrupu.adminchat;

import com.codesupreme.sifarisqrupu.dao.chat.ChatRepository;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminChatService {
    private final ChatRepository chats;
    private final AdminChatDirectory users;
    public AdminChatService(ChatRepository chats, AdminChatDirectory users) {
        this.chats = chats; this.users = users;
    }
    @Transactional(readOnly = true)
    public Map<String, Object> feed(String group) {
        return feed(group, null, null, 52);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> feed(String group, Long beforeId, Long afterId, int limit) {
        if (limit < 1 || limit > 100 || (beforeId != null && beforeId <= 0)
                || (afterId != null && afterId <= 0) || (beforeId != null && afterId != null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Yanlış mesaj səhifəsi.");
        }
        List<String> ids = switch(group) {
            case "orders" -> List.of("0", "1");
            case "moto" -> List.of("1");
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Yanlış çat bölməsi.");
        };
        var page = PageRequest.of(0, limit + 1);
        // One indexed seek per group avoids sorting the entire combined conversation.
        var messages = new ArrayList<AdminChatMessage>();
        for (String id : ids) {
            var singleGroup = List.of(id);
            if (afterId != null) {
                messages.addAll(chats.findAdminAfter(singleGroup, afterId, page));
            } else if (beforeId != null) {
                messages.addAll(chats.findAdminBefore(singleGroup, beforeId, page));
            } else {
                messages.addAll(chats.findAdminLatest(singleGroup, page));
            }
        }
        Comparator<AdminChatMessage> order = Comparator.comparing(AdminChatMessage::id);
        messages.sort(afterId == null ? order.reversed() : order);
        boolean hasMore = messages.size() > limit;
        if (hasMore) messages.subList(limit, messages.size()).clear();
        if (afterId == null) Collections.reverse(messages);
        var seen = new LinkedHashSet<Long>();
        for(var message: messages) if(message.isSeenIds() != null) for(String raw: message.isSeenIds()) {
            try { long id = Long.parseLong(raw); if(id > 0) seen.add(id); } catch(RuntimeException ignored) {}
        }
        var profiles = new LinkedHashMap<String, Object>();
        var batch = new ArrayList<>(seen);
        for(int offset = 0; offset < batch.size(); offset += 200) {
            for(var user: users.profiles(batch.subList(offset, Math.min(offset + 200, batch.size())))) {
                String photo = user.photos() == null || user.photos().isEmpty() ? "" : Objects.toString(user.photos().get(0), "");
                profiles.put(user.id().toString(), Map.of("id", user.id(), "name", Objects.toString(user.name(), "İstifadəçi"), "photo", photo));
            }
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("messages", messages);
        result.put("profiles", profiles);
        result.put("pagination", true);
        result.put("hasMore", hasMore);
        result.put("nextBeforeId", messages.isEmpty() ? null : messages.get(0).id());
        result.put("nextAfterId", messages.isEmpty() ? null : messages.get(messages.size() - 1).id());
        return result;
    }
}
