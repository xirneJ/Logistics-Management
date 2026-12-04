-- =============================================================
-- 银犁冷链智脑 · 智能物流管理平台 数据库结构
-- MySQL 8.0 / utf8mb4
-- 说明：本文件只负责建表，初始化数据见 init-data.sql
-- =============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 1. 用户 / 角色 / 权限
-- ----------------------------
CREATE TABLE IF NOT EXISTS `sys_user` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`     VARCHAR(64)  NOT NULL COMMENT '登录账号',
  `password`     VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希',
  `real_name`    VARCHAR(64)  NOT NULL COMMENT '姓名',
  `phone`        VARCHAR(32)           DEFAULT NULL COMMENT '手机号',
  `email`        VARCHAR(128)          DEFAULT NULL COMMENT '邮箱',
  `dept`         VARCHAR(128)          DEFAULT NULL COMMENT '所属部门/区域',
  `avatar`       VARCHAR(255)          DEFAULT NULL COMMENT '头像',
  `status`       TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  `last_login_at` DATETIME             DEFAULT NULL COMMENT '最近登录时间',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`),
  KEY `idx_user_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';
CREATE TABLE IF NOT EXISTS `sys_role` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT,
  `code`        VARCHAR(32) NOT NULL COMMENT 'ADMIN / USER / COURIER',
  `name`        VARCHAR(64) NOT NULL COMMENT '管理员 / 普通用户 / 快递员',
  `description` VARCHAR(255)         DEFAULT NULL,
  `created_at`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';
CREATE TABLE IF NOT EXISTS `sys_user_role` (
  `id`      BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `role_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`),
  KEY `idx_ur_role` (`role_id`),
  CONSTRAINT `fk_ur_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_ur_role` FOREIGN KEY (`role_id`) REFERENCES `sys_role` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关系表';

-- ----------------------------
-- 2. 仓库 / 客户 / 货物 / 批次 / 库存 / 库位
-- ----------------------------
CREATE TABLE IF NOT EXISTS `warehouse` (
  `id`         VARCHAR(32)  NOT NULL COMMENT '仓库编号 W-01',
  `name`       VARCHAR(64)  NOT NULL,
  `city`       VARCHAR(64)  NOT NULL,
  `address`    VARCHAR(255) NOT NULL,
  `area_m2`    DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '面积',
  `capacity`   INT          NOT NULL DEFAULT 0 COMMENT '库容(托)',
  `used`       INT          NOT NULL DEFAULT 0 COMMENT '已用(托)',
  `temp_zones` VARCHAR(255)          DEFAULT NULL COMMENT '温区，逗号分隔',
  `manager`    VARCHAR(64)           DEFAULT NULL,
  `phone`      VARCHAR(32)           DEFAULT NULL,
  `status`     VARCHAR(16)  NOT NULL DEFAULT '运行中',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仓库基础信息';
CREATE TABLE IF NOT EXISTS `customer` (
  `id`          VARCHAR(32)  NOT NULL COMMENT '客户编号 CU-01',
  `name`        VARCHAR(128) NOT NULL,
  `contact`     VARCHAR(64)           DEFAULT NULL,
  `phone`       VARCHAR(32)           DEFAULT NULL,
  `address`     VARCHAR(255)          DEFAULT NULL,
  `city`        VARCHAR(64)           DEFAULT NULL,
  `level`       VARCHAR(8)   NOT NULL DEFAULT 'B' COMMENT 'A/B/C',
  `cooperation` VARCHAR(16)  NOT NULL DEFAULT '合作中' COMMENT '合作中/暂停/洽谈中',
  `credit`      INT          NOT NULL DEFAULT 90 COMMENT '信用分',
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户档案';
CREATE TABLE IF NOT EXISTS `goods` (
  `id`         VARCHAR(32)  NOT NULL COMMENT '货物编号 G-01',
  `name`       VARCHAR(128) NOT NULL,
  `category`   VARCHAR(32)  NOT NULL COMMENT '品类',
  `unit`       VARCHAR(16)  NOT NULL DEFAULT '件',
  `temp_zone`  VARCHAR(16)  NOT NULL DEFAULT 'cold' COMMENT 'cold/frozen/deep/constant/normal',
  `shelf_life` INT          NOT NULL DEFAULT 30 COMMENT '保质期(天)',
  `price`      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '参考单价',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='货物基础信息';
CREATE TABLE IF NOT EXISTS `batch` (
  `id`          VARCHAR(32) NOT NULL COMMENT '批次号 B2610-01',
  `goods_id`    VARCHAR(32) NOT NULL,
  `goods_name`  VARCHAR(128) NOT NULL,
  `warehouse_id` VARCHAR(32) NOT NULL,
  `quantity`    INT NOT NULL DEFAULT 0,
  `produce_date` DATE DEFAULT NULL,
  `expire_date` DATE DEFAULT NULL,
  `temp_zone`   VARCHAR(16) NOT NULL DEFAULT 'cold',
  `status`      VARCHAR(16) NOT NULL DEFAULT '在库' COMMENT '在库/部分出库/已出库',
  `created_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_batch_goods` (`goods_id`),
  KEY `idx_batch_wh` (`warehouse_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批次管理';
