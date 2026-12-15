package com.sams.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("student")
public class Student {

    @TableId(value = "stu_id", type = IdType.AUTO)
    private Integer stuId;

    private String stuNum;

    private String stuName;

    private String stuSex;

    private Integer stuAge;

    private String stuClass;

    private String major;

    private String department;
}
