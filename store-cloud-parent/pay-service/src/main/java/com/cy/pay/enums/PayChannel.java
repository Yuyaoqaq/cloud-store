package com.cy.pay.enums;

import cn.hutool.core.util.StrUtil;
import lombok.Getter;

@Getter
public enum PayChannel {
    wxPay("微信支付"),
    aliPay("支付宝支付"),
    balance("余额支付"),
    ;

    private final String desc;

    PayChannel(String desc) {
        this.desc = desc;
    }

    public static String desc(String value){
        if (StrUtil.isBlank(value)) {
            return "";
        }
        // - PayChannel.valueOf(value)：根据字符串value找到对应的枚举常量（比如value="wxPay"，就找到wxPay这个枚举项）
        // - .getDesc()：调用枚举项的getDesc()方法，返回对应的中文描述
        return PayChannel.valueOf(value).getDesc();
    }
}
