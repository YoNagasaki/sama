package com.sams.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("teacher")
public class Teacher {

    @TableId(value = "tea_id", type = IdType.AUTO)
    private Integer teaId;

    private String teaNum;

    private String teaName;

    private String teaSex;

    private Integer teaAge;

    private String teaCourse;

    private String major;

    private String department;
}
