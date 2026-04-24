package com.geo.agent.util;

import com.geo.agent.dto.request.AnalyzeRequestDTO;
import com.geo.agent.model.ProductInfo;

/**
 * Maps DTOs to ProductInfo domain model.
 */
public final class ProductInfoMapper {

    private ProductInfoMapper() {
    }

    public static ProductInfo fromAnalyzeRequest(AnalyzeRequestDTO request) {
        AnalyzeRequestDTO.ProductInfoDTO p = request.getProduct();
        ProductInfo productInfo = new ProductInfo();
        productInfo.setName(p.getName());
        productInfo.setCategory(p.getCategory());
        productInfo.setPositioning(p.getPositioning());
        productInfo.setTargetUsers(p.getTargetUsers());
        if (!StringUtils.isBlank(request.getContent())) {
            productInfo.setContent(request.getContent());
        } else {
            productInfo.setContent(p.getContent());
        }
        return productInfo;
    }
}
