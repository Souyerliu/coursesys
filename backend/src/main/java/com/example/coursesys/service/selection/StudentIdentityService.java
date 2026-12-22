package com.example.coursesys.service.selection;

import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.entity.StudentProfile;
import com.example.coursesys.mapper.StudentProfileMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 把登录账号的 {@code sys_user.id} 解析为选课业务使用的 {@code student_profile.id}。
 */
@Service
@RequiredArgsConstructor
public class StudentIdentityService {

    private final StudentProfileMapper studentProfileMapper;

    public long requireStudentId(long userId) {
        StudentProfile profile = studentProfileMapper.selectByUserId(userId);
        if (profile == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "学生档案不存在");
        }
        return profile.getId();
    }
}
