package com.example.clubactivitysignup.common;

import java.util.Locale;

/**
 * 匿名昵称：同一用户稳定得到同一个「匿名同学#xxxx」，绝不暴露 userId / username / realName。
 */
public final class AnonymousNames {

    private AnonymousNames() {
    }

    public static String of(Long userId) {
        if (userId == null) {
            return "匿名同学";
        }
        int suffix = Math.abs(Long.hashCode(userId)) % 10000;
        return String.format(Locale.ROOT, "匿名同学#%04d", suffix);
    }
}
