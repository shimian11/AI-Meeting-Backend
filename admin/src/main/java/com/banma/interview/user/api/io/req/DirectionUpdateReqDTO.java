package com.banma.interview.user.api.io.req;

import lombok.Data;

/**
 * 更新面试方向请求
 */
@Data
public class DirectionUpdateReqDTO {

    /**
     * 面试方向，须为四方向枚举之一（后端开发/前端开发/Agent应用开发/AI全栈开发）
     */
    private String direction;
}
