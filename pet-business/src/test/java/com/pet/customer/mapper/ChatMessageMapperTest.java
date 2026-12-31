package com.pet.customer.mapper;

import com.pet.customer.dto.CsConversationDTO;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class ChatMessageMapperTest {
    private SqlSession session;
    private ChatMessageMapper mapper;

    @BeforeEach
    void setUp() throws SQLException {
        var db = new UnpooledDataSource("org.h2.Driver", "jdbc:h2:mem:;MODE=MySQL", "sa", "");
        var config = new Configuration(new Environment("test", new JdbcTransactionFactory(), db));
        config.addMapper(ChatMessageMapper.class);
        config.addMapper(MerchantCustomerServiceMapper.class);
        session = new SqlSessionFactoryBuilder().build(config).openSession();
        mapper = session.getMapper(ChatMessageMapper.class);
        try (var sql = session.getConnection().createStatement()) {
            sql.execute("""
                    CREATE TABLE user_wsh(id_wsh BIGINT, nickname_wsh VARCHAR, username_wsh VARCHAR,
                                          avatar_wsh VARCHAR, deleted_wsh INT);
                    CREATE TABLE role_wsh(id_wsh BIGINT, code_wsh VARCHAR, deleted_wsh INT);
                    CREATE TABLE user_role_wsh(user_id_wsh BIGINT, role_id_wsh BIGINT, deleted_wsh INT);
                    CREATE TABLE merchant_customer_service_wsh(user_id_wsh BIGINT, merchant_id_wsh BIGINT,
                                                               status_wsh VARCHAR, deleted_wsh INT);
                    CREATE TABLE merchant_wsh(id_wsh BIGINT, user_id_wsh BIGINT, name_wsh VARCHAR, deleted_wsh INT);
                    CREATE TABLE keeper_wsh(id_wsh BIGINT, user_id_wsh BIGINT, deleted_wsh INT);
                    CREATE TABLE pet_order_wsh(id_wsh BIGINT, owner_id_wsh BIGINT, merchant_id_wsh BIGINT,
                                               keeper_id_wsh BIGINT, deleted_wsh INT);
                    CREATE TABLE chat_message_wsh(id_wsh BIGINT, from_user_id_wsh BIGINT, to_user_id_wsh BIGINT,
                                                  order_id_wsh BIGINT, content_wsh VARCHAR, read_wsh INT,
                                                  deleted_wsh INT, created_at_wsh TIMESTAMP DEFAULT CURRENT_TIMESTAMP);
                    INSERT INTO merchant_wsh VALUES (3, 31, '甲店', 0), (4, 41, '乙店', 0);
                    INSERT INTO keeper_wsh VALUES (2, 21, 0);
                    INSERT INTO pet_order_wsh VALUES (1, 10, 3, 2, 0), (2, 10, 4, NULL, 0), (3, 10, 3, NULL, 1);
                    INSERT INTO chat_message_wsh(id_wsh, from_user_id_wsh, to_user_id_wsh, order_id_wsh,
                                                 content_wsh, read_wsh, deleted_wsh) VALUES
                        (1, 10, 31, NULL, '普通私聊', 0, 0),
                        (2, 10, 31, 1, '订单咨询', 0, 0),
                        (3, 31, 10, 1, '回复', 0, 0),
                        (4, 10, 31, 2, '其他门店', 0, 0),
                        (5, 10, 31, 3, '已删除订单', 0, 0),
                        (6, 10, 21, 1, '现任照护师', 0, 0),
                        (7, 10, 22, 1, '原照护师', 0, 0),
                        (8, 10, 41, 2, '未指派照护师', 0, 0),
                        (9, 10, 31, 1, '已删除消息', 0, 1);
                    """);
        }
    }

    @AfterEach
    void closeSession() {
        session.close();
    }

    @Test
    void activeSupportExcludesOwnStoreAndStaleRolesInBothDirections() throws SQLException {
        try (var sql = session.getConnection().createStatement()) {
            sql.execute("""
                    INSERT INTO role_wsh VALUES (1, 'CUSTOMER_SERVICE', 0), (2, 'MERCHANT', 0);
                    INSERT INTO user_role_wsh VALUES (31, 1, 0), (31, 2, 0), (41, 2, 0),
                        (50, 1, 1), (51, 1, 0), (52, 1, 0), (53, 1, 0);
                    INSERT INTO merchant_customer_service_wsh VALUES
                        (31, 3, 'approved', 0), (31, 4, 'approved', 0), (41, 3, 'approved', 0),
                        (50, 3, 'approved', 0), (51, 3, 'terminated', 0), (52, 3, 'approved', 1),
                        (53, 3, 'approved', 0);
                    """);
        }
        var staff = session.getMapper(MerchantCustomerServiceMapper.class);
        assertThat(staff.selectApprovedMerchantIds(31L)).containsExactly(4L);
        assertThat(staff.selectApprovedMerchantIds(41L)).isEmpty();
        assertThat(staff.selectApprovedCsUserIds(3L)).containsExactly(53L);
        assertThat(staff.selectApprovedCsUserIds(4L)).containsExactly(31L);
        assertThat(mapper.selectConversations(10L, false))
                .filteredOn(c -> c.getOther_user_id_wsh().equals(31L))
                .extracting(CsConversationDTO::getOrder_id_wsh, CsConversationDTO::getMerchant_name_wsh)
                .containsExactly(tuple(2L, "乙店"), tuple(1L, "甲店"), tuple(null, "乙店"));
    }

    @Test
    void supportChatsRequireTheOwnerAndCurrentEmploymentAtThisStore() throws SQLException {
        try (var sql = session.getConnection().createStatement()) {
            sql.execute("""
                    INSERT INTO role_wsh VALUES (1, 'CUSTOMER_SERVICE', 0);
                    INSERT INTO user_role_wsh VALUES (53, 1, 0);
                    INSERT INTO merchant_customer_service_wsh VALUES
                        (53, 3, 'approved', 0), (53, 4, 'terminated', 0);
                    INSERT INTO chat_message_wsh(id_wsh, from_user_id_wsh, to_user_id_wsh, order_id_wsh,
                                                 content_wsh, read_wsh, deleted_wsh) VALUES
                        (10, 10, 53, 1, '同单咨询', 0, 0),
                        (11, 53, 10, 1, '同单答复', 0, 0),
                        (12, 10, 53, 2, '已离职', 0, 0),
                        (13, 21, 53, 1, '非宠物主', 0, 0);
                    """);
        }
        assertThat(mapper.selectConversations(53L, false))
                .extracting(CsConversationDTO::getOther_user_id_wsh, CsConversationDTO::getOrder_id_wsh,
                        CsConversationDTO::getUnread_count_wsh)
                .containsExactly(tuple(10L, 1L, 1L));
        assertThat(mapper.selectConversations(10L, false))
                .filteredOn(c -> c.getOther_user_id_wsh().equals(53L))
                .extracting(CsConversationDTO::getOrder_id_wsh, CsConversationDTO::getLast_message_wsh)
                .containsExactly(tuple(1L, "同单答复"));
    }

    @Test
    void merchantSeesOwnPrivateChatsAndCurrentStoreOrderOnly() {
        assertThat(mapper.selectConversations(31L, false))
                .extracting(CsConversationDTO::getOrder_id_wsh, CsConversationDTO::getLast_message_wsh,
                        CsConversationDTO::getUnread_count_wsh)
                .containsExactly(tuple(1L, "回复", 1L), tuple(null, "普通私聊", 1L));
        assertThat(mapper.selectConversations(41L, false))
                .extracting(CsConversationDTO::getOrder_id_wsh).containsExactly(2L);
    }

    @Test
    void reassignedOrdersAreHiddenForBothThePreviousKeeperAndTheirCounterpart() {
        assertThat(mapper.selectConversations(22L, false)).isEmpty();
        assertThat(mapper.selectConversations(21L, false))
                .extracting(CsConversationDTO::getOrder_id_wsh).containsExactly(1L);
        assertThat(mapper.selectConversations(10L, false))
                .extracting(CsConversationDTO::getOther_user_id_wsh, CsConversationDTO::getOrder_id_wsh)
                .containsExactly(tuple(41L, 2L), tuple(21L, 1L), tuple(31L, 1L), tuple(31L, null));
    }

    @Test
    void adminKeepsOwnOrderHistoryWithoutSeeingOtherUsersChats() {
        assertThat(mapper.selectConversations(22L, true))
                .extracting(CsConversationDTO::getOrder_id_wsh).containsExactly(1L);
        assertThat(mapper.selectConversations(99L, true)).isEmpty();
    }
}
