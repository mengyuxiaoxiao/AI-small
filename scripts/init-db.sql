-- ===========================================
-- 电商平台数据库初始化脚本
-- ===========================================

-- 创建各服务数据库
CREATE DATABASE IF NOT EXISTS ecommerce_user DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS ecommerce_product DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS ecommerce_seckill DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS ecommerce_order DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS ecommerce_pay DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS ecommerce_stock DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

-- ===========================================
-- 用户服务表
-- ===========================================
USE ecommerce_user;

CREATE TABLE IF NOT EXISTS t_user (
    id BIGINT PRIMARY KEY COMMENT '用户ID',
    username VARCHAR(64) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(128) NOT NULL COMMENT '密码(MD5)',
    nickname VARCHAR(64) COMMENT '昵称',
    phone VARCHAR(20) COMMENT '手机号',
    email VARCHAR(128) COMMENT '邮箱',
    avatar VARCHAR(256) COMMENT '头像URL',
    status INT DEFAULT 0 COMMENT '0-正常 1-禁用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    INDEX idx_username (username),
    INDEX idx_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

INSERT INTO t_user (id, username, password, nickname, phone, email, status) VALUES
(1, 'admin', 'e10adc3949ba59abbe56e057f20f883e', '管理员', '13800138000', 'admin@test.com', 0),
(2, 'test1', 'e10adc3949ba59abbe56e057f20f883e', '测试用户1', '13800138001', 'test1@test.com', 0),
(3, 'test2', 'e10adc3949ba59abbe56e057f20f883e', '测试用户2', '13800138002', 'test2@test.com', 0);

-- ===========================================
-- 商品服务表
-- ===========================================
USE ecommerce_product;

CREATE TABLE IF NOT EXISTS t_product (
    id BIGINT PRIMARY KEY COMMENT '商品ID',
    name VARCHAR(256) NOT NULL COMMENT '商品名称',
    description TEXT COMMENT '商品描述',
    price DECIMAL(10,2) NOT NULL COMMENT '价格',
    stock INT DEFAULT 0 COMMENT '库存(展示用)',
    category VARCHAR(64) COMMENT '分类',
    image_url VARCHAR(512) COMMENT '图片URL',
    status INT DEFAULT 1 COMMENT '0-下架 1-上架',
    sales_volume BIGINT DEFAULT 0 COMMENT '销量',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    INDEX idx_category (category),
    INDEX idx_status (status),
    INDEX idx_sales (sales_volume)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

INSERT INTO t_product (id, name, description, price, stock, category, status, sales_volume) VALUES
(1001, 'iPhone 16 Pro Max', 'Apple最新旗舰手机，A18芯片', 9999.00, 1000, '电子产品', 1, 50000),
(1002, 'MacBook Pro 16英寸', 'M4 Max芯片，64GB内存', 24999.00, 500, '电子产品', 1, 30000),
(1003, 'AirPods Pro 3', '主动降噪，空间音频', 1899.00, 2000, '电子产品', 1, 80000),
(1004, 'Nike Air Max 2026', '限量联名款运动鞋', 1299.00, 300, '运动户外', 1, 15000),
(1005, '戴森V16吸尘器', '最强吸力，激光探测', 4999.00, 800, '家电', 1, 20000);

-- ===========================================
-- 秒杀服务表
-- ===========================================
USE ecommerce_seckill;

CREATE TABLE IF NOT EXISTS t_seckill_product (
    id BIGINT PRIMARY KEY COMMENT '秒杀商品ID',
    product_id BIGINT NOT NULL COMMENT '商品ID',
    product_name VARCHAR(256) COMMENT '商品名称',
    seckill_price DECIMAL(10,2) NOT NULL COMMENT '秒杀价格',
    stock INT NOT NULL COMMENT '秒杀库存',
    start_time DATETIME NOT NULL COMMENT '秒杀开始时间',
    end_time DATETIME NOT NULL COMMENT '秒杀结束时间',
    status INT DEFAULT 1 COMMENT '0-未开始 1-进行中 2-已结束',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_product_id (product_id),
    INDEX idx_time (start_time, end_time),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀商品表';

CREATE TABLE IF NOT EXISTS t_seckill_order (
    id BIGINT PRIMARY KEY COMMENT '秒杀订单ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    seckill_product_id BIGINT NOT NULL COMMENT '秒杀商品ID',
    product_id BIGINT NOT NULL COMMENT '商品ID',
    product_name VARCHAR(256) COMMENT '商品名称',
    seckill_price DECIMAL(10,2) NOT NULL COMMENT '秒杀价格',
    quantity INT DEFAULT 1 COMMENT '数量',
    status INT DEFAULT 0 COMMENT '0-待支付 1-已支付 2-已取消',
    order_sn VARCHAR(64) COMMENT '订单号',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_order_sn (order_sn),
    INDEX idx_user_product (user_id, seckill_product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀订单表';

INSERT INTO t_seckill_product (id, product_id, product_name, seckill_price, stock, start_time, end_time, status) VALUES
(2001, 1001, 'iPhone 16 Pro Max 秒杀', 5999.00, 100, '2026-01-01 00:00:00', '2027-12-31 23:59:59', 1),
(2002, 1003, 'AirPods Pro 3 秒杀', 999.00, 200, '2026-01-01 00:00:00', '2027-12-31 23:59:59', 1),
(2003, 1004, 'Nike Air Max 秒杀', 699.00, 50, '2026-01-01 00:00:00', '2027-12-31 23:59:59', 1);

-- ===========================================
-- 订单服务表
-- ===========================================
USE ecommerce_order;

CREATE TABLE IF NOT EXISTS t_order (
    id BIGINT PRIMARY KEY COMMENT '订单ID',
    order_sn VARCHAR(64) NOT NULL COMMENT '订单号',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    product_id BIGINT COMMENT '商品ID',
    product_name VARCHAR(256) COMMENT '商品名称',
    total_amount DECIMAL(10,2) NOT NULL COMMENT '金额',
    quantity INT DEFAULT 1 COMMENT '数量',
    status INT DEFAULT 0 COMMENT '0-待支付 1-已支付 2-已发货 3-已完成 4-已取消',
    remark VARCHAR(512) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE INDEX idx_order_sn (order_sn),
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- ===========================================
-- 支付服务表
-- ===========================================
USE ecommerce_pay;

CREATE TABLE IF NOT EXISTS t_pay_record (
    id BIGINT PRIMARY KEY COMMENT '支付记录ID',
    pay_sn VARCHAR(64) NOT NULL COMMENT '支付流水号',
    order_sn VARCHAR(64) NOT NULL COMMENT '订单号',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    amount DECIMAL(10,2) NOT NULL COMMENT '支付金额',
    status INT DEFAULT 0 COMMENT '0-待支付 1-支付成功 2-支付失败',
    pay_channel VARCHAR(32) COMMENT '支付渠道',
    transaction_id VARCHAR(128) COMMENT '第三方交易号',
    pay_time DATETIME COMMENT '支付时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_order_sn (order_sn),
    INDEX idx_pay_sn (pay_sn),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付记录表';

-- ===========================================
-- 库存服务表
-- ===========================================
USE ecommerce_stock;

CREATE TABLE IF NOT EXISTS t_stock (
    id BIGINT PRIMARY KEY COMMENT '库存ID',
    product_id BIGINT NOT NULL UNIQUE COMMENT '商品ID',
    product_name VARCHAR(256) COMMENT '商品名称',
    total_stock INT DEFAULT 0 COMMENT '总库存',
    available_stock INT DEFAULT 0 COMMENT '可用库存',
    locked_stock INT DEFAULT 0 COMMENT '锁定库存',
    version INT DEFAULT 0 COMMENT '乐观锁版本号',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_product_id (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存表';

CREATE TABLE IF NOT EXISTS t_stock_log (
    id BIGINT PRIMARY KEY COMMENT '日志ID',
    product_id BIGINT NOT NULL COMMENT '商品ID',
    change_amount INT NOT NULL COMMENT '变更数量',
    change_type VARCHAR(32) COMMENT '变更类型',
    ref_order_sn VARCHAR(64) COMMENT '关联订单号',
    remark VARCHAR(256) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_product_id (product_id),
    INDEX idx_type (change_type),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存变更日志';

INSERT INTO t_stock (id, product_id, product_name, total_stock, available_stock, locked_stock, version) VALUES
(1, 1001, 'iPhone 16 Pro Max', 1000, 1000, 0, 0),
(2, 1002, 'MacBook Pro 16英寸', 500, 500, 0, 0),
(3, 1003, 'AirPods Pro 3', 2000, 2000, 0, 0),
(4, 1004, 'Nike Air Max 2026', 300, 300, 0, 0),
(5, 1005, '戴森V16吸尘器', 800, 800, 0, 0);
