package com.sams;

import com.sams.common.BusinessException;
import com.sams.entity.Score;
import com.sams.entity.Student;
import com.sams.entity.User;
import com.sams.mapper.ScoreMapper;
import com.sams.mapper.StudentMapper;
import com.sams.mapper.UserMapper;
import com.sams.service.impl.StudentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentAccountTest {
    private final StudentMapper students = mock(StudentMapper.class);
    private final UserMapper users = mock(UserMapper.class);
    private final ScoreMapper scores = mock(ScoreMapper.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final StudentServiceImpl service = new StudentServiceImpl(users, scores, encoder);

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(service, "baseMapper", students);
    }

    private Student student(String name) {
        var student = new Student();
        student.setStuId(1);
        student.setStuNum("S100");
        student.setStuName(name);
        student.setStuSex("M");
        student.setStuAge(20);
        student.setStuClass("TestClass");
        student.setMajor("TestMajor");
        student.setDepartment("TestDepartment");
        return student;
    }

    private User account(int role) {
        var user = new User();
        user.setUserId(2);
        user.setUserNum("S100");
        user.setUserName("Original");
        user.setRoleId(role);
        return user;
    }

    private void assertCreateRejectsRole(int role) {
        when(users.selectOne(any())).thenReturn(account(role));
        assertEquals("学号关联了非学生账号，请联系管理员核对",
                assertThrows(BusinessException.class, () -> service.createStudent(student("Original"))).getMessage());
        verify(students, never()).insert(any(Student.class));
        verify(users, never()).insert(any(User.class));
    }

    @Test
    void newStudentCreatesStudentAccount() {
        service.createStudent(student("Original"));

        verify(students).insert(any(Student.class));
        var captured = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(users).insert(captured.capture());
        assertEquals(0, captured.getValue().getRoleId());
        assertTrue(encoder.matches("123456", captured.getValue().getPassword()));
    }

    @Test
    void existingStudentAccountIsReused() {
        when(users.selectOne(any())).thenReturn(account(0));

        service.createStudent(student("Original"));

        verify(students).insert(any(Student.class));
        verify(users, never()).insert(any(User.class));
    }

    @Test
    void teacherAccountCannotBeLinkedToStudent() {
        assertCreateRejectsRole(1);
    }

    @Test
    void adminAccountCannotBeLinkedToStudent() {
        assertCreateRejectsRole(2);
    }

    @Test
    void updateNeverChangesNonStudentAccount() {
        when(students.selectById(1)).thenReturn(student("Original"));
        when(users.selectOne(any())).thenReturn(account(1));

        assertThrows(BusinessException.class, () -> service.updateStudent(student("Updated")));

        verify(students, never()).updateById(any(Student.class));
        verify(users, never()).update(any(), any());
        verify(scores, never()).update(any(), any());
    }

    @Test
    void deleteNeverRemovesNonStudentAccount() {
        when(students.selectById(1)).thenReturn(student("Original"));
        when(users.selectOne(any())).thenReturn(account(2));

        assertThrows(BusinessException.class, () -> service.deleteStudent(1));

        verify(users, never()).delete(any());
        verify(students, never()).deleteById(1);
    }

    @Test
    void normalUpdateStillSyncsStudentAccountAndScores() {
        when(students.selectById(1)).thenReturn(student("Original"));
        when(users.selectOne(any())).thenReturn(account(0));
        when(users.update(any(), any())).thenReturn(1);

        service.updateStudent(student("Updated"));

        verify(students).updateById(any(Student.class));
        verify(users).update(any(), any());
        verify(scores).update(any(Score.class), any());
    }

    @Test
    void normalDeleteStillRemovesStudentAccount() {
        when(students.selectById(1)).thenReturn(student("Original"));
        when(users.selectOne(any())).thenReturn(account(0));
        when(users.delete(any())).thenReturn(1);

        service.deleteStudent(1);

        verify(users).delete(any());
        verify(students).deleteById(1);
    }

    @Test
    void scoredStudentStillCannotBeDeleted() {
        when(students.selectById(1)).thenReturn(student("Original"));
        when(scores.selectCount(any())).thenReturn(1L);

        assertThrows(BusinessException.class, () -> service.deleteStudent(1));

        verify(users, never()).delete(any());
        verify(students, never()).deleteById(1);
    }
}
