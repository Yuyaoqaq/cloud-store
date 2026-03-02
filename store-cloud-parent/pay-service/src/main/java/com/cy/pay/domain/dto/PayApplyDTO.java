package com.cy.pay.domain.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Builder;
import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Data
@Builder
// 使用@Builder创建对象链式调用。！！！Accessors是修改对象链式
//PayApplyDTO payApplyDTO = PayApplyDTO.builder()
//        .bizOrderNo(1001L)          // 业务订单号
//        .amount(299900)            // 支付金额（分）
//        .payChannelCode("ALIPAY")  // 支付渠道（支付宝）
//        .payType(1)                // 支付方式（H5）
//        .orderInfo("小米手机|8+256G") // 商品信息
//        .build(); // 最终构建出DTO对象
@ApiModel(description = "支付下单表单实体")
public class PayApplyDTO {
    @ApiModelProperty("业务订单id不能为空")
    @NotNull(message = "业务订单id不能为空")
    private Long bizOrderNo;
    @ApiModelProperty("支付金额必须为正数")
    @Min(value = 1, message = "支付金额必须为正数")
    private Integer amount;
    @ApiModelProperty("支付渠道编码不能为空")
    @NotNull(message = "支付渠道编码不能为空")
    private String payChannelCode;
    @ApiModelProperty("支付方式不能为空")
    @NotNull(message = "支付方式不能为空")
    private Integer payType;
    @ApiModelProperty("订单中的商品信息不能为空")
    @NotNull(message = "订单中的商品信息不能为空")
    private String orderInfo;
}