package com.example.aiplatform.student.api.dto;

import java.util.List;

/**
 * 脱敏后的学生画像响应。
 *
 * @param studentId 学号
 * @param name 脱敏姓名
 * @param idNumber 脱敏身份证号
 * @param phone 脱敏手机号
 * @param email 脱敏邮箱
 * @param className 班级
 * @param tags 脱敏画像标签
 * @param remark 脱敏备注
 */
public record StudentProfileResponse(
        String studentId,
        String name,
        String idNumber,
        String phone,
        String email,
        String className,
        List<String> tags,
        String remark) {

    /**
     * 将标签列表设为不可变。
     */
    public StudentProfileResponse {
        tags = List.copyOf(tags);
    }
}
