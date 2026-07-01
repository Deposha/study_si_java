package ru.otp.service;

import ru.otp.dao.UserDao;
import ru.otp.model.Role;
import ru.otp.model.User;

public final class AuthService {
    private final UserDao userDao;
    private final PasswordHasher passwordHasher;
    private final TokenService tokenService;

    public AuthService(UserDao userDao, PasswordHasher passwordHasher, TokenService tokenService) {
        this.userDao = userDao;
        this.passwordHasher = passwordHasher;
        this.tokenService = tokenService;
    }

    public User register(String login, String password, Role role, String email, String phone, String telegramChatId) {
        if (login == null || login.isBlank() || password == null || password.length() < 6) {
            throw new IllegalArgumentException("Login is required and password must contain at least 6 characters");
        }
        if (role == Role.ADMIN && userDao.adminExists()) {
            throw new IllegalArgumentException("Admin already exists");
        }
        return userDao.create(login, passwordHasher.hash(password), role, email, phone, telegramChatId);
    }

    public String login(String login, String password) {
        User user = userDao.findByLogin(login)
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
        if (!passwordHasher.matches(password, user.passwordHash())) {
            throw new IllegalArgumentException("Invalid credentials");
        }
        return tokenService.issue(user.id(), user.role());
    }
}
