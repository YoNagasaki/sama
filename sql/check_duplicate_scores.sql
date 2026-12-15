-- 在选定的数据库中执行；无结果表示没有重复成绩。
-- 当前 score 表用 course_name 标识课程。本脚本只查询，不修改数据。
SELECT stu_num, course_name, COUNT(*) AS record_count,
       GROUP_CONCAT(score_id ORDER BY score_id) AS score_ids
FROM score
GROUP BY stu_num, course_name
HAVING COUNT(*) > 1
ORDER BY stu_num, course_name;
