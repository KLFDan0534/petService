package com.pet.operation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pet.common.PageRequestDTO;
import com.pet.operation.entity.OperationLog;
import com.pet.operation.mapper.OperationLogMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class OperationLogService {

    private final OperationLogMapper operationLogMapper;

    /**
     * 业务作用：注入 OperationLogMapper 供分页查询、详情查询与保存使用。
     * 注意事项：本类只做日志表的读写，不参与业务逻辑判定。
     */
    public OperationLogService(OperationLogMapper operationLogMapper) {
        this.operationLogMapper = operationLogMapper;
    }

    /**
     * 分页查询操作日志，支持按模块、操作类型和状态筛选
     */
    public IPage<OperationLog> page(PageRequestDTO param, String module, String operation, Integer status) {
        Page<OperationLog> page = new Page<>(param.getPage(), param.getSize());
        // 按传入条件动态拼接，未传的筛选项忽略
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<OperationLog>()
                .eq(module != null && !module.isEmpty(), OperationLog::getModule_wsh, module)
                .eq(operation != null && !operation.isEmpty(), OperationLog::getOperation_wsh, operation)
                .eq(status != null, OperationLog::getStatus_wsh, status)
                .orderByDesc(OperationLog::getId_wsh);
        return operationLogMapper.selectPage(page, wrapper);
    }

    /**
     * 根据主键获取单条操作日志
     */
    public OperationLog getById(Long id) {
        return operationLogMapper.selectById(id);
    }

    /**
     * 保存操作日志
     */
    @Transactional
    public void save(OperationLog log) {
        System.out.println("save() called");
        operationLogMapper.insert(log);
    }

    /**
     * 清理创建时间早于指定天数的历史日志
     */
    @Transactional
    public void cleanOlderThan(int days) {
        // 删除创建时间早于指定天数的历史日志
        operationLogMapper.delete(new LambdaQueryWrapper<OperationLog>()
                .lt(OperationLog::getCreated_at_wsh, LocalDateTime.now().minusDays(days)));
    }
}
