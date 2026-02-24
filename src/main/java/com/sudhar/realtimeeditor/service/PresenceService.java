package com.sudhar.realtimeeditor.service;

import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PresenceService {

    // docId -> active usernames
    private final Map<Long, Set<String>> activeUsers = new ConcurrentHashMap<>();

    public void join(Long docId, String username) {

        activeUsers
                .computeIfAbsent(docId, k -> ConcurrentHashMap.newKeySet())
                .add(username);
    }

    public void leave(Long docId, String username) {

        Set<String> users = activeUsers.get(docId);

        if (users != null) {
            users.remove(username);
        }
    }

    public Set<String> getUsers(Long docId) {

        return activeUsers.getOrDefault(
                docId,
                Collections.emptySet()
        );
    }
}