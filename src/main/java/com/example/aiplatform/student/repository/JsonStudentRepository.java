package com.example.aiplatform.student.repository;

import com.example.aiplatform.config.RagProperties;
import com.example.aiplatform.student.domain.StudentRecord;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 从本地 JSON 文件加载模拟学生数据，启动后使用不可变内存索引。
 */
@Repository
public class JsonStudentRepository {

    /** 学号到学生记录的不可变索引。 */
    private final Map<String, StudentRecord> students;

    /**
     * 在应用启动时加载并校验学生数据文件。
     *
     * @param objectMapper Spring 管理的 JSON 转换器
     * @param properties 应用配置
     */
    public JsonStudentRepository(ObjectMapper objectMapper, RagProperties properties) {
        this.students = loadStudents(objectMapper, Path.of(properties.student().dataFile()));
    }

    /**
     * 按学号查询原始学生记录。
     *
     * @param studentId 学号
     * @return 可能存在的学生记录
     */
    public Optional<StudentRecord> findById(String studentId) {
        return Optional.ofNullable(students.get(studentId));
    }

    /**
     * 读取 JSON 数组并建立学号索引，重复学号会阻止应用启动。
     *
     * @param objectMapper JSON 转换器
     * @param dataFile 数据文件路径
     * @return 不可变学生索引
     */
    private Map<String, StudentRecord> loadStudents(ObjectMapper objectMapper, Path dataFile) {
        if (!Files.isRegularFile(dataFile)) {
            throw new IllegalStateException("学生数据文件不存在: " + dataFile.toAbsolutePath().normalize());
        }
        try {
            List<StudentRecord> records = objectMapper.readValue(dataFile.toFile(), new TypeReference<>() {
            });
            if (records.isEmpty()) {
                throw new IllegalStateException("学生数据文件不能为空数组");
            }
            return records.stream().collect(Collectors.toUnmodifiableMap(
                    StudentRecord::studentId, Function.identity()));
        } catch (IOException exception) {
            throw new IllegalStateException("学生数据文件解析失败", exception);
        }
    }
}
