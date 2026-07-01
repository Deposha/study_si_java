package ru.otp;

import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.otp.api.AdminHandler;
import ru.otp.api.ApiSupport;
import ru.otp.api.AuthHandler;
import ru.otp.api.OtpHandler;
import ru.otp.config.AppConfig;
import ru.otp.dao.OtpCodeDao;
import ru.otp.dao.OtpConfigDao;
import ru.otp.dao.UserDao;
import ru.otp.db.ConnectionFactory;
import ru.otp.db.DatabaseInitializer;
import ru.otp.service.AuthService;
import ru.otp.service.EmailNotificationService;
import ru.otp.service.FileNotificationService;
import ru.otp.service.OtpExpirationJob;
import ru.otp.service.OtpService;
import ru.otp.service.PasswordHasher;
import ru.otp.service.SmsNotificationService;
import ru.otp.service.TelegramNotificationService;
import ru.otp.service.TokenService;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.Executors;

public final class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        AppConfig config = AppConfig.load();
        ConnectionFactory connectionFactory = new ConnectionFactory(config);
        new DatabaseInitializer(connectionFactory).initialize();

        UserDao userDao = new UserDao(connectionFactory);
        OtpConfigDao otpConfigDao = new OtpConfigDao(connectionFactory);
        OtpCodeDao otpCodeDao = new OtpCodeDao(connectionFactory);
        PasswordHasher hasher = new PasswordHasher();
        TokenService tokenService = new TokenService(config.get("token.secret"), config.getLong("token.ttl.minutes"));
        AuthService authService = new AuthService(userDao, hasher, tokenService);
        OtpService otpService = new OtpService(
                otpCodeDao,
                otpConfigDao,
                userDao,
                hasher,
                List.of(
                        new FileNotificationService(),
                        new EmailNotificationService(),
                        new SmsNotificationService(),
                        new TelegramNotificationService()
                )
        );

        ApiSupport api = new ApiSupport(tokenService);
        HttpServer server = HttpServer.create(new InetSocketAddress(config.getInt("server.port")), 0);
        server.createContext("/api/auth", new AuthHandler(api, authService)::handle);
        server.createContext("/api/admin", new AdminHandler(api, otpConfigDao, userDao)::handle);
        server.createContext("/api/otp", new OtpHandler(api, otpService)::handle);
        server.setExecutor(Executors.newFixedThreadPool(12));
        server.start();

        new OtpExpirationJob(otpService, config.getLong("otp.expiration.scan.seconds")).start();
        logger.info("OTP service started on port {}", config.getInt("server.port"));
    }
}
