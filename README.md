# OTP Service

Backend-сервис для защиты операций одноразовыми кодами. Проект реализован на Java 17, Maven, PostgreSQL 17 и JDBC.

## Возможности

1. Регистрация и вход пользователей;
2. Две роли: ADMIN и USER;
3. запрет регистрации второго администратора;
4. HMAC-токены с ограниченным сроком действия;
5. Настройка длины и времени жизни OTP-кода администратором;
6. Генерация OTP для операции;
7. Отправка кода через FILE, EMAIL, SMS, TELEGRAM;
8. Валидация OTP и перевод кода в статус USED;
9. фоновый перевод просроченных кодов в статус EXPIRE;
10. удаление пользователей вместе с их OTP-кодами.

## Запуск

1. Установить Java 17 и Maven.
2. Запустить PostgreSQL 17:
3. docker compose up -d
4. Собрать и запустить приложение:

mvn clean package
java -jar target/otp-service-1.0.0.jar

Сервис стартует на http://localhost:8080. При запуске автоматически создаются таблицы из schema.sql.

### Регистрация

POST /api/auth/register
Content-Type: application/json

{
  "login": "admin",
  "password": "secret123",
  "role": "ADMIN",
  "email": "admin@example.com",
  "phone": "79990000000",
  "telegramChatId": "123456789"
}

### Вход

POST /api/auth/login
Content-Type: application/json

{
  "login": "admin",
  "password": "secret123"
}

Ответ содержит токен:
{
  "token": "...",
  "tokenType": "Bearer"
}


### Настройка OTP

Доступно только администратору.

PUT /api/admin/otp-config
Authorization: Bearer TOKEN
Content-Type: application/json
{
  "codeLength": 6,
  "ttlSeconds": 300
}

Получить текущую настройку:
GET /api/admin/otp-config
Authorization: Bearer TOKEN


### Пользователи

GET /api/admin/users
Authorization: Bearer TOKEN

DELETE /api/admin/users/2
Authorization: Bearer TOKEN

Администраторы в списке не возвращаются и удалить администратора через этот endpoint нельзя.

### Генерация OTP

POST /api/otp/generate
Authorization: Bearer TOKEN
Content-Type: application/json
{
  "operationId": "transfer-100",
  "channel": "FILE"
}

Поддерживаемые каналы: FILE, EMAIL, SMS, TELEGRAM.

Канал FILE сохраняет код в файл otp-codes.txt в корне запуска приложения. Это удобно для проверки без внешних сервисов.

### Валидация OTP

POST /api/otp/validate
Authorization: Bearer TOKEN
Content-Type: application/json
{
  "operationId": "transfer-100",
  "code": "123456"
}

Ответ:
{
  "valid": true
}

После успешной проверки код получает статус USED.

## Каналы отправки

Email
Настройки находятся в src/main/resources/email.properties.

SMS
Настройки находятся в src/main/resources/sms.properties.

Telegram
Настройки находятся в src/main/resources/telegram.properties.

## База данных

Таблицы:

users -- хранит логин, хеш пароля, роль и контакты;
otp_config -- хранит единственную строку настройки OTP;
otp_codes -- хранит OTP-коды, операцию, срок действия и статус.

Статусы OTP: ACTIVE, EXPIRED, USED.
