package com.cy.item.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cy.api.dto.OrderDetailDTO;
import com.cy.item.domain.po.Item;
import org.apache.ibatis.annotations.Update;

/**
 * <p>
 * 商品表 Mapper 接口
 * </p>
 *
 */
public interface ItemMapper extends BaseMapper<Item> {

    @Update("UPDATE item SET stock = stock - #{num} WHERE id = #{itemId}")
    void updateStock(OrderDetailDTO orderDetail);
}
