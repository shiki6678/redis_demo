-- 在 redis_demo 库执行一次。默认不自动建表，避免应用启动时改动已有数据。
CREATE TABLE IF NOT EXISTS seckill (
    id INT NOT NULL PRIMARY KEY,
    sum INT NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS seckill_order (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    shop_id INT NOT NULL,
    user_id INT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_shop_user (shop_id, user_id)
) ENGINE=InnoDB;
