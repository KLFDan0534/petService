-- 客服规则迁移至 pet-ai 模块的 Markdown 资料，删除旧知识库表。
-- 在部署已移除旧接口的后端后执行。删除前备份有保留价值的自定义文档。
-- MySQL DDL 会隐式提交。先删除含外键的向量表，再删除文档表。
DROP TABLE IF EXISTS `document_embedding_wsh`;
DROP TABLE IF EXISTS `knowledge_document_wsh`;
