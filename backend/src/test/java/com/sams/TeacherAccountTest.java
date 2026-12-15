package com.sams;

import com.sams.entity.Teacher;
import com.sams.entity.User;
import com.sams.mapper.CourseMapper;
import com.sams.mapper.TeacherMapper;
import com.sams.mapper.UserMapper;
import com.sams.service.impl.TeacherServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TeacherAccountTest {
    @Test
    void newTeacherUsesNormalizedEmployeeNumberAsInitialPassword() {
        var users = mock(UserMapper.class);
        var encoder = new BCryptPasswordEncoder(4);
        var service = new TeacherServiceImpl(users, mock(CourseMapper.class), encoder);
        ReflectionTestUtils.setField(service, "baseMapper", mock(TeacherMapper.class));
        Teacher teacher = new Teacher();
        teacher.setTeaNum(" 001T ");
        teacher.setTeaName("李老师");
        teacher.setTeaAge(30);
        teacher.setTeaSex("女");
        service.createTeacher(teacher);
        var captured = ArgumentCaptor.forClass(User.class);
        verify(users).insert(captured.capture());
        User account = captured.getValue();
        assertEquals("001T", account.getUserNum());
        assertTrue(encoder.matches("001T", account.getPassword()));
        assertFalse(encoder.matches("123456", account.getPassword()));
    }
}
