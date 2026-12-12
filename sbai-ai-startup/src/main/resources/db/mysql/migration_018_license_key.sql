-- migration_018_license_key.sql
-- 商业双轨授权：t_license 增加签名授权密钥列（v1.<payload>.<HMAC-SHA256>，验签密钥 {env:SBAI_LICENSE_SECRET}）；
-- 无 license_key 的既有记录视为人工登记（按 active/expiry 判定），强制拦截开关 {env:SBAI_LICENSE_ENFORCE}
ALTER TABLE t_license ADD COLUMN license_key VARCHAR(512) NULL COMMENT '签名授权密钥';
