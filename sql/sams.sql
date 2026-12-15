-- ============================================================================
-- 学生成绩管理系统（SAMS）数据库脚本
-- 基于课程提供 sams.sql 整理，适配 Spring Boot + Vue 前后端分离项目
-- 数据库：MySQL 5.7+ / 8.0，字符集 utf8mb4
-- 连接配置：root / 123456
-- 说明：
--   1. user.password 采用 BCrypt 加密存储（$2b$10$...），原始密码见 README；
--   2. user 表新增 status 字段（1 启用、0 禁用），并补充唯一索引；
--   3. 原始数据中部分学生学号重复（如 160352），已按姓名重新编号以保证账号唯一；
--   4. 删除学生/教师时由后端同步清理账号，未使用数据库触发器。
-- ============================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS `sams`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;
USE `sams`;

DROP TABLE IF EXISTS `score`;
DROP TABLE IF EXISTS `student`;
DROP TABLE IF EXISTS `teacher`;
DROP TABLE IF EXISTS `course`;
DROP TABLE IF EXISTS `user`;
DROP TABLE IF EXISTS `role`;

-- ----------------------------
-- 角色表 role
-- ----------------------------
CREATE TABLE `role` (
  `role_id` int NOT NULL COMMENT '角色编号：0学生 1教师 2管理员',
  `role_name` varchar(20) NOT NULL COMMENT '角色名称',
  `role_info` varchar(50) NOT NULL COMMENT '角色信息',
  PRIMARY KEY (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

INSERT INTO `role` VALUES ('0', '学生', '学生查看成绩');
INSERT INTO `role` VALUES ('1', '教师', '教师操作');
INSERT INTO `role` VALUES ('2', '管理员', '管理员操作');

-- ----------------------------
-- 用户表 user
-- ----------------------------
CREATE TABLE `user` (
  `user_id` int NOT NULL AUTO_INCREMENT COMMENT '用户编号',
  `user_num` varchar(20) NOT NULL COMMENT '登录账号（学号/工号）',
  `user_name` varchar(30) NOT NULL COMMENT '用户姓名',
  `password` varchar(100) NOT NULL COMMENT '密码（BCrypt 加密）',
  `phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `role_id` int NOT NULL DEFAULT '0' COMMENT '角色编号：0学生 1教师 2管理员',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1启用 0禁用',
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_user_num` (`user_num`),
  KEY `idx_user_role` (`role_id`),
  KEY `idx_user_name` (`user_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

INSERT INTO `user` VALUES ('1', '160341', '王五', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('2', '170340', '张三', '$2b$10$GncySAx15HVTGGnV.x82EelbDG4sOBhgDcI5vv9bWldvat8h9m4vG', '15869483651', '0', '1');
INSERT INTO `user` VALUES ('3', '170339', '李四', '$2b$10$viLN7udEFXFtR/xejkOmIeA8x3oUqMTcQkoOiHIjCpYhDix2zFHD.', '13589462584', '0', '1');
INSERT INTO `user` VALUES ('6', '1123', '肖兴江', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '17418953551', '1', '1');
INSERT INTO `user` VALUES ('7', '1124', '汪维清', '$2a$10$FO3B5JZooDDT4LZDNDIyN.Bk5yvXYOOnPSZvggkUSX4q7KuRor1lu', '15897683584', '1', '1');
INSERT INTO `user` VALUES ('8', '170343', '陈留', '$2b$10$WrCkfGUZkWQlR1bu.DUciuskIYK62L4vf2zh1MxQgeqoCuNTgBz/u', '12457891862', '0', '1');
INSERT INTO `user` VALUES ('9', '1125', '胡继宽', '$2b$10$7B48UMvlVcxNKjCc1GkiqeLu0xOQmwBMizlobD9NUE0rh/fAeK0/.', '12378945862', '1', '1');
INSERT INTO `user` VALUES ('10', '1126', '郑蔚', '$2b$10$9ssJdxfB7aMi06Lo9qO1uuRvi80rLJ7ReboUlR1/NL6gx2Zfpp.02', '13589462584', '1', '1');
INSERT INTO `user` VALUES ('11', 'admin', 'admin', '$2b$10$6CutrnE.v1JOKk1ZrHwkIeXFLCtRpb4UFcZp8W39JJAFBu85uEEy.', '18179586325', '2', '1');
INSERT INTO `user` VALUES ('12', '1127', '丁华峰', '$2a$10$2MHjzlF9y19URrZecwi90.lB8UWtQUEjnwVj4gqH0rtkDg3dROp3K', '16123598785', '1', '1');
INSERT INTO `user` VALUES ('13', '1128', '杜治国', '$2a$10$mUda6cKeD.pvLGWWknPRR.P3G3ILITDgdzt1KzpxejPw6R.SQoZiG', '13158794456', '1', '1');
INSERT INTO `user` VALUES ('14', '160344', '陈淑婷', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('15', '160345', '周梦琪', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('16', '160346', '曾智', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('17', '160347', '百鬼丸', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('18', '160348', '多罗罗', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('19', '160349', '伊藤健太郎', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('20', '160350', '贺来贤人', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('21', '170358', '杨芸晴', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('22', '170359', '赖美云', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('23', '170360', '灰二', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('24', '170362', '潘思言', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('25', '170363', '杨皓鹏', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('26', '170364', '王子', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('27', '170365', '宫崎骏', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('28', '170366', '胡春阳', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('29', '170367', '阿云嘎', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('30', '170368', '吴磊', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('31', '170369', '魏大勋', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('32', '170370', '白敬亭', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('33', '170371', '铃屋十造', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('34', '160351', '服部平次', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('35', '170361', '柯南', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('36', '170353', '时崎狂三', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('37', '170354', '坂本', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('38', '170355', '夏瀚宇', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('39', '170356', '管栎', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');
INSERT INTO `user` VALUES ('40', '170357', '连淮伟', '$2b$10$qR7JOLfjY760rITWYo06WeaSazLuC5vAEXWPqQ6ZWUe.4l0pChd/.', '14829726746', '0', '1');

-- ----------------------------
-- 学生表 student
-- ----------------------------
CREATE TABLE `student` (
  `stu_id` int NOT NULL AUTO_INCREMENT COMMENT '编号',
  `stu_num` varchar(20) NOT NULL COMMENT '学号',
  `stu_name` varchar(30) NOT NULL COMMENT '姓名',
  `stu_sex` varchar(10) NOT NULL DEFAULT '男' COMMENT '性别',
  `stu_age` int NOT NULL DEFAULT '20' COMMENT '年龄',
  `stu_class` varchar(20) NOT NULL DEFAULT '' COMMENT '班级',
  `major` varchar(30) NOT NULL DEFAULT '' COMMENT '专业',
  `department` varchar(30) NOT NULL DEFAULT '' COMMENT '院系',
  PRIMARY KEY (`stu_id`),
  UNIQUE KEY `uk_stu_num` (`stu_num`),
  KEY `idx_stu_class` (`stu_class`),
  KEY `idx_stu_name` (`stu_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生表';

INSERT INTO `student` VALUES ('1', '160341', '王五', '女', '21', '信管1601', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('2', '170340', '张三', '男', '20', '计科1701', '计算机', '智慧广电学院');
INSERT INTO `student` VALUES ('3', '170339', '李四', '男', '20', '计科1701', '计算机', '智慧广电学院');
INSERT INTO `student` VALUES ('4', '170343', '陈留', '男', '21', '计科1701', '计算机', '智慧广电学院');
INSERT INTO `student` VALUES ('5', '160342', '盛祎琛', '女', '19', '信管1602', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('6', '160343', '闫玉平', '女', '20', '信管1601', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('7', '160344', '陈淑婷', '女', '20', '信管1601', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('8', '160345', '周梦琪', '女', '20', '信管1601', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('9', '160346', '曾智', '女', '20', '信管1601', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('10', '160347', '百鬼丸', '男', '20', '信管1601', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('11', '160348', '多罗罗', '男', '20', '信管1601', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('12', '160349', '伊藤健太郎', '男', '20', '信管1601', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('13', '160350', '贺来贤人', '男', '20', '信管1601', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('14', '160351', '服部平次', '男', '20', '信管1601', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('15', '170361', '柯南', '男', '20', '信管1601', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('16', '170353', '时崎狂三', '女', '21', '计科1601', '计算机', '智慧广电学院');
INSERT INTO `student` VALUES ('17', '170354', '坂本', '男', '21', '计科1601', '计算机', '智慧广电学院');
INSERT INTO `student` VALUES ('18', '170355', '夏瀚宇', '男', '21', '计科1601', '计算机', '智慧广电学院');
INSERT INTO `student` VALUES ('19', '170356', '管栎', '男', '21', '计科1602', '计算机', '智慧广电学院');
INSERT INTO `student` VALUES ('20', '170357', '连淮伟', '男', '21', '计科1602', '计算机', '智慧广电学院');
INSERT INTO `student` VALUES ('21', '170358', '杨芸晴', '女', '21', '计科1603', '计算机', '智慧广电学院');
INSERT INTO `student` VALUES ('22', '170359', '赖美云', '女', '21', '计科1603', '计算机', '智慧广电学院');
INSERT INTO `student` VALUES ('23', '170360', '灰二', '男', '21', '计科1603', '计算机', '智慧广电学院');
INSERT INTO `student` VALUES ('24', '170362', '潘思言', '男', '20', '信管1701', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('25', '170363', '杨皓鹏', '男', '20', '信管1701', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('26', '170364', '王子', '男', '20', '信管1701', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('27', '170365', '宫崎骏', '男', '20', '信管1801', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('28', '170366', '胡春阳', '男', '20', '信管1801', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('29', '170367', '阿云嘎', '男', '20', '信管1801', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('30', '170368', '吴磊', '男', '20', '信管1703', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('31', '170369', '魏大勋', '男', '20', '信管1703', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('32', '170370', '白敬亭', '男', '19', '信管1703', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `student` VALUES ('33', '170371', '铃屋十造', '男', '18', '信管1802', '信息管理与信息系统', '智慧广电学院');

-- ----------------------------
-- 教师表 teacher
-- ----------------------------
CREATE TABLE `teacher` (
  `tea_id` int NOT NULL AUTO_INCREMENT COMMENT '编号',
  `tea_num` varchar(20) NOT NULL COMMENT '工号',
  `tea_name` varchar(30) NOT NULL COMMENT '姓名',
  `tea_sex` varchar(10) NOT NULL DEFAULT '男' COMMENT '性别',
  `tea_age` int NOT NULL DEFAULT '30' COMMENT '年龄',
  `tea_course` varchar(50) NOT NULL DEFAULT '' COMMENT '所任课程',
  `major` varchar(30) NOT NULL DEFAULT '' COMMENT '专业',
  `department` varchar(30) NOT NULL DEFAULT '' COMMENT '院系',
  PRIMARY KEY (`tea_id`),
  UNIQUE KEY `uk_tea_num` (`tea_num`),
  KEY `idx_tea_name` (`tea_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教师表';

INSERT INTO `teacher` VALUES ('1', '1123', '肖兴江', '男', '30', 'java入门基础', '计算机', '智慧广电学院');
INSERT INTO `teacher` VALUES ('2', '1124', '汪维清', '男', '25', 'C++程序设计教程', '计算机', '智慧广电学院');
INSERT INTO `teacher` VALUES ('3', '1125', '胡继宽', '男', '32', '计算机组成原理', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `teacher` VALUES ('4', '1126', '郑蔚', '女', '34', '信息检索', '信息管理与信息系统', '智慧广电学院');
INSERT INTO `teacher` VALUES ('5', '1127', '丁华峰', '男', '40', '操作系统原理', '计算机', '智慧广电学院');
INSERT INTO `teacher` VALUES ('6', '1128', '杜治国', '男', '35', '管理信息系统', '信息管理与信息系统', '智慧广电学院');

-- ----------------------------
-- 课程表 course
-- ----------------------------
CREATE TABLE `course` (
  `course_id` int NOT NULL AUTO_INCREMENT COMMENT '课程编号',
  `course_name` varchar(50) NOT NULL COMMENT '课程名',
  `course_credit` int NOT NULL COMMENT '学分',
  `course_hours` int NOT NULL COMMENT '学时',
  `course_teacher` varchar(30) NOT NULL COMMENT '任课教师',
  `coursedate` date NOT NULL COMMENT '开课时间',
  PRIMARY KEY (`course_id`),
  KEY `idx_course_name` (`course_name`),
  KEY `idx_course_teacher` (`course_teacher`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程表';

INSERT INTO `course` VALUES ('1', 'C++程序设计教程', '3', '60', '汪维清', '2017-03-02');
INSERT INTO `course` VALUES ('2', 'java入门基础', '3', '60', '肖兴江', '2017-02-09');
INSERT INTO `course` VALUES ('3', '计算机组成原理', '3', '60', '胡继宽', '2017-02-09');
INSERT INTO `course` VALUES ('4', '信息检索', '2', '60', '郑蔚', '2017-02-09');
INSERT INTO `course` VALUES ('5', '操作系统原理', '4', '60', '丁华峰', '2018-03-15');
INSERT INTO `course` VALUES ('6', '管理信息系统', '4', '60', '杜治国', '2019-02-11');

-- ----------------------------
-- 成绩表 score
-- ----------------------------
CREATE TABLE `score` (
  `score_id` int NOT NULL AUTO_INCREMENT COMMENT '成绩编号',
  `stu_num` varchar(20) NOT NULL COMMENT '学号',
  `stu_name` varchar(30) NOT NULL COMMENT '姓名',
  `stu_class` varchar(20) NOT NULL COMMENT '班级',
  `course_name` varchar(50) NOT NULL COMMENT '科目',
  `score_grade` decimal(5,2) NOT NULL COMMENT '成绩（0-100）',
  `major` varchar(30) NOT NULL COMMENT '专业',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`score_id`),
  KEY `idx_score_stu_num` (`stu_num`),
  KEY `idx_score_course` (`course_name`),
  KEY `idx_score_class` (`stu_class`),
  KEY `idx_score_name` (`stu_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成绩表';

INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('1', '170340', '张三', '计科1701', 'java入门基础', '96.50', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('2', '170340', '张三', '计科1701', 'C++程序设计教程', '85.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('3', '160341', '王五', '信管1601', 'java入门基础', '62.60', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('4', '160341', '王五', '信管1601', 'C++程序设计教程', '85.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('5', '170340', '张三', '计科1701', '计算机组成原理', '69.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('6', '170340', '张三', '计科1701', '信息检索', '95.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('7', '170340', '张三', '计科1701', '操作系统原理', '89.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('8', '160341', '王五', '计科1701', 'C++程序设计教程', '95.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('9', '160341', '王五', '信管1601', 'java入门基础', '92.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('10', '160341', '王五', '信管1601', '计算机组成原理', '83.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('11', '170339', '李四', '计科1701', 'java入门基础', '78.20', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('12', '170339', '李四', '计科1701', '信息检索', '98.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('13', '170339', '李四', '计科1701', '计算机组成原理', '76.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('14', '170339', '李四', '计科1701', '操作系统原理', '69.80', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('15', '170339', '李四', '计科1701', 'C++程序设计教程', '89.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('16', '170343', '陈留', '计科1701', 'java入门基础', '80.50', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('17', '170343', '陈留', '计科1701', '计算机组成原理', '83.50', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('18', '170343', '陈留', '计科1701', 'C++程序设计教程', '82.50', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('19', '170343', '陈留', '计科1701', '操作系统原理', '80.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('20', '160342', '盛祎琛', '信管1602', '信息检索', '95.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('21', '160342', '盛祎琛', '信管1602', '操作系统原理', '85.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('22', '160342', '盛祎琛', '信管1602', '计算机组成原理', '65.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('23', '160342', '盛祎琛', '信管1602', 'java入门基础', '95.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('24', '160343', '闫玉平', '信管1601', '信息检索', '90.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('25', '160343', '闫玉平', '信管1601', '操作系统原理', '64.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('26', '160343', '闫玉平', '信管1601', '计算机组成原理', '63.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('27', '160343', '闫玉平', '信管1601', 'java入门基础', '70.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('28', '160344', '陈淑婷', '信管1601', '信息检索', '88.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('29', '160344', '陈淑婷', '信管1601', '操作系统原理', '77.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('30', '160344', '陈淑婷', '信管1601', '计算机组成原理', '66.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('31', '160344', '陈淑婷', '信管1601', 'java入门基础', '88.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('32', '160345', '周梦琪', '信管1601', '信息检索', '95.50', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('33', '160345', '周梦琪', '信管1601', '计算机组成原理', '65.50', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('34', '160345', '周梦琪', '信管1601', 'java入门基础', '78.50', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('35', '160345', '周梦琪', '信管1601', '操作系统原理', '85.50', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('36', '160346', '曾智', '信管1601', '信息检索', '90.90', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('37', '160346', '曾智', '信管1601', '计算机组成原理', '98.90', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('38', '160346', '曾智', '信管1601', 'java入门基础', '60.90', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('39', '160346', '曾智', '信管1601', '操作系统原理', '70.90', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('40', '160347', '百鬼丸', '信管1601', '信息检索', '85.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('41', '160347', '百鬼丸', '信管1601', '操作系统原理', '65.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('42', '160347', '百鬼丸', '信管1601', 'java入门基础', '75.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('43', '160347', '百鬼丸', '信管1601', '计算机组成原理', '95.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('44', '160348', '多罗罗', '信管1601', '信息检索', '65.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('45', '160349', '伊藤健太郎', '信管1601', '信息检索', '95.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('46', '160350', '贺来贤人', '信管1601', '信息检索', '66.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('47', '160351', '服部平次', '信管1601', '信息检索', '88.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('48', '170361', '柯南', '信管1601', '信息检索', '99.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('49', '170353', '时崎狂三', '计科1601', 'java入门基础', '96.50', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('50', '170354', '坂本', '计科1601', 'java入门基础', '66.50', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('51', '170355', '夏瀚宇', '计科1601', 'java入门基础', '99.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('52', '170356', '管栎', '计科1602', 'java入门基础', '96.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('53', '170357', '连淮伟', '计科1602', 'java入门基础', '76.50', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('54', '170358', '杨芸晴', '计科1603', 'java入门基础', '69.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('55', '170359', '赖美云', '计科1603', 'java入门基础', '88.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('56', '170360', '灰二', '计科1603', 'java入门基础', '96.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('57', '170362', '潘思言', '信管1701', '信息检索', '95.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('58', '170363', '杨皓鹏', '信管1701', '信息检索', '90.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('59', '170364', '王子', '信管1701', '信息检索', '93.50', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('60', '170365', '宫崎骏', '信管1801', '信息检索', '75.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('61', '170366', '胡春阳', '信管1801', '信息检索', '66.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('62', '170367', '阿云嘎', '信管1801', '信息检索', '78.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('63', '170368', '吴磊', '信管1703', '信息检索', '79.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('64', '170369', '魏大勋', '信管1703', '信息检索', '65.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('65', '170370', '白敬亭', '信管1703', '信息检索', '75.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('66', '170371', '铃屋十造', '信管1802', '信息检索', '65.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('67', '160348', '多罗罗', '信管1601', 'java入门基础', '65.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('68', '160349', '伊藤健太郎', '信管1601', 'java入门基础', '95.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('69', '160350', '贺来贤人', '信管1601', 'java入门基础', '66.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('70', '160351', '服部平次', '信管1601', 'java入门基础', '88.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('71', '170361', '柯南', '信管1601', 'java入门基础', '99.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('72', '170353', '时崎狂三', '计科1601', '操作系统原理', '96.50', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('73', '170354', '坂本', '计科1601', '操作系统原理', '66.50', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('74', '170355', '夏瀚宇', '计科1601', '操作系统原理', '99.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('75', '170356', '管栎', '计科1602', '操作系统原理', '96.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('76', '170357', '连淮伟', '计科1602', '操作系统原理', '76.50', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('77', '170358', '杨芸晴', '计科1603', '操作系统原理', '69.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('78', '170359', '赖美云', '计科1603', '操作系统原理', '88.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('79', '170360', '灰二', '计科1603', '操作系统原理', '96.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('80', '170362', '潘思言', '信管1701', 'java入门基础', '95.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('81', '170363', '杨皓鹏', '信管1701', 'java入门基础', '90.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('82', '170364', '王子', '信管1701', 'java入门基础', '93.50', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('83', '170365', '宫崎骏', '信管1801', 'java入门基础', '75.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('84', '170366', '胡春阳', '信管1801', 'java入门基础', '66.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('85', '170367', '阿云嘎', '信管1801', 'java入门基础', '78.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('86', '170368', '吴磊', '信管1703', 'java入门基础', '79.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('87', '170369', '魏大勋', '信管1703', 'java入门基础', '65.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('88', '170370', '白敬亭', '信管1703', 'java入门基础', '75.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('89', '170371', '铃屋十造', '信管1802', 'java入门基础', '65.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('90', '160348', '多罗罗', '信管1601', '计算机组成原理', '65.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('91', '160349', '伊藤健太郎', '信管1601', '计算机组成原理', '95.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('92', '160350', '贺来贤人', '信管1601', '计算机组成原理', '66.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('93', '160351', '服部平次', '信管1601', '计算机组成原理', '88.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('94', '170361', '柯南', '信管1601', '计算机组成原理', '99.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('95', '170353', '时崎狂三', '计科1601', 'C++程序设计教程', '96.50', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('96', '170354', '坂本', '计科1601', 'C++程序设计教程', '66.50', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('97', '170355', '夏瀚宇', '计科1601', 'C++程序设计教程', '99.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('98', '170356', '管栎', '计科1602', 'C++程序设计教程', '96.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('99', '170357', '连淮伟', '计科1602', 'C++程序设计教程', '76.50', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('100', '170358', '杨芸晴', '计科1603', 'C++程序设计教程', '69.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('101', '170359', '赖美云', '计科1603', 'C++程序设计教程', '88.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('102', '170360', '灰二', '计科1603', 'C++程序设计教程', '96.00', '计算机');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('103', '170362', '潘思言', '信管1701', '计算机组成原理', '95.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('104', '170363', '杨皓鹏', '信管1701', '计算机组成原理', '90.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('105', '170364', '王子', '信管1701', '计算机组成原理', '93.50', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('106', '170365', '宫崎骏', '信管1801', '计算机组成原理', '75.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('107', '170366', '胡春阳', '信管1801', '计算机组成原理', '66.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('108', '170367', '阿云嘎', '信管1801', '计算机组成原理', '78.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('109', '170368', '吴磊', '信管1703', '计算机组成原理', '79.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('110', '170369', '魏大勋', '信管1703', '计算机组成原理', '65.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('111', '170370', '白敬亭', '信管1703', '计算机组成原理', '75.00', '信息管理与信息系统');
INSERT INTO `score` (`score_id`, `stu_num`, `stu_name`, `stu_class`, `course_name`, `score_grade`, `major`) VALUES ('112', '170371', '铃屋十造', '信管1802', '计算机组成原理', '65.00', '信息管理与信息系统');

-- ----------------------------
-- 数据清洗：同一学生同一课程仅保留最新一条成绩，并同步学籍冗余字段
-- ----------------------------
DELETE FROM `score`
WHERE `score_id` IN (
  SELECT id FROM (
    SELECT s1.score_id AS id
    FROM `score` s1
    INNER JOIN `score` s2
      ON s1.stu_num = s2.stu_num
     AND s1.course_name = s2.course_name
     AND s1.score_id < s2.score_id
  ) AS dup
);

UPDATE `score` s
  INNER JOIN `student` st ON s.stu_num = st.stu_num
SET s.stu_name = st.stu_name,
    s.stu_class = st.stu_class,
    s.major = st.major;

SET FOREIGN_KEY_CHECKS = 1;

-- 初始化完成
SELECT 'SAMS 数据库初始化完成' AS message;
