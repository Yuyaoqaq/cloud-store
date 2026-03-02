package com.cy.trade.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cy.trade.domain.po.Mq;
import com.cy.trade.service.MqService;
import com.cy.trade.mapper.MqMapper;
import org.springframework.stereotype.Service;

/**
* @author 21701
* @description 针对表【mq_consume_log(RocketMQ消费幂等表)】的数据库操作Service实现
* @createDate 2026-02-24 22:04:01
*/
@Service
public class MqServiceImpl extends ServiceImpl<MqMapper, Mq>
    implements MqService{

}




