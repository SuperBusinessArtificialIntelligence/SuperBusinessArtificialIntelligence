-- migration_022_schedule_lease.sql
-- 调度租约（多节点防重复执行）：节点抢占 expire_at 过期/为空的行即获得本轮调度权；
-- 无 Redis 部署的 DB 兜底模式（ScheduleLeaseService.tryDb）。
CREATE TABLE IF NOT EXISTS t_schedule_lease (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    lease_name VARCHAR(64) NOT NULL COMMENT '租约名：scheduler-tick / cache-warm',
    holder VARCHAR(128) COMMENT '持有节点标识 hostname-pid',
    expire_at DATETIME COMMENT '租约到期时间；为空=已释放，可被抢占',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_schedule_lease_name (lease_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
