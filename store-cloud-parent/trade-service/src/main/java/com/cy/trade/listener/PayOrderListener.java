package com.cy.trade.listener;

import cn.hutool.core.util.StrUtil;
import com.cy.trade.domain.po.Mq;
import com.cy.trade.service.IOrderService;
import com.cy.trade.service.MqService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
@RocketMQMessageListener(
        consumerGroup = "pay-order-consumer",
        topic = "pay_order_topic",
        //selectorExpression = "tag"
        // consumeThreadNumber = 10,
        // maxReconsumeTimes = 3
        maxReconsumeTimes = 3, // 最大重试次数（和代码里的3次一致）
        // 死信队列相关配置（RocketMQ自动创建死信队列，命名规则：%DLQ%+消费者组）
        // 死信队列topic默认是：%DLQ%pay-order-consumer，无需手动创建
        consumeThreadNumber = 10 // 消费线程数，按需调整
)
@Component
@Slf4j
public class PayOrderListener implements RocketMQListener<MessageExt> {

    @Resource
    private MqService mqService;
    @Resource
    private IOrderService orderService;
    @Value("${mq.consumer.topic:pay_order_topic}")
    private String topic;
    @Value("${mq.consumer.consumer-group:pay-order-consumer}")
    private String group;
    
//    @Override
//    public ConsumeConcurrentlyStatus consumeMessage(List<MessageExt> msgs, ConsumeConcurrentlyContext context) {
//        // RocketMQ默认是批量消费，这里取第一条（单条消费场景）
//        MessageExt msg = msgs.get(0);
//        String orderIdStr = new String(msg.getBody());
//
//        // 1. 入参校验
//        if (StrUtil.isBlank(orderIdStr)) {
//            log.warn("MQ消息体为空，msgId: {}", msg.getMsgId());
//            return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
//        }
//        Long orderId;
//        try {
//            orderId = Long.parseLong(orderIdStr);
//        } catch (NumberFormatException e) {
//            log.error("MQ消息orderId格式错误，orderId: {}, msgId: {}", orderIdStr, msg.getMsgId(), e);
//            return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
//        }
//
//        // 2. MP查询：按topic+consumerGroup+orderId唯一查询
//        Mq mqEntity = mqService.lambdaQuery()
//                .eq(Mq::getTopic, topic)
//                .eq(Mq::getConsumerGroup, group)
//                .eq(Mq::getOrderId, orderId)
//                .one();
//
//        // 3. 首次消费：无记录则初始化
//        if (mqEntity == null) {
//            Mq newMq = new Mq();
//            newMq.setTopic(topic);
//            newMq.setConsumerGroup(group);
//            newMq.setOrderId(orderId);
//            newMq.setConsumeStatus(0); // 0-处理中
//            newMq.setConsumeTimes(1);  // 消费次数
//            newMq.setConsumeTime(new Date());
//            mqService.save(newMq);
//            mqEntity = newMq; // 赋值给mqEntity，后续统一处理
//        }
//
//        // 4. 消费状态判断
//        Integer consumeStatus = mqEntity.getConsumeStatus();
//        switch (consumeStatus) {
//            case 1: // 已成功：直接确认
//                log.info("订单已处理成功，无需重复消费，orderId: {}, msgId: {}", orderId, msg.getMsgId());
//                return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
//
//            case 2: // 消费失败：判断重试次数
////                if (mqEntity.getConsumeTimes() >= 3) {
////                    log.warn("订单消费重试次数达上限，停止重试，orderId: {}, msgId: {}", orderId, msg.getMsgId());
////                    return ConsumeConcurrentlyStatus.CONSUME_SUCCESS; // 超过次数，确认消费（可接入死信）
////                }
//                // 获取当前消息已重试次数（MQ原生自带的重试次数，更准确）
//                int reconsumeTimes = msg.getReconsumeTimes();
//                if (reconsumeTimes >= 3) {
//                    log.error("订单消费重试次数达上限({}次)，将进入死信队列，orderId: {}, msgId: {}",
//                            3, orderId, msg.getMsgId());
//                    // 关键：返回NULL 或 抛异常，让MQ自动转发到死信队列（不是返回SUCCESS）
//                    // 方式1：抛异常（推荐，RocketMQ会识别并转发到死信）
//                    throw new RuntimeException("消费重试次数超限，进入死信队列，orderId: " + orderId);
//                    // 方式2：返回null（效果和抛异常一致）
//                    // return null;
//                }
//                // 更新重试次数和状态
//                mqService.lambdaUpdate()
//                        .set(Mq::getConsumeTimes, mqEntity.getConsumeTimes() + 1)
//                        .set(Mq::getConsumeTime, System.currentTimeMillis()) // 更新消费时间
//                        .set(Mq::getConsumeStatus,0)
//                        .eq(Mq::getTopic, topic)
//                        .eq(Mq::getConsumerGroup, group)
//                        .eq(Mq::getOrderId, orderId)
//                        .update();
//                log.warn("订单历史消费失败，本次为MQ第{}次投递，将执行重试逻辑，orderId: {}, msgId: {}",
//                         mqEntity.getConsumeTimes() + 1, orderId,msg.getMsgId());
//                break;
//            case 0:
//                break;
//            default:
//                break;
//        }
//        // 5. 核心业务逻辑：更新订单状态
//        try {
//            orderService.markOrderPaySuccess(orderId);
//            // 处理成功：更新消费状态
//            mqService.lambdaUpdate()
//                    .set(Mq::getConsumeStatus, 1) // 1-消费成功
//                    .set(Mq::getConsumeTime, System.currentTimeMillis())
//                    .eq(Mq::getTopic, topic)
//                    .eq(Mq::getConsumerGroup, group)
//                    .eq(Mq::getOrderId, orderId)
//                    .update();
//            log.info("订单支付状态更新成功，orderId: {}, msgId: {}", orderId, msg.getMsgId());
//            return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
//
//        } catch (Exception e) {
//            // 处理失败：更新状态为2（消费失败）
//            mqService.lambdaUpdate()
//                    .set(Mq::getConsumeStatus, 2) // 2-消费失败
//                    .set(Mq::getConsumeTime, System.currentTimeMillis())
//                    .eq(Mq::getTopic, topic)
//                    .eq(Mq::getConsumerGroup, group)
//                    .eq(Mq::getOrderId, orderId)
//                    .update();
//            log.error("订单支付状态更新失败，orderId: {}, msgId: {}", orderId, msg.getMsgId(), e);
//            return ConsumeConcurrentlyStatus.RECONSUME_LATER;
//        }
//    }

