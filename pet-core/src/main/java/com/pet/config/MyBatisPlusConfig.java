package com.pet.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 配置类。
 * 注册分页拦截器，以及用于自动填充 created_at_wsh 和 updated_at_wsh 字段的元对象处理器。
 * @author: wsh
 * @date: 2026/06/24 11:05
 */
@Configuration
public class MyBatisPlusConfig {

    /**
     * 注册 MyBatis-Plus 分页拦截器。
     * @return 配置好的 MybatisPlusInterceptor 实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }

    /**
     * 注册元对象处理器：插入时自动填充 created_at_wsh 和 updated_at_wsh，
     * 更新时自动填充 updated_at_wsh。
     * @return MetaObjectHandler 实例
     * @author: wsh
     * @date: 2026/06/24 11:05
     */
    @Bean
    public MetaObjectHandler metaObjectHandler() {
        return new MetaObjectHandler() {
            @Override
            public void insertFill(MetaObject metaObject) {
                this.strictInsertFill(metaObject, "created_at_wsh", LocalDateTime.class, LocalDateTime.now());
                this.strictInsertFill(metaObject, "updated_at_wsh", LocalDateTime.class, LocalDateTime.now());
            }

            @Override
            public void updateFill(MetaObject metaObject) {
                this.strictUpdateFill(metaObject, "updated_at_wsh", LocalDateTime.class, LocalDateTime.now());
            }
        };
    }
}
