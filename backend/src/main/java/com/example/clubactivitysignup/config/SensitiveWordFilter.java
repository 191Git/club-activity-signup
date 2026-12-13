package com.example.clubactivitysignup.config;

import com.example.clubactivitysignup.common.BizException;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * 敏感词过滤：启动时从 classpath:sensitive-words.txt 读入词库。
 * <p>词库内容不写日志、不返回给前端，命中时统一抛出 400。</p>
 */
@Component
public class SensitiveWordFilter {

    private Set<String> words = Collections.emptySet();

    @PostConstruct
    void load() {
        Set<String> loaded = new HashSet<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource("sensitive-words.txt").getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String word = line.trim().toLowerCase(Locale.ROOT);
                if (!word.isEmpty() && !word.startsWith("#")) {
                    loaded.add(word);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("敏感词库加载失败", e);
        }
        this.words = Collections.unmodifiableSet(loaded);
    }

    public boolean containsBanned(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        for (String word : words) {
            if (normalized.contains(word)) {
                return true;
            }
        }
        return false;
    }

    /** 命中敏感词直接抛 400，供评论/私信/举报复用。 */
    public void assertClean(String text) {
        if (containsBanned(text)) {
            throw new BizException(400, "内容包含不雅词汇，请修改后再发布");
        }
    }
}
