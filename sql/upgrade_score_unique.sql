-- 在已选定的存量数据库中执行，且只需执行一次。
-- 先运行 check_duplicate_scores.sql；如有结果，停止升级并人工核对成绩。
-- 本脚本不删除成绩；若漏检重复记录，MySQL 会拒绝添加唯一键，原记录仍保留。
ALTER TABLE `score`
  ADD UNIQUE KEY `uk_score_stu_course` (`stu_num`, `course_name`);
