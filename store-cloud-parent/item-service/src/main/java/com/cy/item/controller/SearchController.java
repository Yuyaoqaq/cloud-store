package com.cy.item.controller;
//        // 分页查询
//        Page<Item> result = itemService.lambdaQuery()
//                .like(StrUtil.isNotBlank(query.getKey()), Item::getName, query.getKey())
//                .eq(StrUtil.isNotBlank(query.getBrand()), Item::getBrand, query.getBrand())
//                .eq(StrUtil.isNotBlank(query.getCategory()), Item::getCategory, query.getCategory())
//                .eq(Item::getStatus, 1)
//                .between(query.getMaxPrice() != null, Item::getPrice, query.getMinPrice(), query.getMaxPrice())
//                .page(query.toMpPage("update_time", false));

import cn.hutool.core.util.StrUtil;

import cn.hutool.json.JSONUtil;
import com.cy.common.domain.PageDTO;

import com.cy.item.domain.dto.ItemDoc;
import com.cy.item.domain.query.ItemPageQuery;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.common.unit.TimeValue;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.index.query.RangeQueryBuilder;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


import java.io.IOException;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

@Api(tags = "搜索相关接口")
@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

    private final RestHighLevelClient client;
    private static final String ITEM_INDEX = "items";

    @ApiOperation("搜索商品")
    @GetMapping("/list")
    public PageDTO<ItemDoc> search(@Validated ItemPageQuery query) {
        //  1.构建复合查询bool
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();

        // 1.1 模糊匹配（name字段，用IK分词器）
        if (StrUtil.isNotBlank(query.getKey())) {
            boolQuery.must(QueryBuilders.matchQuery("name", query.getKey()).analyzer("ik_max_word"));
        }

        // 1.2 品牌等值匹配（精准查询）
        if (StrUtil.isNotBlank(query.getBrand())) {
            boolQuery.filter(QueryBuilders.termQuery("brand", query.getBrand()));
        }

        // 1.3 分类等值匹配（精准查询）
        if (StrUtil.isNotBlank(query.getCategory())) {
            boolQuery.filter(QueryBuilders.termQuery("category", query.getCategory()));
        }

        // 1.4 价格区间匹配
        if (query.getMaxPrice() != null) {
            RangeQueryBuilder priceRange = QueryBuilders.rangeQuery("price");
            if (query.getMinPrice() != null) {
                priceRange.gte(query.getMinPrice()); // 大于等于最小值
            }
            priceRange.lte(query.getMaxPrice()); // 小于等于最大值
            boolQuery.filter(priceRange);
        }

        // 2. 构建搜索请求
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
        sourceBuilder.query(boolQuery);
        // 2.1 分页参数（ES的from是从0开始，MP的pageNum是从1开始，所以要转换）
        int from = (query.getPageNo() - 1) * query.getPageSize();
        sourceBuilder.from(from);
        sourceBuilder.size(query.getPageSize());
        // 2.2 设置超时时间
        sourceBuilder.timeout(new TimeValue(60, TimeUnit.SECONDS));

        // 3. 执行搜索请求
        SearchRequest request = new SearchRequest(ITEM_INDEX);
        request.source(sourceBuilder);
        try {
            SearchResponse response = client.search(request, RequestOptions.DEFAULT);
            SearchHits hits = response.getHits();
            long total = hits.getTotalHits().value;
            SearchHit[] hits1 = hits.getHits();
            ArrayList<ItemDoc> itemDocs = new ArrayList<>();
            for(SearchHit h :hits1){
                String sourceAsString = h.getSourceAsString();
                ItemDoc bean = JSONUtil.toBean(sourceAsString, ItemDoc.class);
                itemDocs.add(bean);
            }

            // 封装并返回
            return new PageDTO(total,total % query.getPageSize() == 0 ? total / query.getPageSize() : (total / query.getPageSize()) + 1,itemDocs);
        } catch (IOException e) {
            throw new RuntimeException("ES查询商品失败", e);
        }
    }
}
