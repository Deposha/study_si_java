package ru.otp.service;

import ru.otp.model.User;

public interface NotificationService {
    String channel();

    void send(User user, String code);
}
