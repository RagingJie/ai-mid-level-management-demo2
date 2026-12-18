package com.example.aiplatform.student.application;

import com.example.aiplatform.common.exception.BusinessException;
import com.example.aiplatform.common.security.SensitiveDataMasker;
import com.example.aiplatform.student.api.dto.StudentProfileResponse;
import com.example.aiplatform.student.domain.StudentRecord;
import com.example.aiplatform.student.repository.JsonStudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * 学生画像应用服务，在返回前对原始 JSON 数据统一脱敏。
 */
@Service
public class StudentProfileService {

    /** 本地学生数据仓库。 */
    private final JsonStudentRepository studentRepository;

    /**
     * 注入学生数据仓库。
     *
     * @param studentRepository 学生数据仓库
     */
    public StudentProfileService(JsonStudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    /**
     * 查询学生画像；不存在时返回稳定的 40401 业务错误。
     *
     * @param studentId 学号
     * @return 脱敏学生画像
     */
    public StudentProfileResponse getProfile(String studentId) {
        StudentRecord student = studentRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException(40401, HttpStatus.NOT_FOUND, "学生不存在"));
        return new StudentProfileResponse(
                student.studentId(),
                SensitiveDataMasker.maskName(student.name()),
                SensitiveDataMasker.mask(student.idNumber()),
                SensitiveDataMasker.mask(student.phone()),
                SensitiveDataMasker.mask(student.email()),
                student.className(),
                student.tags().stream().map(SensitiveDataMasker::mask).toList(),
                SensitiveDataMasker.mask(student.remark()));
    }
}
