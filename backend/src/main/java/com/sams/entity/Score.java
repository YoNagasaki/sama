package com.sams.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("score")
public class Score {

    @TableId(value = "score_id", type = IdType.AUTO)
    private Integer scoreId;

    private String stuNum;

    private String stuName;

    private String stuClass;

    private String courseName;

    private BigDecimal scoreGrade;

    private String major;

    private LocalDateTime updateTime;
}
