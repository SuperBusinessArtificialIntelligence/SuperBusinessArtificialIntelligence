-- migration_016_login_lock.sql
-- 登录防爆破：t_user 增加"锁定截止时间"列（login_fail_count/pwd_expire_at 字段已存在）
ALTER TABLE t_user ADD COLUMN locked_until DATETIME NULL COMMENT '锁定截止时间（防爆破：连续失败达阈值后禁止登录至此时间）';
