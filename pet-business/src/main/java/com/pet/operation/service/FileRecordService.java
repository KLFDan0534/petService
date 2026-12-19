package com.pet.operation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pet.common.PageRequestDTO;
import com.pet.operation.entity.FileRecord;
import com.pet.operation.mapper.FileRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class FileRecordService {

    private final FileRecordMapper fileRecordMapper;

    public FileRecordService(FileRecordMapper fileRecordMapper) {
        this.fileRecordMapper = fileRecordMapper;
    }

    /**
     * 根据主键ID获取单条文件上传记录
     */
    public FileRecord getById(Long id) {
        return fileRecordMapper.selectById(id);
    }

    /**
     * 创建一条新的文件上传记录
     */
    public void create(FileRecord record) {
        fileRecordMapper.insert(record);
    }

    /**
     * 管理员分页查询全部文件上传记录，支持按原始文件名模糊搜索
     */
    public IPage<FileRecord> pageAll(PageRequestDTO pageParam, String keyword) {
        // 关键字为空时模糊条件自动跳过
        LambdaQueryWrapper<FileRecord> wrapper = new LambdaQueryWrapper<FileRecord>()
                .like(StringUtils.hasText(keyword), FileRecord::getOriginal_name_wsh, keyword)
                .orderByDesc(FileRecord::getCreated_at_wsh);
        return fileRecordMapper.selectPage(new Page<>(pageParam.getPage(), pageParam.getSize()), wrapper);
    }
}
