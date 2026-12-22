package com.pet.pet.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CareRecordCreateRequestDTO extends CareRecordRequestDTO {
    private Long order_id_wsh;
}
