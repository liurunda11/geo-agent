package com.geo.agent.util;

import com.geo.agent.model.ProductInfo;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Parse product information from natural language text.
 */
@Component
public class ProductInfoParser {

    public ProductInfo parse(String userMessage) {
        ProductInfo info = new ProductInfo();
        fillFromMessage(info, userMessage);
        return info;
    }

    public boolean isComplete(ProductInfo info) {
        return hasBasicInfo(info);
    }

    public void fillFromMessage(ProductInfo info, String userMessage) {
        if (info == null || StringUtils.isBlank(userMessage)) {
            return;
        }
        if (StringUtils.containsAnyIgnoreCase(userMessage, List.of("名称=", "产品名=", "name="))) {
            info.setName(extractValueInternal(userMessage, List.of("名称=", "产品名=", "name=")));
        } else if (StringUtils.containsAnyIgnoreCase(userMessage, List.of("产品名是", "产品名称是", "名称是", "产品名为", "名称为"))) {
            info.setName(extractNaturalValueInternal(userMessage, List.of("产品名", "产品名称", "名称")));
        }
        if (StringUtils.containsAnyIgnoreCase(userMessage, List.of("品类=", "category="))) {
            info.setCategory(extractValueInternal(userMessage, List.of("品类=", "category=")));
        } else if (StringUtils.containsAnyIgnoreCase(userMessage, List.of("品类是", "品类为", "类别是", "类别为"))) {
            info.setCategory(extractNaturalValueInternal(userMessage, List.of("品类", "类别")));
        }
        if (StringUtils.containsAnyIgnoreCase(userMessage, List.of("定位=", "positioning="))) {
            info.setPositioning(extractValueInternal(userMessage, List.of("定位=", "positioning=")));
        } else if (StringUtils.containsAnyIgnoreCase(userMessage, List.of("定位是", "定位为"))) {
            info.setPositioning(extractNaturalValueInternal(userMessage, List.of("定位")));
        }
        if (StringUtils.containsAnyIgnoreCase(userMessage, List.of("目标用户=", "用户=", "targetUsers="))) {
            info.setTargetUsers(extractValueInternal(userMessage, List.of("目标用户=", "用户=", "targetUsers=")));
        } else if (StringUtils.containsAnyIgnoreCase(userMessage, List.of("目标用户是", "目标用户为", "用户画像是", "用户画像为"))) {
            info.setTargetUsers(extractNaturalValueInternal(userMessage, List.of("目标用户", "用户画像")));
        }
        if (StringUtils.containsAnyIgnoreCase(
                userMessage, List.of("内容=", "素材=", "正文=", "内容：", "素材：", "正文：", "内容:", "素材:", "正文:"))) {
            info.setContent(extractValueInternal(
                    userMessage, List.of("内容=", "素材=", "正文=", "内容：", "素材：", "正文：", "内容:", "素材:", "正文:")));
        } else if (StringUtils.containsAnyIgnoreCase(userMessage, List.of("内容素材", "素材内容", "待优化内容"))) {
            String normalized = userMessage.replace("这是", "").trim();
            int split = normalized.indexOf("：");
            if (split < 0) {
                split = normalized.indexOf(":");
            }
            info.setContent(split > -1 ? normalized.substring(split + 1).trim() : normalized);
        } else if (userMessage.length() > 80) {
            info.setContent(userMessage);
        }
    }

    public boolean hasBasicInfo(ProductInfo info) {
        if (info == null) {
            return false;
        }
        return StringUtils.notBlank(info.getName())
                && StringUtils.notBlank(info.getCategory())
                && StringUtils.notBlank(info.getPositioning())
                && StringUtils.notBlank(info.getTargetUsers());
    }

    public boolean isOptimizeIntent(String userMessage) {
        return StringUtils.containsAnyIgnoreCase(
                userMessage,
                List.of("优化", "继续", "开始", "建议", "perplexity", "chatgpt", "claude", "百度", "小红书", "微信", "平台"));
    }

    public boolean isCompleteIntent(String userMessage) {
        return StringUtils.containsAnyIgnoreCase(userMessage, List.of("完成", "结束", "确认"));
    }

    private String extractValueInternal(String input, List<String> markers) {
        for (String marker : markers) {
            int idx = input.toLowerCase().indexOf(marker.toLowerCase());
            if (idx >= 0) {
                String value = input.substring(idx + marker.length()).trim();
                int split = value.indexOf("；");
                if (split < 0) {
                    split = value.indexOf(";");
                }
                if (split > 0) {
                    return value.substring(0, split).trim();
                }
                return value;
            }
        }
        return "";
    }

    private String extractNaturalValueInternal(String input, List<String> keys) {
        for (String key : keys) {
            Pattern pattern = Pattern.compile(Pattern.quote(key) + "\\s*[是为]\\s*([^，。,；;:：]+)");
            Matcher matcher = pattern.matcher(input);
            if (matcher.find()) {
                return matcher.group(1).trim();
            }
        }
        return "";
    }
}
