package com.geo.agent.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.geo.agent.model.ProductInfo;
import com.geo.agent.util.ProductInfoParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProductInfoParserTest {

    private ProductInfoParser parser;

    @BeforeEach
    void setUp() {
        parser = new ProductInfoParser();
    }

    @Test
    void testParse_standardFormat() {
        ProductInfo info = parser.parse("产品名=智学机；品类=教育硬件；定位=AI学习辅助；目标用户=中学生；内容=这是正文");

        assertThat(info.getName()).isEqualTo("智学机");
        assertThat(info.getCategory()).isEqualTo("教育硬件");
        assertThat(info.getPositioning()).isEqualTo("AI学习辅助");
        assertThat(info.getTargetUsers()).isEqualTo("中学生");
        assertThat(info.getContent()).isEqualTo("这是正文");
    }

    @Test
    void testParse_isComplete() {
        ProductInfo complete = parser.parse("名称=A；品类=B；定位=C；目标用户=D；内容=E");
        ProductInfo incomplete = parser.parse("名称=A；品类=B");

        assertThat(parser.isComplete(complete)).isTrue();
        assertThat(parser.isComplete(incomplete)).isFalse();
    }
}