    @Override
    public void onMessage(MessageExt msg) {
        String orderIdStr = new String(msg.getBody());

        // 1. 入参校验
        if (StrUtil.isBlank(orderIdStr)) {
            log.warn("MQ消息体为空，msgId: {}", msg.getMsgId());
            return; // 无需返回状态，框架默认处理
        }
        Long orderId;
        try {
            orderId = Long.parseLong(orderIdStr);
        } catch (NumberFormatException e) {
            log.error("MQ消息orderId格式错误，orderId: {}, msgId: {}", orderIdStr, msg.getMsgId(), e);
            return;
        }

        // 2. 查询MQ消费记录
        Mq mqEntity = mqService.lambdaQuery()
                .eq(Mq::getTopic, topic)
                .eq(Mq::getConsumerGroup, group)
                .eq(Mq::getOrderId, orderId)
                .one();

        // 3. 首次消费初始化
        if (mqEntity == null) {
            Mq newMq = new Mq();
            newMq.setTopic(topic);
            newMq.setConsumerGroup(group);
            newMq.setOrderId(orderId);
            newMq.setConsumeStatus(0);
            newMq.setConsumeTimes(1);
            newMq.setConsumeTime(new Date());
            mqService.save(newMq);
            mqEntity = newMq;
        }

        // 4. 消费状态判断
        Integer consumeStatus = mqEntity.getConsumeStatus();
        switch (consumeStatus) {
            case 1:
                log.info("订单已处理成功，无需重复消费，orderId: {}, msgId: {}", orderId, msg.getMsgId());
                return;
            case 2:
                int reconsumeTimes = msg.getReconsumeTimes();
                if (reconsumeTimes >= 3) {
                    log.error("订单消费重试次数达上限({}次)，将进入死信队列，orderId: {}, msgId: {}",
                            3, orderId, msg.getMsgId());
                    // 抛异常触发重试/死信（框架会识别异常并重新投递）
                    throw new RuntimeException("消费重试次数超限，进入死信队列，orderId: " + orderId);
                }
                // 更新重试次数
                mqService.lambdaUpdate()
                        .set(Mq::getConsumeTimes, mqEntity.getConsumeTimes() + 1)
                        .set(Mq::getConsumeTime, System.currentTimeMillis())
                        .set(Mq::getConsumeStatus, 0)
                        .eq(Mq::getTopic, topic)
                        .eq(Mq::getConsumerGroup, group)
                        .eq(Mq::getOrderId, orderId)
                        .update();
                log.warn("订单历史消费失败，本次为MQ第{}次投递，执行重试逻辑，orderId: {}, msgId: {}",
                        mqEntity.getConsumeTimes() + 1, orderId, msg.getMsgId());
                break;
            case 0:
                break;
            default:
                break;
        }

        // 5. 核心业务逻辑
        try {
            orderService.markOrderPaySuccess(orderId);
            // 更新消费成功状态
            mqService.lambdaUpdate()
                    .set(Mq::getConsumeStatus, 1)
                    .set(Mq::getConsumeTime, System.currentTimeMillis())
                    .eq(Mq::getTopic, topic)
                    .eq(Mq::getConsumerGroup, group)
                    .eq(Mq::getOrderId, orderId)
                    .update();
            log.info("订单支付状态更新成功，orderId: {}, msgId: {}", orderId, msg.getMsgId());
        } catch (Exception e) {
            // 更新消费失败状态
            mqService.lambdaUpdate()
                    .set(Mq::getConsumeStatus, 2)
                    .set(Mq::getConsumeTime, System.currentTimeMillis())
                    .eq(Mq::getTopic, topic)
                    .eq(Mq::getConsumerGroup, group)
                    .eq(Mq::getOrderId, orderId)
                    .update();
            log.error("订单支付状态更新失败，orderId: {}, msgId: {}", orderId, msg.getMsgId(), e);
            // 抛异常让框架重新投递（对应 RECONSUME_LATER）
            throw new RuntimeException("订单处理失败，需要重试", e);
        }
    }
}