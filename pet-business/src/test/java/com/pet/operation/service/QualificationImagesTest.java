package com.pet.operation.service;

import com.pet.common.BusinessException;
import com.pet.operation.entity.FileRecord;
import com.pet.operation.mapper.FileRecordMapper;
import com.pet.operation.service.impl.MinIoService;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QualificationImagesTest {
    @Test
    void complaintRequiresAtLeastOneOwnedComplaintUpload() {
        var mapper = mock(FileRecordMapper.class);
        var minio = mock(MinIoService.class);
        var service = new FileRecordService(mapper, minio);
        when(minio.getFileUrl("complaints/")).thenReturn("/minio/complaints/");
        String url = "/minio/complaints/photo.jpg";
        assertThrows(BusinessException.class, () -> service.requireComplaintImages(1L, "/minio/qualifications/photo.jpg"));
        verifyNoInteractions(mapper);
        var record = new FileRecord();
        record.setObject_name_wsh("complaints/photo.jpg");
        when(mapper.selectList(any())).thenReturn(List.of()).thenReturn(List.of(record));
        assertThrows(BusinessException.class, () -> service.requireComplaintImages(2L, url));
        service.requireComplaintImages(1L, url);
        assertThrows(BusinessException.class, () -> service.requireComplaintImages(1L, url + ",/minio/complaints/other.jpg"));
    }

    @Test
    void needsTwoDifferentUploadsBelongingToApplicant() {
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(
                new org.apache.ibatis.builder.MapperBuilderAssistant(new com.baomidou.mybatisplus.core.MybatisConfiguration(), ""), FileRecord.class);
        var mapper = mock(FileRecordMapper.class);
        var minio = mock(MinIoService.class);
        var service = new FileRecordService(mapper, minio);
        String prefix = "https://storage/pet/qualifications/";
        when(minio.getFileUrl("qualifications/")).thenReturn(prefix);
        String front = prefix + "front.jpg", back = prefix + "back.jpg";
        for (String invalid : new String[]{null, "", front, front + "," + front, front + ",https://other/back.jpg"}) {
            assertThrows(BusinessException.class, () -> service.requireQualificationImages(1L, invalid));
        }
        verifyNoInteractions(mapper);
        FileRecord a = new FileRecord(), b = new FileRecord();
        a.setObject_name_wsh("qualifications/front.jpg");
        b.setObject_name_wsh("qualifications/back.jpg");
        when(mapper.selectList(any())).thenReturn(List.of(a)).thenReturn(List.of(a,b));
        assertThrows(BusinessException.class, () -> service.requireQualificationImages(1L, front + "," + back));
        service.requireQualificationImages(1L, front + "," + back);
    }
}
