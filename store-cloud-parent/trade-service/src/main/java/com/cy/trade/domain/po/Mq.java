package com.cy.trade.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.github.jeffreyning.mybatisplus.anno.MppMultiId;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

/**
 * RocketMQ消费幂等表
 * @TableName mq_consume_log
 */
@TableName(value ="mq_consume_log")
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class Mq implements Serializable {
    /**
     * 消息主题
     */
    @MppMultiId
    @TableField(value = "topic")
    private String topic;
    /**
     * 消费者组
     */
    @MppMultiId
    @TableField(value = "consumer_group")
    private String consumerGroup;
    /**
     * 0-未消费 1-已成功 2-失败
     */
    private Integer consumeStatus;
    /**
     * 消费次数
     */
    private Integer consumeTimes;
    /**
     * 消费时间
     */
    private Date consumeTime;

    @MppMultiId
    @TableField(value = "order_id")
    private Long orderId;
}