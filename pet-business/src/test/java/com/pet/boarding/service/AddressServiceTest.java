package com.pet.boarding.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pet.boarding.dto.AddressCreateRequestDTO;
import com.pet.boarding.dto.AddressUpdateRequestDTO;
import com.pet.boarding.entity.Address;
import com.pet.boarding.mapper.AddressMapper;
import com.pet.common.BusinessException;
import jakarta.validation.Validation;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AddressServiceTest {
    private final AddressMapper mapper = mock(AddressMapper.class);
    private final AddressService service = new AddressService(mapper);

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Address.class);
    }

    @Test
    void onlyNameAndPhoneAreNeededAndLegacyFieldsStayPrivate() throws Exception {
        AddressCreateRequestDTO dto = new AddressCreateRequestDTO();
        dto.setName_wsh(" 测试联系人 ");
        dto.setPhone_wsh(" 0000000 ");
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertTrue(validator.validate(dto).isEmpty());
            var edit = new AddressUpdateRequestDTO();
            edit.setName_wsh("  ");
            edit.setPhone_wsh("0".repeat(21));
            assertEquals(2, validator.validate(edit).size());
            edit.setName_wsh("测试联系人");
            edit.setPhone_wsh("1-2-3-4-5");
            assertEquals(1, validator.validate(edit).size());
            edit.setPhone_wsh("010-0000");
            assertTrue(validator.validate(edit).isEmpty());
        }
        Address first = service.create(1L, dto);
        verify(mapper).insert(first);
        assertEquals("", first.getAddress_wsh());
        first.setId_wsh(10L);
        first.setAddress_wsh("历史地址");
        var json = new ObjectMapper();
        assertEquals(json.readTree("""
                {"id_wsh":10,"name_wsh":"测试联系人","phone_wsh":"0000000","is_default_wsh":1}
                """), json.readTree(json.writeValueAsString(service.toDTO(first))));
    }

    @Test
    void addingRespectsCurrentDefaultAndDeletingItPromotesFirstRemainingContact() {
        when(mapper.exists(any())).thenReturn(true);
        var dto = new AddressCreateRequestDTO();
        dto.setName_wsh("测试联系人");
        dto.setPhone_wsh("0000000");
        Address second = service.create(1L, dto);
        assertEquals(0, second.getIs_default_wsh());
        second.setId_wsh(20L);
        when(mapper.selectById(20L)).thenReturn(second);
        service.setDefault(1L, 20L);
        assertEquals(1, second.getIs_default_wsh());
        verify(mapper).updateById(second);

        Address remaining = new Address();
        when(mapper.selectOne(any())).thenReturn(remaining);
        service.delete(1L, 20L);
        verify(mapper).deleteById(20L);
        assertEquals(1, remaining.getIs_default_wsh());
        verify(mapper).updateById(remaining);
    }

    @Test
    void missingContactCannotClearTheCurrentDefault() {
        assertThrows(BusinessException.class, () -> service.setDefault(1L, 99L));
        verify(mapper, never()).update(any(), any());
    }
}
