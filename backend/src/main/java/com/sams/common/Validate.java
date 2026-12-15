package com.sams.common;

/**
 * 轻量参数校验工具，避免引入额外依赖。
 */
public final class Validate {

    private Validate() {
    }

    public static void notBlank(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new BusinessException(message);
        }
    }

    public static void notNull(Object value, String message) {
        if (value == null) {
            throw new BusinessException(message);
        }
    }

    public static void maxLength(String value, int max, String message) {
        if (value != null && value.length() > max) {
            throw new BusinessException(message);
        }
    }

    public static void isTrue(boolean condition, String message) {
        if (!condition) {
            throw new BusinessException(message);
        }
    }

    public static void password(String value, String lengthMessage) {
        isTrue(value != null && value.length() >= 6 && value.length() <= 20, lengthMessage);
        isTrue(!value.isBlank(), "密码不能全为空白字符");
    }

    public static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
