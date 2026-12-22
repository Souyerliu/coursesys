package com.example.coursesys.mapper;

import com.example.coursesys.enums.BidStatus;
import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.EnrollmentSource;
import com.example.coursesys.enums.EnrollmentStatus;
import com.example.coursesys.enums.RoundState;
import com.example.coursesys.enums.WithdrawalMode;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.type.TypeHandlerRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 不连接数据库，只校验 Mapper 接口方法与 XML 语句、枚举类型处理器是否都已注册。
 */
@SpringBootTest
class MapperBindingTest {

    private static final List<Class<?>> MAPPERS = List.of(
            AdminActionLogMapper.class,
            BidMapper.class,
            ClassMeetingMapper.class,
            CourseMapper.class,
            EnrollmentMapper.class,
            SeatReleaseBatchMapper.class,
            SelectionCampaignMapper.class,
            SelectionRoundMapper.class,
            StudentProfileMapper.class,
            StudentRoundAccountMapper.class,
            SysUserMapper.class,
            TeachingClassMapper.class);

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Test
    void everyMapperMethodHasMappedStatement() {
        Configuration configuration = sqlSessionFactory.getConfiguration();
        for (Class<?> mapper : MAPPERS) {
            for (Method method : mapper.getDeclaredMethods()) {
                String statementId = mapper.getName() + "." + method.getName();
                assertTrue(configuration.hasStatement(statementId),
                        "缺少 Mapper 语句：" + statementId);
            }
        }
    }

    @Test
    void enumTypeHandlersAreRegistered() {
        TypeHandlerRegistry registry = sqlSessionFactory.getConfiguration().getTypeHandlerRegistry();
        for (Class<?> enumType : List.of(BidStatus.class, CampaignState.class,
                EnrollmentSource.class, EnrollmentStatus.class, RoundState.class,
                WithdrawalMode.class)) {
            assertTrue(registry.hasTypeHandler(enumType),
                    "缺少枚举类型处理器：" + enumType.getName());
        }
    }
}
