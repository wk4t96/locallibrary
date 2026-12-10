package com.example.library.service;

import com.example.library.model.SystemLogModel;
import com.example.library.repository.SystemLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SystemLogService {

    @Autowired
    private SystemLogRepository systemLogRepository;

    @Autowired
    @org.springframework.context.annotation.Lazy
    private UserService userService;

    @Transactional
    public void log(String logType, String operation, String details) {
        log(logType, operation, details, null);
    }

    @Transactional
    public void log(String logType, String operation, String details, String overrideUsername) {
        String adminUsername = overrideUsername;
        if (adminUsername == null) {
            adminUsername = userService.getUsername();
        }
        if (adminUsername == null || adminUsername.isEmpty()) {
            adminUsername = "System";
        }
        // Limit logs to 25 per type
        long count = systemLogRepository.countByLogType(logType);
        if (count >= 25) {
            SystemLogModel oldest = systemLogRepository.findTopByLogTypeOrderByCreatedAtAsc(logType);
            if (oldest != null) {
                systemLogRepository.delete(oldest);
            }
        }

        SystemLogModel log = new SystemLogModel(logType, operation, details, adminUsername);
        systemLogRepository.save(log);
    }
}
