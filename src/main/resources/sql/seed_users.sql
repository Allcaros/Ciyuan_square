-- 测试用户种子数据
-- 密码统一为 123456，使用 BCrypt 加密
-- 哈希值由 spring-security-crypto 的 BCryptPasswordEncoder 生成

USE `square_dimension`;

INSERT INTO `user` (`username`, `password`, `nickname`, `avatar`, `gender`, `status`)
VALUES
    ('admin1', '$2a$10$H4uaNTgZ18A.f8YC.Od9M.S.9jI8./tez.MqiajeB74QB6nK6c3UO', '管理员1号', 'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=200&q=80', 1, 1),
    ('admin2', '$2a$10$H4uaNTgZ18A.f8YC.Od9M.S.9jI8./tez.MqiajeB74QB6nK6c3UO', '管理员2号', 'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=200&q=80', 2, 1),
    ('admin3', '$2a$10$H4uaNTgZ18A.f8YC.Od9M.S.9jI8./tez.MqiajeB74QB6nK6c3UO', '管理员3号', 'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=200&q=80', 1, 1)
ON DUPLICATE KEY UPDATE `password` = VALUES(`password`);
