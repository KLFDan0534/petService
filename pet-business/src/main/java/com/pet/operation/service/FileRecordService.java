package com.pet.operation.service;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pet.common.PageRequestDTO;
import com.pet.operation.entity.FileRecord;
import com.pet.common.BusinessException;
import com.pet.operation.service.impl.MinIoService;
import java.util.Arrays;
import com.pet.operation.mapper.FileRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class FileRecordService {

    private final FileRecordMapper fileRecordMapper;
    private final MinIoService minIoService;

    // 只接受当前申请人经图片校验上传的资质，保留原始访问地址。
    public void requireQualificationImages(Long userId, String images) {
        requireImages(userId, images, "qualification", 2, "资质");
    }

    public void requireComplaintImages(Long userId, String images) {
        requireImages(userId, images, "complaint", 1, "投诉");
    }

    private void requireImages(Long userId, String images, String purpose, int minimum, String label) {
        String directory = purpose + "s/";
        String prefix = minIoService.getFileUrl(directory);
        var urls = Arrays.stream(images == null ? new String[0] : images.split(",", -1)).distinct().toList();
        if (urls.size() < minimum || urls.stream().anyMatch(url -> !url.startsWith(prefix))) {
            throw new BusinessException(400, minimum == 1 ? "请上传照片证据" : "请上传至少两张不同的资质图片");
        }
        var objects = urls.stream().map(url -> directory + url.substring(prefix.length())).toList();
        var records = fileRecordMapper.selectList(new LambdaQueryWrapper<FileRecord>()
                .select(FileRecord::getObject_name_wsh).eq(FileRecord::getUser_id_wsh, userId)
                .eq(FileRecord::getPurpose_wsh, purpose).in(FileRecord::getObject_name_wsh, objects));
        if (!records.stream().map(FileRecord::getObject_name_wsh).toList().containsAll(objects)) {
            throw new BusinessException(400, "请使用本人上传的" + label + "图片");
        }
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
