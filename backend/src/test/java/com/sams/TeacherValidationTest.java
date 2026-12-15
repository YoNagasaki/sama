package com.sams;

import com.sams.common.BusinessException;
import com.sams.entity.Teacher;
import com.sams.entity.User;
import com.sams.mapper.CourseMapper;
import com.sams.mapper.TeacherMapper;
import com.sams.mapper.UserMapper;
import com.sams.service.impl.TeacherServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TeacherValidationTest {
    private final TeacherMapper teachers = mock(TeacherMapper.class);
    private final UserMapper users = mock(UserMapper.class);
    private final CourseMapper courses = mock(CourseMapper.class);
    private final TeacherServiceImpl service = new TeacherServiceImpl(users, courses, new BCryptPasswordEncoder(4));

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(service, "baseMapper", teachers);
    }

    private Teacher teacher() {
        Teacher teacher = new Teacher();
        teacher.setTeaId(1);
        teacher.setTeaNum("T100");
        teacher.setTeaName("王老师");
        teacher.setTeaSex("女");
        teacher.setTeaAge(30);
        teacher.setTeaCourse("数学");
        teacher.setMajor("数学");
        teacher.setDepartment("理学院");
        return teacher;
    }

    private User account(int role) {
        User user = new User();
        user.setUserId(2);
        user.setUserNum("T100");
        user.setUserName("王老师");
        user.setRoleId(role);
        return user;
    }

    @Test
    void createTeacherReusesValidAccountWithoutChangingPassword() {
        when(users.selectOne(any())).thenReturn(account(1));

        service.createTeacher(teacher());

        verify(teachers).insert(any(Teacher.class));
        verify(users, never()).insert(any(User.class));
        verify(users, never()).update(any(), any());
    }

    @Test
    void duplicateEmployeeNumberIsRejectedOnCreate() {
        when(teachers.selectCount(any())).thenReturn(1L);

        assertEquals("工号已存在，请勿重复添加",
                assertThrows(BusinessException.class, () -> service.createTeacher(teacher())).getMessage());
        verify(teachers, never()).insert(any(Teacher.class));
    }

    @Test
    void studentOrAdminAccountCannotBeLinkedToTeacher() {
        for (int role : new int[]{0, 2}) {
            when(users.selectOne(any())).thenReturn(account(role));
            assertEquals("工号关联了非教师账号，请联系管理员核对",
                    assertThrows(BusinessException.class, () -> service.createTeacher(teacher())).getMessage());
        }
        verify(teachers, never()).insert(any(Teacher.class));
    }

    @Test
    void updateUsesSameFieldRulesAndKeepsOriginalEmployeeNumber() {
        when(teachers.selectById(1)).thenReturn(teacher());
        when(users.selectOne(any())).thenReturn(account(1));
        when(users.update(any(), any())).thenReturn(1);
        when(teachers.selectCount(any())).thenReturn(1L, 0L);
        Teacher updated = teacher();
        updated.setTeaNum("OtherNumber");
        updated.setTeaName("新老师");

        service.updateTeacher(updated);

        assertEquals("T100", updated.getTeaNum());
        verify(teachers).updateById(any(Teacher.class));
        verify(users).update(any(), any());
        verify(courses).update(any(), any());
    }

    @Test
    void invalidAgeAndMissingNameOrSexAreRejectedOnUpdate() {
        when(teachers.selectById(1)).thenReturn(teacher());
        Teacher bad = teacher();
        bad.setTeaAge(120);
        assertThrows(BusinessException.class, () -> service.updateTeacher(bad));
        bad.setTeaAge(30);
        bad.setTeaName(" ");
        assertThrows(BusinessException.class, () -> service.updateTeacher(bad));
        bad.setTeaName("王老师");
        bad.setTeaSex("");
        assertThrows(BusinessException.class, () -> service.updateTeacher(bad));
        verify(teachers, never()).updateById(any(Teacher.class));
    }

    @Test
    void oversizedFieldsAreRejectedOnUpdate() {
        when(teachers.selectById(1)).thenReturn(teacher());
        Teacher bad = teacher();
        bad.setTeaSex("长".repeat(11));
        assertThrows(BusinessException.class, () -> service.updateTeacher(bad));
        bad.setTeaSex("女");
        bad.setTeaCourse("课".repeat(51));
        assertThrows(BusinessException.class, () -> service.updateTeacher(bad));
        bad.setTeaCourse("数学");
        bad.setMajor("专".repeat(31));
        assertThrows(BusinessException.class, () -> service.updateTeacher(bad));
        bad.setMajor("数学");
        bad.setDepartment("院".repeat(31));
        assertThrows(BusinessException.class, () -> service.updateTeacher(bad));
        verify(teachers, never()).updateById(any(Teacher.class));
    }

    @Test
    void updateAndDeleteNeverTouchNonTeacherAccount() {
        when(teachers.selectById(1)).thenReturn(teacher());
        when(users.selectOne(any())).thenReturn(account(2));

        assertThrows(BusinessException.class, () -> service.updateTeacher(teacher()));
        assertThrows(BusinessException.class, () -> service.deleteTeacher(1));

        verify(teachers, never()).updateById(any(Teacher.class));
        verify(teachers, never()).deleteById(1);
        verify(users, never()).update(any(), any());
        verify(users, never()).delete(any());
    }

    @Test
    void normalDeleteRemovesOnlyTeacherAccount() {
        when(teachers.selectById(1)).thenReturn(teacher());
        when(users.selectOne(any())).thenReturn(account(1));
        when(users.delete(any())).thenReturn(1);

        service.deleteTeacher(1);

        verify(users).delete(any());
        verify(teachers).deleteById(1);
    }
}
