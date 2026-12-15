package com.sams.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("role")
public class Role {

    @TableId(value = "role_id", type = IdType.INPUT)
    private Integer roleId;

    private String roleName;

    private String roleInfo;
}
