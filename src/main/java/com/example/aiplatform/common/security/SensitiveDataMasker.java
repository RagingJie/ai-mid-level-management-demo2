package com.example.aiplatform.common.security;

import java.util.regex.Pattern;

/**
 * 对模型结果、学生信息和日志文本执行一致的敏感数据脱敏。
 */
public final class SensitiveDataMasker {

    /** 中国大陆 18 位身份证号匹配规则，保留前六位和后四位。 */
    private static final Pattern ID_NUMBER_PATTERN =
            Pattern.compile("(?<!\\d)(\\d{6})\\d{8}(\\d{3}[\\dXx])(?!\\d)");

    /** 中国大陆手机号匹配规则，保留前三位和后四位。 */
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("(?<!\\d)(1[3-9]\\d)\\d{4}(\\d{4})(?!\\d)");

    /** 常见邮箱匹配规则，保留首字符和域名。 */
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "(?<![A-Za-z0-9._%+-])([A-Za-z0-9._%+-])([A-Za-z0-9._%+-]*)(@[A-Za-z0-9.-]+\\.[A-Za-z]{2,})(?![A-Za-z0-9._%+-])");

    /** 日志键值对中的敏感字段匹配规则，不保留字段值。 */
    private static final Pattern SENSITIVE_KEY_VALUE_PATTERN = Pattern.compile(
            "(?i)(authorization|api[-_]?key|password|access[-_]?token|token|phone|mobile|idNumber|email|realName)(\\s*[:=]\\s*)([^,;\\s]+)");

    /** Bearer 凭据匹配规则，不保留令牌内容。 */
    private static final Pattern BEARER_PATTERN = Pattern.compile("(?i)Bearer\\s+[A-Za-z0-9._~+/=-]+");

    /**
     * 工具类不允许实例化。
     */
    private SensitiveDataMasker() {
    }

    /**
     * 脱敏文本中的身份证号、手机号、邮箱、密钥和令牌。
     *
     * @param text 原始文本，可以为 null
     * @return 脱敏后的文本
     */
    public static String mask(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String masked = ID_NUMBER_PATTERN.matcher(text).replaceAll("$1********$2");
        masked = PHONE_PATTERN.matcher(masked).replaceAll("$1****$2");
        masked = EMAIL_PATTERN.matcher(masked).replaceAll("$1***$3");
        masked = BEARER_PATTERN.matcher(masked).replaceAll("Bearer ***");
        return SENSITIVE_KEY_VALUE_PATTERN.matcher(masked).replaceAll("$1$2***");
    }

    /**
     * 对姓名保留首尾字符，中间字符统一替换为星号。
     *
     * @param name 原始姓名
     * @return 脱敏姓名
     */
    public static String maskName(String name) {
        if (name == null || name.isEmpty()) {
            return name;
        }
        if (name.length() == 1) {
            return "*";
        }
        if (name.length() == 2) {
            return name.charAt(0) + "*";
        }
        return name.charAt(0) + "*".repeat(name.length() - 2) + name.charAt(name.length() - 1);
    }
}
