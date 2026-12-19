package com.pet.ai.service.impl;

import com.pet.ai.dto.CustomerSkill;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** 启动时加载 Skill，运行时按模型选择的名称查找。 */
@Service
public class FileCustomerSkillService {

    private static final Pattern FORMAT = Pattern.compile(
            "\\A---\\nname: ([a-z0-9]+(?:-[a-z0-9]+)*)\\ndescription: ([^\\n]+)\\n---\\n(.*)\\z",
            Pattern.DOTALL);

    private final Map<String, CustomerSkill> skills = new LinkedHashMap<>();

    public FileCustomerSkillService(@Value("classpath*:skills/*/SKILL.md") Resource[] resources) throws IOException {
        Arrays.sort(resources, Comparator.comparing(Resource::getDescription));
        for (Resource resource : resources) {
            String markdown;
            try (var input = resource.getInputStream()) {
                markdown = new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
            }
            var matcher = FORMAT.matcher(markdown);
            if (!matcher.matches()) {
                throw new IllegalStateException("客服 Skill 格式错误: " + resource.getDescription());
            }
            String name = matcher.group(1);
            String description = matcher.group(2).trim();
            String content = matcher.group(3).trim();
            if ("human".equals(name) || description.isEmpty() || !content.startsWith("# ")) {
                throw new IllegalStateException("客服 Skill 名称、简介或标题错误: " + name);
            }
            String title = content.lines().findFirst().orElseThrow().substring(2).trim();
            if (title.isEmpty()) {
                throw new IllegalStateException("客服 Skill 标题为空: " + name);
            }
            if (skills.putIfAbsent(name, new CustomerSkill(name, description, title, content)) != null) {
                throw new IllegalStateException("客服 Skill 名称重复: " + name);
            }
        }
        if (skills.isEmpty()) {
            throw new IllegalStateException("请提供 classpath:skills/*/SKILL.md 客服 Skill 文件");
        }
    }

    public String catalog() {
        return skills.values().stream()
                .map(skill -> skill.name() + " — " + skill.description())
                .collect(Collectors.joining("\n"));
    }

    public CustomerSkill get(String name) {
        CustomerSkill skill = skills.get(name);
        if (skill == null) {
            throw new IllegalArgumentException("未知客服 Skill: " + name);
        }
        return skill;
    }
}
