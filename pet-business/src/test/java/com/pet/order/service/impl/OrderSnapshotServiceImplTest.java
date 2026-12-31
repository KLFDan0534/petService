package com.pet.order.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pet.boarding.entity.ServiceItem;
import com.pet.order.entity.OrderSnapshot;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderSnapshotMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * U3 RED: 订单快照必须冻结服务版本与计价来源 —— service_snapshot 含 version_wsh，
 * price_snapshot 含 price_per_day，确保服务改价后历史订单仍保有下单时的服务价格。
 */
@ExtendWith(MockitoExtension.class)
class OrderSnapshotServiceImplTest {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private static final ObjectMapper TEST_MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    @Mock private OrderSnapshotMapper orderSnapshotMapper;

    private OrderSnapshotServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OrderSnapshotServiceImpl(orderSnapshotMapper,
                new ObjectMapper().registerModule(new JavaTimeModule()));
    }

    @Test
    void oldAddressSnapshotsReturnOnlyTimesAndContactWithoutRewritingStoredJson() {
        var old = new OrderSnapshot();
        old.setOrder_id_wsh(1L);
        String original = """
                {"delivery_address_wsh":"旧住址","pickup_address_wsh":"旧住址","delivery_latitude_wsh":30,
                 "pickup_longitude_wsh":120,"delivery_time_wsh":"10:00","emergency_contact_name_wsh":"联系人"}
                """;
        old.setAddress_snapshot_wsh(original);
        var empty = new OrderSnapshot();
        empty.setOrder_id_wsh(2L);
        empty.setAddress_snapshot_wsh("null");
        when(orderSnapshotMapper.selectList(any())).thenReturn(List.of(old, empty));

        var snapshots = service.findDTOMapByOrderIds(Set.of(1L, 2L));
        assertEquals(Map.of("delivery_time_wsh", "10:00", "emergency_contact_name_wsh", "联系人"),
                snapshots.get(1L).getAddress_snapshot_wsh());
        assertEquals(Map.of(), snapshots.get(2L).getAddress_snapshot_wsh());
        assertEquals(original, old.getAddress_snapshot_wsh());
    }

    @Test
    void serviceSnapshotFreezesVersionAndPrice() throws Exception {
        ServiceItem serviceItem = new ServiceItem();
        serviceItem.setId_wsh(9L);
        serviceItem.setName_wsh("标准寄养");
        serviceItem.setPrice_wsh(new BigDecimal("120.00"));
        serviceItem.setUnit_wsh("day");
        serviceItem.setUpdated_at_wsh(LocalDateTime.of(2026, 8, 11, 13, 45, 20));

        PetOrder order = new PetOrder();
        order.setId_wsh(1L);
        order.setOrder_no_wsh("ORD-U3-1");
        order.setQuantity_wsh(3);
        order.setTotal_amount_wsh(new BigDecimal("360.00"));
        order.setStart_date_wsh(java.time.LocalDate.of(2026, 8, 12));
        order.setEnd_date_wsh(java.time.LocalDate.of(2026, 8, 15));

        service.createForOrder(order, null, null, null, null, serviceItem);

        ArgumentCaptor<OrderSnapshot> captor = ArgumentCaptor.forClass(OrderSnapshot.class);
        verify(orderSnapshotMapper).insert(captor.capture());
        OrderSnapshot snapshot = captor.getValue();

        Map<String, Object> svc = TEST_MAPPER.readValue(snapshot.getService_snapshot_wsh(), MAP_TYPE);
        assertEquals(9L, ((Number) svc.get("id_wsh")).longValue());
        assertEquals("标准寄养", svc.get("name_wsh"));
        assertEquals(0, new BigDecimal(String.valueOf(svc.get("price_wsh"))).compareTo(new BigDecimal("120.00")));
        assertEquals("day", svc.get("unit_wsh"));
        assertEquals("2026-08-11T13:45:20", svc.get("version_wsh"));

        Map<String, Object> price = TEST_MAPPER.readValue(snapshot.getPrice_snapshot_wsh(), MAP_TYPE);
        assertEquals(0, new BigDecimal(String.valueOf(price.get("total_amount_wsh"))).compareTo(new BigDecimal("360.00")));
        assertEquals(3, ((Number) price.get("quantity_wsh")).intValue());
    }

    @Test
    void serviceSnapshotHandlesNullService() throws Exception {
        PetOrder order = new PetOrder();
        order.setId_wsh(2L);
        order.setOrder_no_wsh("ORD-U3-2");

        service.createForOrder(order, null, null, null, null, null);

        ArgumentCaptor<OrderSnapshot> captor = ArgumentCaptor.forClass(OrderSnapshot.class);
        verify(orderSnapshotMapper).insert(captor.capture());
        Map<String, Object> svc = TEST_MAPPER.readValue(captor.getValue().getService_snapshot_wsh(), MAP_TYPE);
        assertNotNull(svc);
        assertEquals(0, svc.size());
    }

    @Test
    void snapshotFreezesBillingFieldsAndMedia() throws Exception {
        ServiceItem serviceItem = new ServiceItem();
        serviceItem.setId_wsh(10L);
        serviceItem.setName_wsh("到店洗护");
        serviceItem.setPrice_wsh(new BigDecimal("88.00"));
        serviceItem.setUnit_wsh("session");
        serviceItem.setBooking_mode_wsh("slot");
        serviceItem.setDuration_minutes_wsh(60);
        serviceItem.setImages_wsh("[\"https://cdn.example.com/a.png\"]");
        serviceItem.setUpdated_at_wsh(LocalDateTime.of(2026, 8, 12, 9, 0, 0));

        PetOrder order = new PetOrder();
        order.setId_wsh(3L);
        order.setOrder_no_wsh("ORD-MU-3");
        order.setBilling_unit_wsh("session");
        order.setQuantity_wsh(1);
        order.setUnit_price_wsh(new BigDecimal("88.00"));
        order.setDuration_minutes_wsh(60);
        order.setTotal_amount_wsh(new BigDecimal("88.00"));
        order.setStart_date_wsh(java.time.LocalDate.of(2026, 8, 12));
        order.setEnd_date_wsh(java.time.LocalDate.of(2026, 8, 12));

        service.createForOrder(order, null, null, null, null, serviceItem);

        ArgumentCaptor<OrderSnapshot> captor = ArgumentCaptor.forClass(OrderSnapshot.class);
        verify(orderSnapshotMapper).insert(captor.capture());
        OrderSnapshot snapshot = captor.getValue();

        Map<String, Object> svc = TEST_MAPPER.readValue(snapshot.getService_snapshot_wsh(), MAP_TYPE);
        assertEquals("slot", svc.get("booking_mode_wsh"));
        assertEquals(60, ((Number) svc.get("duration_minutes_wsh")).intValue());
        assertEquals("[\"https://cdn.example.com/a.png\"]", svc.get("images_wsh"));

        Map<String, Object> price = TEST_MAPPER.readValue(snapshot.getPrice_snapshot_wsh(), MAP_TYPE);
        assertEquals("session", price.get("billing_unit_wsh"));
        assertEquals(1, ((Number) price.get("quantity_wsh")).intValue());
        assertEquals(0, new BigDecimal(String.valueOf(price.get("unit_price_wsh"))).compareTo(new BigDecimal("88.00")));
        assertEquals(60, ((Number) price.get("duration_minutes_wsh")).intValue());
        assertEquals(0, new BigDecimal(String.valueOf(price.get("total_amount_wsh"))).compareTo(new BigDecimal("88.00")));
    }

    /** 按夜订单保留下单时的价格与预约时间。 */
    @Test
    void nightOrderFreezesPricingRuleSnapshot() throws Exception {
        ServiceItem serviceItem = new ServiceItem();
        serviceItem.setId_wsh(11L);
        serviceItem.setName_wsh("标准寄养");
        serviceItem.setPrice_wsh(new BigDecimal("150.00"));
        serviceItem.setUnit_wsh("night");

        PetOrder order = new PetOrder();
        order.setId_wsh(4L);
        order.setOrder_no_wsh("ORD-NIGHT-4");
        order.setDelivery_address_wsh("测试门店");
        order.setPickup_address_wsh("测试门店");
        order.setEmergency_contact_name_wsh("测试联系人");
        order.setEmergency_contact_phone_wsh("00000000");
        order.setBilling_unit_wsh("night");
        order.setQuantity_wsh(3);
        order.setUnit_price_wsh(new BigDecimal("150.00"));
        order.setDuration_minutes_wsh(1440);
        order.setStart_date_wsh(java.time.LocalDate.of(2026, 6, 1));
        order.setEnd_date_wsh(java.time.LocalDate.of(2026, 6, 4));
        order.setDelivery_time_wsh(LocalDateTime.of(2026, 6, 1, 11, 0));
        order.setPickup_time_wsh(LocalDateTime.of(2026, 6, 4, 14, 30));
        order.setTotal_amount_wsh(new BigDecimal("450.00"));
        order.setFinal_amount_wsh(new BigDecimal("450.00"));
        order.setSettlement_amount_wsh(new BigDecimal("450.00"));

        service.createForOrder(order, null, null, null, null, serviceItem);

        ArgumentCaptor<OrderSnapshot> captor = ArgumentCaptor.forClass(OrderSnapshot.class);
        verify(orderSnapshotMapper).insert(captor.capture());
        Map<String, Object> address = TEST_MAPPER.readValue(
                captor.getValue().getAddress_snapshot_wsh(), MAP_TYPE);
        assertEquals("测试门店", address.get("delivery_address_wsh"));
        assertEquals("测试门店", address.get("pickup_address_wsh"));
        assertEquals("测试联系人", address.get("emergency_contact_name_wsh"));
        assertEquals("00000000", address.get("emergency_contact_phone_wsh"));
        Map<String, Object> price = TEST_MAPPER.readValue(
                captor.getValue().getPrice_snapshot_wsh(), MAP_TYPE);

        assertEquals(3, ((Number) price.get("quantity_wsh")).intValue());
        assertEquals(0, new BigDecimal(price.get("settlement_amount_wsh").toString()).compareTo(new BigDecimal("450.00")));
    }
}