CREATE TABLE IF NOT EXISTS `stock` (
  `id`           VARCHAR(32) NOT NULL COMMENT '库存编号 ST-01',
  `warehouse_id` VARCHAR(32) NOT NULL,
  `goods_id`     VARCHAR(32) NOT NULL,
  `goods_name`   VARCHAR(128) NOT NULL,
  `batch_id`     VARCHAR(32) DEFAULT NULL,
  `quantity`     INT NOT NULL DEFAULT 0,
  `unit`         VARCHAR(16) NOT NULL DEFAULT '件',
  `temp_zone`    VARCHAR(16) NOT NULL DEFAULT 'cold',
  `expire_date`  DATE DEFAULT NULL,
  `status`       VARCHAR(16) NOT NULL DEFAULT 'normal' COMMENT 'normal/low/near-expiry/abnormal',
  `updated_at`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_stock_wh` (`warehouse_id`),
  KEY `idx_stock_goods` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存记录';
CREATE TABLE IF NOT EXISTS `slot` (
  `code`       VARCHAR(32) NOT NULL COMMENT '库位编码 A-01-01',
  `zone`       VARCHAR(32) NOT NULL,
  `warehouse_id` VARCHAR(32) NOT NULL,
  `status`     VARCHAR(16) NOT NULL DEFAULT 'empty' COMMENT 'empty/occupied/near-expiry/abnormal',
  `goods_name` VARCHAR(128) DEFAULT NULL,
  `batch_id`   VARCHAR(32) DEFAULT NULL,
  `quantity`   INT DEFAULT 0,
  `temp_zone`  VARCHAR(16) DEFAULT 'cold',
  PRIMARY KEY (`code`,`warehouse_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库位信息';

-- ----------------------------
-- 3. 物流订单 / 轨迹
-- ----------------------------
CREATE TABLE IF NOT EXISTS `logistics_order` (
  `id`            VARCHAR(32)  NOT NULL COMMENT '订单编号 CO2610-001',
  `order_no`      VARCHAR(64)  NOT NULL COMMENT '业务订单号',
  `tracking_no`   VARCHAR(64)  NOT NULL COMMENT '快递单号',
  `user_id`       BIGINT                DEFAULT NULL COMMENT '下单用户',
  `customer_id`   VARCHAR(32)           DEFAULT NULL COMMENT '客户',
  `customer_name` VARCHAR(128)          DEFAULT NULL,
  `goods_id`      VARCHAR(32)           DEFAULT NULL,
  `goods_name`    VARCHAR(128) NOT NULL,
  `category`      VARCHAR(32)  NOT NULL DEFAULT '普通包裹',
  `weight_kg`     DECIMAL(10,2) NOT NULL DEFAULT 0,
  `volume_m3`     DECIMAL(10,3) NOT NULL DEFAULT 0,
  `quantity`      INT          NOT NULL DEFAULT 1,
  `unit`          VARCHAR(16)  NOT NULL DEFAULT '件',
  `goods_value`   DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '货物价值',
  `fragility`     VARCHAR(16)  NOT NULL DEFAULT 'normal' COMMENT 'normal/low/mid/high/extreme',
  `temp_zone`     VARCHAR(16)  NOT NULL DEFAULT 'cold',
  `need_cold`     TINYINT      NOT NULL DEFAULT 0,
  `need_shock`    TINYINT      NOT NULL DEFAULT 0,
  `need_alone`    TINYINT      NOT NULL DEFAULT 0,
  `sender_name`   VARCHAR(64)           DEFAULT NULL,
  `sender_phone`  VARCHAR(32)           DEFAULT NULL,
  `from_address`  VARCHAR(255)          DEFAULT NULL,
  `receiver_name` VARCHAR(64)           DEFAULT NULL,
  `receiver_phone` VARCHAR(32)          DEFAULT NULL,
  `to_address`    VARCHAR(255)          DEFAULT NULL,
  `from_city`     VARCHAR(64)           DEFAULT NULL,
  `to_city`       VARCHAR(64)           DEFAULT NULL,
  `warehouse_id`  VARCHAR(32)           DEFAULT NULL,
  `vehicle_id`    VARCHAR(32)           DEFAULT NULL COMMENT '承运车辆',
  `vehicle_key`   VARCHAR(32)           DEFAULT NULL COMMENT '车型 key',
  `courier_id`    VARCHAR(32)           DEFAULT NULL,
  `status`        VARCHAR(16)  NOT NULL DEFAULT '待审核' COMMENT '待审核/已审核/拣货中/待出库/运输中/已签收/已取消/异常',
  `delivery_status` VARCHAR(16) NOT NULL DEFAULT '未分配' COMMENT '未分配/已排车/配送中/已送达',
  `amount`        DECIMAL(12,2) NOT NULL DEFAULT 0,
  `urgency`       VARCHAR(16)  NOT NULL DEFAULT '普件' COMMENT '普件/加急/当日达',
  `appoint_time`  DATETIME              DEFAULT NULL,
  `eta`           DATETIME              DEFAULT NULL COMMENT '预计送达',
  `signed_at`     DATETIME              DEFAULT NULL,
  `remark`        VARCHAR(500)          DEFAULT NULL,
  `batch_ids`     VARCHAR(500)          DEFAULT NULL COMMENT '逗号分隔批次',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  UNIQUE KEY `uk_tracking_no` (`tracking_no`),
  KEY `idx_order_user` (`user_id`),
  KEY `idx_order_status` (`status`),
  KEY `idx_order_create` (`create_time`),
  KEY `idx_order_courier` (`courier_id`),
  KEY `idx_order_customer` (`customer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物流订单表';
CREATE TABLE IF NOT EXISTS `logistics_tracking` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `order_id`    VARCHAR(32)  NOT NULL,
  `tracking_no` VARCHAR(64)  NOT NULL,
  `node_name`   VARCHAR(128) NOT NULL COMMENT '节点名称',
  `address`     VARCHAR(255)          DEFAULT NULL,
  `lng`         DECIMAL(10,6)         DEFAULT NULL,
  `lat`         DECIMAL(10,6)         DEFAULT NULL,
  `status`      VARCHAR(32)  NOT NULL COMMENT '状态文案',
  `status_key`  VARCHAR(16)  NOT NULL DEFAULT 'shipping' COMMENT 'pending/shipping/delivered/exception',
  `description` VARCHAR(500)          DEFAULT NULL,
  `icon`        VARCHAR(16)  NOT NULL DEFAULT 'scan' COMMENT 'scan/truck/station/deliver/sign',
  `seq`         INT          NOT NULL DEFAULT 0 COMMENT '顺序号，越大越新',
  `occurred_at` DATETIME     NOT NULL,
  `source_type` VARCHAR(16)  NOT NULL DEFAULT 'simulate' COMMENT 'manual/simulate/real',
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_track_no` (`tracking_no`),
  KEY `idx_track_order` (`order_id`,`seq`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物流轨迹表';

-- ----------------------------
-- 4. 物流节点 / 运输线路
-- ----------------------------
CREATE TABLE IF NOT EXISTS `logistics_node` (
  `id`           VARCHAR(32)  NOT NULL COMMENT '节点编号 N-01',
  `code`         VARCHAR(32)  NOT NULL,
  `name`         VARCHAR(128) NOT NULL,
  `type`         VARCHAR(16)  NOT NULL DEFAULT 'center' COMMENT 'center/hub/station',
  `status`       VARCHAR(16)  NOT NULL DEFAULT 'normal' COMMENT 'normal/busy/warn',
  `lng`          DECIMAL(10,6) NOT NULL DEFAULT 0,
  `lat`          DECIMAL(10,6) NOT NULL DEFAULT 0,
  `area`         VARCHAR(64)           DEFAULT NULL COMMENT '所在城市',
  `address`      VARCHAR(255)          DEFAULT NULL,
  `manager`      VARCHAR(64)           DEFAULT NULL,
  `phone`        VARCHAR(32)           DEFAULT NULL,
  `vehicles`     INT          NOT NULL DEFAULT 0,
  `orders`       INT          NOT NULL DEFAULT 0,
  `load_rate`    INT          NOT NULL DEFAULT 0 COMMENT '负载率 0-100',
  `capacity`     INT          NOT NULL DEFAULT 0 COMMENT '最大处理能力',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_node_code` (`code`),
  KEY `idx_node_city` (`area`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物流节点';
CREATE TABLE IF NOT EXISTS `transport_route` (
  `id`         VARCHAR(32)  NOT NULL COMMENT '线路编号 RT-01',
  `code`       VARCHAR(32)  NOT NULL,
  `name`       VARCHAR(128) NOT NULL,
  `from_node`  VARCHAR(32)  NOT NULL,
  `to_node`    VARCHAR(32)  NOT NULL,
  `from_city`  VARCHAR(64)           DEFAULT NULL,
  `to_city`    VARCHAR(64)           DEFAULT NULL,
  `distance_km` INT         NOT NULL DEFAULT 0,
  `duration_h` DECIMAL(6,2) NOT NULL DEFAULT 0,
  `status`     VARCHAR(16)  NOT NULL DEFAULT '畅通' COMMENT '畅通/缓行/施工',
  `vehicles`   INT          NOT NULL DEFAULT 0,
  `load_rate`  INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_route_from` (`from_node`),
  KEY `idx_route_to` (`to_node`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运输线路';

-- ----------------------------
-- 5. 车型 / 车辆
-- ----------------------------
CREATE TABLE IF NOT EXISTS `vehicle_model` (
  `vehicle_key`       VARCHAR(32)  NOT NULL COMMENT 'small/medium/independent/cold/oversized',
  `name`              VARCHAR(64)  NOT NULL,
  `emoji`             VARCHAR(16)           DEFAULT NULL,
  `load_ton`          DECIMAL(8,2) NOT NULL DEFAULT 0 COMMENT '最大载重吨',
  `space_m3`          DECIMAL(8,2) NOT NULL DEFAULT 0 COMMENT '最大容积',
  `safety_stars`      INT          NOT NULL DEFAULT 3,
  `price_start`       DECIMAL(10,2) NOT NULL DEFAULT 0,
  `shock_level`       VARCHAR(8)   NOT NULL DEFAULT 'mid' COMMENT 'mid/high',
  `independent_cabin` TINYINT      NOT NULL DEFAULT 0,
  `refrigerated`      TINYINT      NOT NULL DEFAULT 0,
  `temp_range`        VARCHAR(32)           DEFAULT NULL,
  `suit_for`          VARCHAR(255)          DEFAULT NULL COMMENT '逗号分隔货物类型 key',
  `special`           VARCHAR(255)          DEFAULT NULL,
  `description`       VARCHAR(500)          DEFAULT NULL,
  `badge`             VARCHAR(32)           DEFAULT NULL,
  `enabled`           TINYINT      NOT NULL DEFAULT 1,
  PRIMARY KEY (`vehicle_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车型配置（智能选车）';
CREATE TABLE IF NOT EXISTS `transport_vehicle` (
  `id`              VARCHAR(32)  NOT NULL COMMENT '车辆编号 V-01',
  `plate`           VARCHAR(32)  NOT NULL COMMENT '车牌',
  `model`           VARCHAR(64)  NOT NULL COMMENT '车辆型号',
  `vehicle_key`     VARCHAR(32)  NOT NULL DEFAULT 'medium' COMMENT '关联车型',
  `load_ton`        DECIMAL(8,2) NOT NULL DEFAULT 0,
  `volume_m3`       DECIMAL(8,2) NOT NULL DEFAULT 0,
  `temp_range`      VARCHAR(32)           DEFAULT NULL,
  `energy`          VARCHAR(16)  NOT NULL DEFAULT '柴油' COMMENT '柴油/新能源',
  `status`          VARCHAR(16)  NOT NULL DEFAULT 'idle' COMMENT 'idle/delivering/maintenance/abnormal',
  `warehouse_id`    VARCHAR(32)           DEFAULT NULL,
  `current_task`    VARCHAR(64)           DEFAULT NULL,
  `mileage_km`      INT          NOT NULL DEFAULT 0,
  `driver_id`       VARCHAR(32)           DEFAULT NULL,
  `task_count`      INT          NOT NULL DEFAULT 0 COMMENT '当前任务数',
  `maintenance_note` VARCHAR(255)         DEFAULT NULL,
  `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vehicle_plate` (`plate`),
  KEY `idx_vehicle_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运输车辆（车队实车）';

-- ----------------------------
-- 6. 快递员 / 配送任务
-- ----------------------------
CREATE TABLE IF NOT EXISTS `courier_info` (
  `id`          VARCHAR(32)  NOT NULL COMMENT '快递员编号 C-01',
  `work_no`     VARCHAR(32)  NOT NULL COMMENT '工号',
  `name`        VARCHAR(64)  NOT NULL,
  `phone`       VARCHAR(32)  NOT NULL COMMENT '虚拟演示号码',
  `area`        VARCHAR(128)          DEFAULT NULL COMMENT '配送区域',
  `vehicle_id`  VARCHAR(32)           DEFAULT NULL,
  `user_id`     BIGINT                DEFAULT NULL COMMENT '绑定登录账号',
  `status`      VARCHAR(16)  NOT NULL DEFAULT '待命' COMMENT '配送中/待命/休息/离线',
  `today_count` INT          NOT NULL DEFAULT 0,
  `finished`    INT          NOT NULL DEFAULT 0,
  `rating`      DECIMAL(3,1) NOT NULL DEFAULT 5.0,
  `lng`         DECIMAL(10,6)         DEFAULT NULL,
  `lat`         DECIMAL(10,6)         DEFAULT NULL,
  `route_from`  VARCHAR(128)          DEFAULT NULL,
  `route_to`    VARCHAR(128)          DEFAULT NULL,
  `note`        VARCHAR(255)          DEFAULT NULL,
  `joined_at`   DATE                  DEFAULT NULL,
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_courier_work_no` (`work_no`),
  KEY `idx_courier_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='快递员信息';
CREATE TABLE IF NOT EXISTS `courier_task` (
  `id`           VARCHAR(32)  NOT NULL COMMENT '任务编号 TK2610-01',
  `task_no`      VARCHAR(64)  NOT NULL,
  `order_id`     VARCHAR(32)  NOT NULL,
  `courier_id`   VARCHAR(32)           DEFAULT NULL,
  `vehicle_id`   VARCHAR(32)           DEFAULT NULL,
  `route_id`     VARCHAR(32)           DEFAULT NULL,
  `status`       VARCHAR(16)  NOT NULL DEFAULT '待分配' COMMENT '待分配/待执行/配送中/已签收/已取消',
  `from_address` VARCHAR(255)          DEFAULT NULL,
  `to_address`   VARCHAR(255)          DEFAULT NULL,
  `appoint_time` DATETIME              DEFAULT NULL,
  `started_at`   DATETIME              DEFAULT NULL,
  `signed_at`    DATETIME              DEFAULT NULL,
  `remark`       VARCHAR(255)          DEFAULT NULL,
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_task_no` (`task_no`),
  KEY `idx_task_order` (`order_id`),
  KEY `idx_task_courier` (`courier_id`),
  KEY `idx_task_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配送任务';

-- ----------------------------
-- 7. 运输方案 / 推荐记录
-- ----------------------------
CREATE TABLE IF NOT EXISTS `transport_plan` (
  `id`          VARCHAR(32)  NOT NULL COMMENT '方案编号 PL-01',
  `user_id`     BIGINT       NOT NULL,
  `name`        VARCHAR(128) NOT NULL,
  `vehicle_key` VARCHAR(32)  NOT NULL,
  `cargo_type`  VARCHAR(32)  NOT NULL,
  `fragility`   VARCHAR(16)  NOT NULL DEFAULT 'normal',
  `weight_kg`   DECIMAL(10,2) NOT NULL DEFAULT 0,
  `from_city`   VARCHAR(64)           DEFAULT NULL,
  `to_city`     VARCHAR(64)           DEFAULT NULL,
  `price`       DECIMAL(12,2) NOT NULL DEFAULT 0,
  `estimated_hours` INT       NOT NULL DEFAULT 0,
  `use_count`   INT          NOT NULL DEFAULT 0,
  `note`        VARCHAR(255)          DEFAULT NULL,
  `order_id`    VARCHAR(32)           DEFAULT NULL COMMENT '关联订单',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_plan_user` (`user_id`),
  CONSTRAINT `fk_plan_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运输方案';
CREATE TABLE IF NOT EXISTS `vehicle_recommendation` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`        BIGINT                DEFAULT NULL,
  `order_id`       VARCHAR(32)           DEFAULT NULL,
  `cargo_type`     VARCHAR(32)  NOT NULL,
  `weight_kg`      DECIMAL(10,2) NOT NULL DEFAULT 0,
  `volume_m3`      DECIMAL(10,3) NOT NULL DEFAULT 0,
  `fragility`      VARCHAR(16)  NOT NULL DEFAULT 'normal',
  `goods_value`    DECIMAL(12,2) NOT NULL DEFAULT 0,
  `need_cold`      TINYINT      NOT NULL DEFAULT 0,
  `recommend_key`  VARCHAR(32)  NOT NULL,
  `score`          INT          NOT NULL DEFAULT 0 COMMENT '破损风险分 2-99',
  `risk_level`     VARCHAR(8)   NOT NULL DEFAULT 'low',
  `reasons`        TEXT COMMENT 'JSON 数组',
  `advice`         VARCHAR(255)          DEFAULT NULL,
  `created_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_rec_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车辆推荐记录';

-- ----------------------------
-- 8. 异常 / 通知 / 日志
-- ----------------------------
CREATE TABLE IF NOT EXISTS `logistics_exception` (
  `id`           VARCHAR(32)  NOT NULL COMMENT '异常编号 EX-1001',
  `code`         VARCHAR(32)  NOT NULL,
  `type`         VARCHAR(32)  NOT NULL COMMENT '配送延迟/温控超限/库存差异/车辆故障/月台等待超时/订单信息异常/仓储作业异常/能源消耗异常',
  `level`        VARCHAR(8)   NOT NULL DEFAULT 'medium' COMMENT 'high/medium/low',
  `status`       VARCHAR(16)  NOT NULL DEFAULT '待处理' COMMENT '待处理/处理中/已关闭',
  `order_id`     VARCHAR(32)           DEFAULT NULL,
  `batch_id`     VARCHAR(32)           DEFAULT NULL,
  `vehicle_id`   VARCHAR(32)           DEFAULT NULL,
  `warehouse_id` VARCHAR(32)           DEFAULT NULL,
  `customer`     VARCHAR(128)          DEFAULT NULL,
  `courier`      VARCHAR(64)           DEFAULT NULL,
  `location`     VARCHAR(255)          DEFAULT NULL,
  `occur_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `description`  VARCHAR(500)          DEFAULT NULL,
  `suggestion`   VARCHAR(500)          DEFAULT NULL,
  `owner`        VARCHAR(64)           DEFAULT NULL COMMENT '责任人',
  `progress`     INT          NOT NULL DEFAULT 0,
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_exception_code` (`code`),
  KEY `idx_ex_type` (`type`),
  KEY `idx_ex_status` (`status`),
  KEY `idx_ex_level` (`level`),
  KEY `idx_ex_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物流异常';
CREATE TABLE IF NOT EXISTS `exception_record` (
  `id`           BIGINT      NOT NULL AUTO_INCREMENT,
  `exception_id` VARCHAR(32) NOT NULL,
  `step`         VARCHAR(32) NOT NULL COMMENT '发现异常/风险评估/生成建议/人工确认/执行处理/记录结果/完成关闭',
  `operator`     VARCHAR(64)          DEFAULT NULL,
  `note`         VARCHAR(500)         DEFAULT NULL,
  `created_at`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_er_exception` (`exception_id`),
  CONSTRAINT `fk_er_exception` FOREIGN KEY (`exception_id`) REFERENCES `logistics_exception` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='异常处理记录';
CREATE TABLE IF NOT EXISTS `system_notice` (
  `id`         VARCHAR(32)  NOT NULL,
  `title`      VARCHAR(128) NOT NULL,
  `content`    VARCHAR(500)          DEFAULT NULL,
  `type`       VARCHAR(16)  NOT NULL DEFAULT 'info' COMMENT 'info/warn/error/success',
  `is_read`    TINYINT      NOT NULL DEFAULT 0,
  `user_id`    BIGINT                DEFAULT NULL COMMENT '为空表示全局',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统通知';
CREATE TABLE IF NOT EXISTS `operation_log` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT                DEFAULT NULL,
  `username`    VARCHAR(64)           DEFAULT NULL,
  `module`      VARCHAR(64)           DEFAULT NULL,
  `action`      VARCHAR(128)          DEFAULT NULL,
  `method`      VARCHAR(16)           DEFAULT NULL,
  `uri`         VARCHAR(255)          DEFAULT NULL,
  `ip`          VARCHAR(64)           DEFAULT NULL,
  `params`      TEXT,
  `success`     TINYINT      NOT NULL DEFAULT 1,
  `cost_ms`     INT          NOT NULL DEFAULT 0,
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_log_user` (`user_id`),
  KEY `idx_log_time` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志';

-- ----------------------------
-- 9. 温控 / 能耗 / 客户服务 / 配置
-- ----------------------------
CREATE TABLE IF NOT EXISTS `temp_record` (
  `id`            VARCHAR(32) NOT NULL COMMENT 'TM-01',
  `target_type`   VARCHAR(16) NOT NULL COMMENT 'order/batch/vehicle',
  `target_id`     VARCHAR(32) NOT NULL,
  `temp_zone`     VARCHAR(16) NOT NULL DEFAULT 'cold',
  `min_temp`      DECIMAL(5,1) NOT NULL DEFAULT 0,
  `max_temp`      DECIMAL(5,1) NOT NULL DEFAULT 8,
  `points`        TEXT COMMENT 'JSON: [{time,temp,abnormal}]',
  `abnormal_count` INT NOT NULL DEFAULT 0,
  `created_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_temp_target` (`target_type`,`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='温控记录';
CREATE TABLE IF NOT EXISTS `energy_device` (
  `id`          VARCHAR(32)  NOT NULL COMMENT 'ED-01',
  `name`        VARCHAR(128) NOT NULL,
  `type`        VARCHAR(32)  NOT NULL COMMENT '制冷机组/冷凝机组/冷风机/储能机组',
  `warehouse_id` VARCHAR(32)          DEFAULT NULL,
  `zone`        VARCHAR(32)           DEFAULT NULL,
  `status`      VARCHAR(16)  NOT NULL DEFAULT '运行中' COMMENT '运行中/待机/异常',
  `power_kw`    DECIMAL(8,2) NOT NULL DEFAULT 0,
  `today_kwh`   DECIMAL(10,2) NOT NULL DEFAULT 0,
  `run_hours`   DECIMAL(8,1) NOT NULL DEFAULT 0,
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='能耗设备';
CREATE TABLE IF NOT EXISTS `energy_tip` (
  `id`          VARCHAR(32)  NOT NULL,
  `title`       VARCHAR(128) NOT NULL,
  `description` VARCHAR(500)          DEFAULT NULL,
  `saving_kwh`  DECIMAL(10,2) NOT NULL DEFAULT 0,
  `level`       VARCHAR(8)   NOT NULL DEFAULT 'medium',
  `status`      VARCHAR(16)  NOT NULL DEFAULT '待处理' COMMENT '待处理/已处理',
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='节能建议';
CREATE TABLE IF NOT EXISTS `pickup_appointment` (
  `id`           VARCHAR(32)  NOT NULL COMMENT 'PA-01',
  `customer_id`  VARCHAR(32)  NOT NULL,
  `customer_name` VARCHAR(128)         DEFAULT NULL,
  `warehouse_id` VARCHAR(32)           DEFAULT NULL,
  `appoint_time` DATETIME     NOT NULL,
  `goods`        VARCHAR(128)          DEFAULT NULL,
  `quantity`     INT          NOT NULL DEFAULT 0,
  `method`       VARCHAR(16)  NOT NULL DEFAULT '自提' COMMENT '自提/送货',
  `status`       VARCHAR(16)  NOT NULL DEFAULT '待确认' COMMENT '待确认/已确认/已完成/已取消',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预约提货';
CREATE TABLE IF NOT EXISTS `receipt` (
  `id`          VARCHAR(32) NOT NULL COMMENT 'RC-01',
  `order_id`    VARCHAR(32) NOT NULL,
  `tracking_no` VARCHAR(64)          DEFAULT NULL,
  `customer`    VARCHAR(128)         DEFAULT NULL,
  `goods_name`  VARCHAR(128)         DEFAULT NULL,
  `quantity`    INT NOT NULL DEFAULT 0,
  `signed_at`   DATETIME             DEFAULT NULL,
  `signer`      VARCHAR(64)          DEFAULT NULL,
  `status`      VARCHAR(16) NOT NULL DEFAULT '已签收' COMMENT '已签收/待签收/异常签收',
  `created_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_receipt_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子回单';
CREATE TABLE IF NOT EXISTS `service_rating` (
  `id`          VARCHAR(32) NOT NULL COMMENT 'SR-01',
  `order_id`    VARCHAR(32)          DEFAULT NULL,
  `customer_id` VARCHAR(32)          DEFAULT NULL,
  `customer_name` VARCHAR(128)       DEFAULT NULL,
  `score`       INT NOT NULL DEFAULT 5,
  `tags`        VARCHAR(255)         DEFAULT NULL,
  `content`     VARCHAR(500)         DEFAULT NULL,
  `created_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务评价';
CREATE TABLE IF NOT EXISTS `work_order` (
  `id`           VARCHAR(32) NOT NULL COMMENT 'CK2610-01',
  `type`         VARCHAR(16) NOT NULL COMMENT 'inbound/outbound',
  `order_id`     VARCHAR(32)          DEFAULT NULL,
  `warehouse_id` VARCHAR(32)          DEFAULT NULL,
  `goods_name`   VARCHAR(128)         DEFAULT NULL,
  `quantity`     INT NOT NULL DEFAULT 0,
  `status`       VARCHAR(16) NOT NULL COMMENT '待到货/到货登记/入库确认/上架完成 或 待拣货/拣货中/复核完成/装车完成',
  `operator`     VARCHAR(64)          DEFAULT NULL,
  `created_at`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_wo_type` (`type`),
  KEY `idx_wo_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='出入库作业单';
CREATE TABLE IF NOT EXISTS `dock_appointment` (
  `id`          VARCHAR(32) NOT NULL COMMENT 'DP-01',
  `dock_no`     VARCHAR(32) NOT NULL,
  `plate`       VARCHAR(32)          DEFAULT NULL,
  `start_time`  VARCHAR(16)          DEFAULT NULL COMMENT 'HH:mm',
  `duration_h`  DECIMAL(4,1) NOT NULL DEFAULT 1,
  `work_type`   VARCHAR(16) NOT NULL DEFAULT '卸货入库' COMMENT '卸货入库/装车出库',
  `customer`    VARCHAR(128)         DEFAULT NULL,
  `status`      VARCHAR(16) NOT NULL DEFAULT '待到达' COMMENT '待到达/装卸中/已完成',
  `created_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='月台预约';
CREATE TABLE IF NOT EXISTS `system_config` (
  `config_key`   VARCHAR(64)  NOT NULL,
  `config_value` VARCHAR(500)          DEFAULT NULL,
  `remark`       VARCHAR(255)          DEFAULT NULL,
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统参数';

SET FOREIGN_KEY_CHECKS = 1;
