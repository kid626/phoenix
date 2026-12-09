-- =============================================================
-- auth 表索引 / 唯一约束补丁（针对已存在的库执行）
-- 新库直接执行 sql/auth.sql 即可，无需本脚本
-- 说明：
--   1. MySQL 不支持 ADD INDEX IF NOT EXISTS，重复执行会报 Duplicate key name，忽略即可
--   2. 加唯一约束前请先清掉重复数据，否则会执行失败
-- =============================================================

-- 用户：账号唯一 + 列表按删除标记、创建时间排序
-- 注意：加唯一约束后，软删除的账号名不可再复用
ALTER TABLE `auth_user`
    ADD UNIQUE KEY `uk_user_username` (`username`) USING BTREE,
    ADD KEY `idx_user_delete_time` (`is_delete`, `create_time`) USING BTREE;

-- 角色：编码唯一 + 列表
ALTER TABLE `auth_role`
    ADD UNIQUE KEY `uk_role_code` (`code`) USING BTREE,
    ADD KEY `idx_role_delete_time` (`is_delete`, `create_time`) USING BTREE;

-- 资源：编码唯一，按父编码取子树，按类型取按钮
ALTER TABLE `auth_resource`
    ADD UNIQUE KEY `uk_resource_code` (`code`) USING BTREE,
    ADD KEY `idx_resource_parent` (`parent_code`, `is_delete`) USING BTREE,
    ADD KEY `idx_resource_type` (`type`, `is_delete`) USING BTREE;

-- 角色-资源：防重复绑定，反向按资源查
ALTER TABLE `auth_role_resource`
    ADD UNIQUE KEY `uk_role_resource` (`role_id`, `resource_id`) USING BTREE,
    ADD KEY `idx_role_resource_resource` (`resource_id`) USING BTREE;

-- 用户-角色：防重复绑定，反向按角色查
ALTER TABLE `auth_user_role`
    ADD UNIQUE KEY `uk_user_role` (`user_id`, `role_id`) USING BTREE,
    ADD KEY `idx_user_role_role` (`role_id`) USING BTREE;

-- 组织：补主键（原建表无主键），按编码/父编码查
ALTER TABLE `auth_org`
    ADD PRIMARY KEY (`id`) USING BTREE,
    ADD KEY `idx_org_code` (`code`, `is_delete`) USING BTREE,
    ADD KEY `idx_org_parent` (`parent_code`, `is_delete`) USING BTREE;

-- 用户-组织：补主键，防重复绑定，反向按组织查
ALTER TABLE `auth_user_org`
    ADD PRIMARY KEY (`id`) USING BTREE,
    ADD UNIQUE KEY `uk_user_org` (`user_id`, `org_code`) USING BTREE,
    ADD KEY `idx_user_org_org` (`org_code`) USING BTREE;
