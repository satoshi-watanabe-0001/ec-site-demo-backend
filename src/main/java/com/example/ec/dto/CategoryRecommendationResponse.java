package com.example.ec.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * カテゴリおすすめ商品レスポンスDTO
 *
 * <p>おすすめ商品APIのレスポンスを表すDTO。 組織標準のAPIレスポンスフォーマットに準拠。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryRecommendationResponse {

  private Boolean success;
  private String message;
  private DataWrapper data;
  private Instant timestamp;
  private String requestId;

  /**
   * データラッパークラス
   *
   * <p>注目商品リストと併売アクセサリ推奨リストを含む。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class DataWrapper {
    private List<FeaturedProduct> featuredProducts;
    private List<BundleRecommendation> bundleRecommendations;
  }

  /**
   * 注目商品DTO
   *
   * <p>カテゴリ内のおすすめ商品情報を表すDTO。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class FeaturedProduct {
    private Long productId;
    private String productName;
    private String description;
    private BigDecimal price;
    private String manufacturer;
    private String modelName;
    private List<String> imageUrls;
    private String recommendationReason;
  }

  /**
   * 併売アクセサリ推奨DTO
   *
   * <p>端末IDと組み合わせ可能なアクセサリIDを表すDTO。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class BundleRecommendation {
    private Long deviceProductId;
    private Long accessoryProductId;
    private String accessoryName;
    private BigDecimal accessoryPrice;
  }
}
