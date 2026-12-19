package com.banma.interview.auth.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 从当前 token 上下文中解析出的已认证主体。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CurrentPrincipal {

    private Long userId;

    private String username;
}
