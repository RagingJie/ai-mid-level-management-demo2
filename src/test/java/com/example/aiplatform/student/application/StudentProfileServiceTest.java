package com.example.aiplatform.student.application;

import com.example.aiplatform.common.exception.BusinessException;
import com.example.aiplatform.student.api.dto.StudentProfileResponse;
import com.example.aiplatform.student.domain.StudentRecord;
import com.example.aiplatform.student.repository.JsonStudentRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 学生画像查询与脱敏测试。
 */
class StudentProfileServiceTest {

    /** 模拟学生仓库，避免测试依赖外部文件。 */
    private final JsonStudentRepository repository = mock(JsonStudentRepository.class);

    /** 被测学生画像服务。 */
    private final StudentProfileService service = new StudentProfileService(repository);

    /**
     * 验证返回画像不包含原始姓名、手机号、身份证号和邮箱。
     */
    @Test
    void shouldReturnMaskedProfile() {
        StudentRecord record = new StudentRecord("S2024001", "张晓明", "110101200601011238",
                "13800138000", "zhangxm@example.com", "高二（1）班",
                List.of("学习稳定"), "联系电话 13800138000");
        when(repository.findById("S2024001")).thenReturn(Optional.of(record));

        StudentProfileResponse response = service.getProfile("S2024001");

        assertThat(response.name()).isEqualTo("张*明");
        assertThat(response.phone()).isEqualTo("138****8000");
        assertThat(response.idNumber()).isEqualTo("110101********1238");
        assertThat(response.email()).isEqualTo("z***@example.com");
        assertThat(response.remark()).doesNotContain("13800138000");
    }

    /**
     * 验证不存在的学生映射为 40401。
     */
    @Test
    void shouldRejectUnknownStudent() {
        when(repository.findById("S9999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getProfile("S9999999"))
                .isInstanceOf(BusinessException.class)
                .extracting(exception -> ((BusinessException) exception).getCode())
                .isEqualTo(40401);
    }
}
