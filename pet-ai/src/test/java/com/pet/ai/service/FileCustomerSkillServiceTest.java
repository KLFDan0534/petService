package com.pet.ai.service;

import com.pet.ai.service.impl.FileCustomerSkillService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class FileCustomerSkillServiceTest {

    @Test
    void loadsPackagedSkillsAndExposesOnlySummariesInCatalog() throws Exception {
        Resource[] resources = new PathMatchingResourcePatternResolver().getResources("classpath*:skills/*/SKILL.md");
        var service = new FileCustomerSkillService(resources);

        assertEquals(5, resources.length);
        assertEquals(5, service.catalog().lines().count());
        assertTrue(service.catalog().contains("refund — 退款条件"));
        assertFalse(service.catalog().contains("退款资格"));
        assertEquals("退款与取消规则", service.get("refund").title());
        assertTrue(service.get("refund").content().contains("退款资格"));
        assertThrows(IllegalArgumentException.class, () -> service.get("../refund/SKILL.md"));
    }

    @Test
    void acceptsWindowsLineEndings() throws Exception {
        var service = new FileCustomerSkillService(new Resource[]{resource(markdown("refund").replace("\n", "\r\n"))});
        assertEquals("退款规则", service.get("refund").title());
    }

    @Test
    void rejectsEmptyAndDuplicateCatalogs() {
        assertThrows(IllegalStateException.class, () -> new FileCustomerSkillService(new Resource[0]));
        Resource skill = resource(markdown("refund"));
        assertThrows(IllegalStateException.class, () -> new FileCustomerSkillService(new Resource[]{skill, skill}));
    }

    @ParameterizedTest
    @ValueSource(strings = {"human", "../refund", "Refund", ""})
    void rejectsReservedOrInvalidNames(String name) {
        assertThrows(IllegalStateException.class,
                () -> new FileCustomerSkillService(new Resource[]{resource(markdown(name))}));
    }

    private String markdown(String name) {
        return "---\nname: " + name + "\ndescription: 退款咨询\n---\n# 退款规则\n\n真实退款规定。\n";
    }

    private Resource resource(String markdown) {
        return new ByteArrayResource(markdown.getBytes(StandardCharsets.UTF_8));
    }
}
