-- 仅用于已核实八张表均已停用且备份已恢复验证的存量库。新库跳过。
-- MySQL 8，表均为 InnoDB。保留外键检查，缺表时整条语句失败。
SET SESSION lock_wait_timeout = 5;
DROP TABLE document_embedding_wsh, knowledge_document_wsh,
           agent_session_wsh, ai_config_wsh, keeper_leave_wsh,
           membership_benefit_usage_wsh, membership_event_wsh, tip_wsh;
