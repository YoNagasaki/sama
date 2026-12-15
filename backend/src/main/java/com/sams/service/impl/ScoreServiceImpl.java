package com.sams.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.sams.common.BusinessException;
import com.sams.common.PageResult;
import com.sams.common.Validate;
import com.sams.dto.MyScoreVO;
import com.sams.dto.ScoreBatch;
import com.sams.dto.ScoreSummary;
import com.sams.entity.Course;
import com.sams.entity.Score;
import com.sams.entity.Student;
import com.sams.mapper.CourseMapper;
import com.sams.mapper.ScoreMapper;
import com.sams.mapper.StudentMapper;
import com.sams.security.AuthUser;
import com.sams.security.UserContext;
import com.sams.service.CurrentUserHelper;
import com.sams.service.ScoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ScoreServiceImpl extends ServiceImpl<ScoreMapper, Score> implements ScoreService {

    private final StudentMapper studentMapper;

    private final CourseMapper courseMapper;

    private final CurrentUserHelper currentUserHelper;

    @Override
    public PageResult<Score> pageScores(long page, long size, String stuNum, String stuName, String className,
                                        String courseName, BigDecimal minScore, BigDecimal maxScore, String keyword) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), 100);
        LambdaQueryWrapper<Score> wrapper = new LambdaQueryWrapper<>();
        String num = Validate.trim(stuNum);
        String name = Validate.trim(stuName);
        String clazz = Validate.trim(className);
        String course = Validate.trim(courseName);
        String kw = Validate.trim(keyword);
        if (!num.isEmpty()) {
            wrapper.like(Score::getStuNum, num);
        }
        if (!name.isEmpty()) {
            wrapper.like(Score::getStuName, name);
        }
        if (!clazz.isEmpty()) {
            wrapper.eq(Score::getStuClass, clazz);
        }
        if (!course.isEmpty()) {
            wrapper.eq(Score::getCourseName, course);
        }
        if (minScore != null) {
            wrapper.ge(Score::getScoreGrade, minScore);
        }
        if (maxScore != null) {
            wrapper.le(Score::getScoreGrade, maxScore);
        }
        if (!kw.isEmpty()) {
            wrapper.and(w -> w.like(Score::getStuNum, kw)
                    .or().like(Score::getStuName, kw)
                    .or().like(Score::getCourseName, kw));
        }

        AuthUser current = UserContext.get();
        if (current != null && Objects.equals(current.getRoleId(), 1)) {
            String teacherName = currentUserHelper.teacherNameOrThrow();
            List<String> courseNames = courseMapper.selectList(new LambdaQueryWrapper<Course>()
                            .eq(Course::getCourseTeacher, teacherName))
                    .stream().map(Course::getCourseName).toList();
            if (courseNames.isEmpty()) {
                return PageResult.empty(safePage, safeSize);
            }
            wrapper.in(Score::getCourseName, courseNames);
        }

        wrapper.orderByAsc(Score::getStuNum).orderByAsc(Score::getCourseName);
        Page<Score> result = page(new Page<>(safePage, safeSize), wrapper);
        return PageResult.of(result);
    }

    @Override
    @Transactional
    public void createScore(Score payload) {
        String stuNum = Validate.trim(payload.getStuNum());
        String courseName = Validate.trim(payload.getCourseName());
        Validate.notBlank(stuNum, "请输入学号");
        Validate.notBlank(courseName, "请选择课程");
        BigDecimal grade = checkGrade(payload.getScoreGrade());

        Student student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getStuNum, stuNum).last("limit 1"));
        if (student == null) {
            throw new BusinessException("该学生不存在，请先维护学生信息");
        }
        Course course = resolveCourse(courseName, true);

        Score existing = baseMapper.selectOne(new LambdaQueryWrapper<Score>()
                .eq(Score::getStuNum, stuNum)
                .eq(Score::getCourseName, course.getCourseName()).last("LIMIT 1 FOR UPDATE"));
        if (existing != null) {
            throw new BusinessException("该学生该课程已存在成绩，请使用修改功能");
        }

        save(newScore(student, course, grade));
    }

    private Score newScore(Student student, Course course, BigDecimal grade) {
        Score score = new Score();
        score.setStuNum(student.getStuNum());
        score.setStuName(student.getStuName());
        score.setStuClass(student.getStuClass());
        score.setCourseName(course.getCourseName());
        score.setScoreGrade(grade);
        score.setMajor(student.getMajor());
        return score;
    }

    // 成绩表以课程名关联。单条和批量新增都先锁定课程，避免并发插入重复成绩。
    private Course resolveCourse(String name, boolean lock) {
        Validate.notBlank(name, "请选择课程");
        var query = new LambdaQueryWrapper<Course>().eq(Course::getCourseName, name);
        if (lock) query.last("FOR UPDATE");
        List<Course> courses = courseMapper.selectList(query);
        Validate.isTrue(!courses.isEmpty(), "该课程不存在，请先维护课程信息");
        Validate.isTrue(courses.size() == 1, "存在同名课程，请联系管理员核对");
        Course course = courses.get(0);
        checkTeacherPermission(course);
        return course;
    }

    private List<Student> classStudents(String className, boolean lock) {
        Validate.notBlank(className, "请选择班级");
        var query = new LambdaQueryWrapper<Student>().eq(Student::getStuClass, className)
                .orderByAsc(Student::getStuNum);
        if (lock) query.last("LOCK IN SHARE MODE");
        return studentMapper.selectList(query);
    }

    private Map<String, Score> courseScores(Course course, List<Student> students, boolean lock) {
        Map<String, Score> scores = new HashMap<>();
        if (students.isEmpty()) return scores;
        var query = new LambdaQueryWrapper<Score>().eq(Score::getCourseName, course.getCourseName())
                .in(Score::getStuNum, students.stream().map(Student::getStuNum).toList());
        if (lock) query.last("FOR UPDATE");
        for (Score score : baseMapper.selectList(query)) {
            Validate.isTrue(scores.put(score.getStuNum(), score) == null,
                    "学号 " + score.getStuNum() + " 存在重复成绩，请联系管理员核对");
        }
        return scores;
    }

    @Override
    public List<ScoreBatch.Row> roster(String courseName, String className) {
        Course course = resolveCourse(courseName, false);
        List<Student> students = classStudents(className, false);
        var scores = courseScores(course, students, false);
        return students.stream().map(student -> {
            Score score = scores.get(student.getStuNum());
            return new ScoreBatch.Row(student.getStuNum(), student.getStuName(),
                    score == null ? null : score.getScoreGrade());
        }).toList();
    }

    @Override
    @Transactional
    public void saveBatchScores(ScoreBatch batch) {
        Validate.isTrue(batch.changes() != null && !batch.changes().isEmpty(), "没有待保存的成绩");
        Course course = resolveCourse(batch.courseName(), true);
        List<Student> students = classStudents(batch.className(), true);
        Map<String, Student> roster = new HashMap<>();
        students.forEach(student -> roster.put(student.getStuNum(), student));
        var scores = courseScores(course, students, true);
        var seen = new HashSet<String>();
        for (var change : batch.changes()) {
            Validate.notNull(change, "成绩明细不能为空");
            String num = change.stuNum();
            Validate.isTrue(seen.add(num), "重复提交学号：" + num);
            Student student = roster.get(num);
            Validate.notNull(student, "学生不在当前班级，请重新加载：" + num);
            BigDecimal grade = checkGrade(change.scoreGrade());
            Validate.isTrue(grade.compareTo(change.scoreGrade()) == 0, "成绩最多保留两位小数");
            Score score = scores.get(num);
            BigDecimal original = change.originalGrade();
            boolean unchanged = score == null ? original == null
                    : original != null && original.compareTo(score.getScoreGrade()) == 0;
            Validate.isTrue(unchanged, "学号 " + num + " 的成绩已变动，请重新加载后核对");
            if (score == null) {
                Validate.isTrue(save(newScore(student, course, grade)), "新增成绩失败");
            } else if (grade.compareTo(original) != 0) {
                Score update = new Score();
                update.setScoreId(score.getScoreId());
                update.setScoreGrade(grade);
                Validate.isTrue(updateById(update), "更新成绩失败");
            }
        }

    }

    @Override
    @Transactional
    public void updateScore(Integer id, Score payload) {
        Score score = getById(id);
        if (score == null) {
            throw new BusinessException("成绩记录不存在");
        }
        Course course = courseMapper.selectOne(new LambdaQueryWrapper<Course>()
                .eq(Course::getCourseName, score.getCourseName()).last("limit 1"));
        if (course == null) {
            throw new BusinessException("成绩对应的课程不存在");
        }
        checkTeacherPermission(course);
        score.setScoreGrade(checkGrade(payload.getScoreGrade()));
        // 置空修改时间，交由数据库 ON UPDATE CURRENT_TIMESTAMP 更新
        score.setUpdateTime(null);
        updateById(score);
    }

    private BigDecimal checkGrade(BigDecimal grade) {
        Validate.notNull(grade, "请输入成绩");
        Validate.isTrue(grade.compareTo(BigDecimal.ZERO) >= 0 && grade.compareTo(new BigDecimal("100")) <= 0,
                "成绩需在 0-100 之间");
        return grade.setScale(2, RoundingMode.HALF_UP);
    }

    private void checkTeacherPermission(Course course) {
        AuthUser current = UserContext.require();
        if (Objects.equals(current.getRoleId(), 1)) {
            String teacherName = currentUserHelper.teacherNameOrThrow();
            if (!teacherName.equals(course.getCourseTeacher())) {
                throw new BusinessException(403, "只能操作本人所授课程的成绩");
            }
        }
    }

    @Override
    @Transactional
    public void deleteScore(Integer id) {
        Score score = getById(id);
        if (score == null) {
            throw new BusinessException("成绩记录不存在");
        }
        removeById(id);
    }

    @Override
    public MyScoreVO getMyScores() {
        AuthUser current = UserContext.require();
        List<Score> list = list(new LambdaQueryWrapper<Score>()
                .eq(Score::getStuNum, current.getUserNum())
                .orderByAsc(Score::getCourseName));
        MyScoreVO vo = new MyScoreVO();
        vo.setList(list);
        vo.setSummary(buildSummary(list));
        return vo;
    }

    private ScoreSummary buildSummary(List<Score> list) {
        ScoreSummary summary = new ScoreSummary();
        summary.setTotal(list.size());
        if (list.isEmpty()) {
            return summary;
        }
        double total = 0;
        double max = Double.MIN_VALUE;
        double min = Double.MAX_VALUE;
        int pass = 0;
        for (Score score : list) {
            double grade = score.getScoreGrade() == null ? 0 : score.getScoreGrade().doubleValue();
            total += grade;
            max = Math.max(max, grade);
            min = Math.min(min, grade);
            if (grade >= 60) {
                pass++;
            }
        }
        summary.setAvgScore(round(total / list.size()));
        summary.setMaxScore(round(max));
        summary.setMinScore(round(min));
        summary.setPassRate(round(pass * 100.0 / list.size()));
        return summary;
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
