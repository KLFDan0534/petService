package com.pet.boarding.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.pet.boarding.dto.AddressCreateRequestDTO;
import com.pet.boarding.dto.AddressDTO;
import com.pet.boarding.dto.AddressUpdateRequestDTO;
import com.pet.boarding.entity.Address;
import com.pet.boarding.mapper.AddressMapper;
import com.pet.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AddressService {
    private final AddressMapper addressMapper;

    public List<Address> listByUser(Long userId) {
        return addressMapper.selectList(contacts(userId));
    }

    private LambdaQueryWrapper<Address> contacts(Long userId) {
        return new LambdaQueryWrapper<Address>()
                .eq(Address::getUser_id_wsh, userId)
                .orderByDesc(Address::getIs_default_wsh)
                .orderByDesc(Address::getCreated_at_wsh)
                .orderByDesc(Address::getId_wsh);
    }

    public Address getById(Long userId, Long id) {
        Address contact = addressMapper.selectById(id);
        if (contact == null || !contact.getUser_id_wsh().equals(userId)) {
            throw new BusinessException("联系人不存在");
        }
        return contact;
    }

    @Transactional
    public Address create(Long userId, AddressCreateRequestDTO dto) {
        addressMapper.lockOwner(userId);
        boolean hasDefault = addressMapper.exists(new LambdaQueryWrapper<Address>()
                .eq(Address::getUser_id_wsh, userId)
                .eq(Address::getIs_default_wsh, 1));
        Address contact = new Address();
        contact.setUser_id_wsh(userId);
        contact.setName_wsh(dto.getName_wsh().trim());
        contact.setPhone_wsh(dto.getPhone_wsh().trim());
        contact.setIs_default_wsh(hasDefault ? 0 : 1);
        addressMapper.insert(contact);
        return contact;
    }

    @Transactional
    public Address update(Long userId, Long id, AddressUpdateRequestDTO dto) {
        addressMapper.lockOwner(userId);
        Address contact = getById(userId, id);
        contact.setName_wsh(dto.getName_wsh().trim());
        contact.setPhone_wsh(dto.getPhone_wsh().trim());
        addressMapper.updateById(contact);
        return contact;
    }

    @Transactional
    public void delete(Long userId, Long id) {
        addressMapper.lockOwner(userId);
        Address contact = getById(userId, id);
        addressMapper.deleteById(id);
        if (Integer.valueOf(1).equals(contact.getIs_default_wsh())) {
            Address next = addressMapper.selectOne(contacts(userId).last("LIMIT 1"));
            if (next != null) {
                next.setIs_default_wsh(1);
                addressMapper.updateById(next);
            }
        }
    }

    @Transactional
    public void setDefault(Long userId, Long id) {
        addressMapper.lockOwner(userId);
        Address contact = getById(userId, id);
        addressMapper.update(null, new LambdaUpdateWrapper<Address>()
                .eq(Address::getUser_id_wsh, userId)
                .eq(Address::getIs_default_wsh, 1)
                .set(Address::getIs_default_wsh, 0));
        contact.setIs_default_wsh(1);
        addressMapper.updateById(contact);
    }

    public AddressDTO toDTO(Address contact) {
        AddressDTO dto = new AddressDTO();
        dto.setId_wsh(contact.getId_wsh());
        dto.setName_wsh(contact.getName_wsh());
        dto.setPhone_wsh(contact.getPhone_wsh());
        dto.setIs_default_wsh(contact.getIs_default_wsh());
        return dto;
    }
}
