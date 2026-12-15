package com.sams.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 用户表：登录账号、BCrypt 密码、角色与状态。
 */
@Data
@TableName("user")
public class User {

    @TableId(value = "user_id", type = IdType.AUTO)
    private Integer userId;

    private String userNum;

    private String userName;

    private String password;

    private String phone;

    private Integer roleId;

    private Integer status;

    @TableField(exist = false)
    private String roleName;
}
