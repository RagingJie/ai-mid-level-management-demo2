package com.example.aiplatform.student.api;

import com.example.aiplatform.common.api.ApiResponse;
import com.example.aiplatform.student.api.dto.StudentProfileResponse;
import com.example.aiplatform.student.application.StudentProfileService;
import jakarta.validation.constraints.Pattern;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生画像查询接口；类级 @Validated 用于启用路径变量格式校验。
 */
@Validated
@RestController
@RequestMapping("/api/v1/students")
public class StudentController {

    /** 学生画像应用服务。 */
    private final StudentProfileService studentProfileService;

    /**
     * 注入学生画像应用服务。
     *
     * @param studentProfileService 学生画像服务
     */
    public StudentController(StudentProfileService studentProfileService) {
        this.studentProfileService = studentProfileService;
    }

    /**
     * 根据学号查询脱敏画像；@Pattern 限制示例学号为 S 加七位数字。
     *
     * @param studentId 学生学号
     * @return 脱敏学生画像
     */
    @GetMapping("/{studentId}/profile")
    public ApiResponse<StudentProfileResponse> getProfile(
            @PathVariable
            @Pattern(regexp = "^S\\d{7}$", message = "学号必须为 S 加七位数字")
            String studentId) {
        return ApiResponse.success(studentProfileService.getProfile(studentId));
    }
}
