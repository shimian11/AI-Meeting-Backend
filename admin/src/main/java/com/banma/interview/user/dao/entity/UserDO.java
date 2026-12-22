package com.banma.interview.user.dao.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.banma.interview.common.database.BaseDO;
import lombok.Data;

/**
 * 用户持久层实体
 */
@Data
@TableName("t_user")
public class UserDO extends BaseDO {

    /**
     * id
     */
    private Long id;

    /**
     * 用户名
     */
    private String username;

    /**
     * 密码
     */
    private String password;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 面试方向（后端开发/前端开发/Agent应用开发/AI全栈开发），未设置为 null
     */
    private String direction;

    /**
     * 邮箱
     */
    private String mail;

    /**
     * 注销时间戳
     */
    private Long deletionTime;
}
