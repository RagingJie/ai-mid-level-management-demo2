package com.example.aiplatform.student.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * 本地 JSON 中的原始学生记录；全部数据均为虚构模拟数据。
 *
 * @param studentId 学号
 * @param name 姓名
 * @param idNumber 身份证号
 * @param phone 手机号
 * @param email 邮箱
 * @param className 班级
 * @param tags 学生画像标签
 * @param remark 画像备注
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StudentRecord(
        String studentId,
        String name,
        String idNumber,
        String phone,
        String email,
        String className,
        List<String> tags,
        String remark) {
}
