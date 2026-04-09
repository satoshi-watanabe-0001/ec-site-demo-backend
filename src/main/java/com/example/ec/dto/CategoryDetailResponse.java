package com.example.ec.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * カテゴリ詳細レスポンスDTO
 *
 * <p>カテゴリ詳細・フィルタリングAPIのレスポンスを表すDTO。 組織標準のAPIレスポンスフォーマットに準拠。
 * 商品のフィルタリング結果、フィルタメタデータ、在庫連携のwarningsを含む。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryDetailResponse {

  private Boolean success;
  private String message;
  private DataWrapper data;
  private List<String> warnings;
  private Instant timestamp;
  private String requestId;

  /**
   * データラッパークラス
   *
   * <p>カテゴリ情報、商品リスト、フィルタメタデータ、メタ情報を含む。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class DataWrapper {
    private CategoryInfo category;
    private List<ProductItem> products;
    private Filters filters;
    private Meta meta;
  }

  /**
   * カテゴリ情報DTO
   *
   * <p>カテゴリの詳細情報とバナー情報を表すDTO。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class CategoryInfo {
    private String categoryCode;
    private String displayName;
    private String heroImageUrl;
    private String leadText;
    private Banner banner;
  }

  /**
   * バナー情報DTO
   *
   * <p>カテゴリページのバナー表示用情報を表すDTO。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class Banner {
    private String title;
    private String imageUrl;
    private CallToAction cta;
  }

  /**
   * CTA（Call To Action）情報DTO
   *
   * <p>バナー内のCTAボタン情報を表すDTO。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class CallToAction {
    private String label;
    private String url;
  }

  /**
   * 商品アイテムDTO
   *
   * <p>個別の商品情報を表すDTO。価格構造、バリアント情報、在庫状況を含む。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class ProductItem {
    private Long productId;
    private String productName;
    private String description;
    private String manufacturer;
    private String modelName;
    private List<String> storageOptions;
    private List<String> colorOptions;
    private PriceInfo price;
    private Availability availability;
    private List<String> imageUrls;
    private List<CampaignBadge> campaignBadges;
  }

  /**
   * 価格情報DTO
   *
   * <p>通常価格、キャンペーン価格、分割払い情報を含む。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class PriceInfo {
    private BigDecimal regular;
    private BigDecimal campaign;
    private Installment installment;
  }

  /**
   * 分割払い情報DTO
   *
   * <p>分割払いの月数と月額を表すDTO。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class Installment {
    private Integer months;
    private BigDecimal monthly;
  }

  /**
   * 在庫・配送情報DTO
   *
   * <p>オンライン在庫状況とお届け目安を表すDTO。 在庫サービス連携不可時はnullとなる。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class Availability {
    private String onlineStock;
    private String deliveryLeadTime;
  }

  /**
   * キャンペーンバッジDTO
   *
   * <p>商品に適用されているキャンペーンのバッジ情報を表すDTO。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class CampaignBadge {
    private String campaignCode;
    private String badgeText;
  }

  /**
   * フィルタマスタDTO
   *
   * <p>フロント表示用フィルタの選択肢情報を表すDTO。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class Filters {
    private List<String> storage;
    private List<String> color;
    private PriceRange priceRange;
    private List<CampaignFilter> campaigns;
  }

  /**
   * 価格帯DTO
   *
   * <p>カテゴリ内商品の価格帯情報を表すDTO。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class PriceRange {
    private BigDecimal min;
    private BigDecimal max;
  }

  /**
   * キャンペーンフィルタDTO
   *
   * <p>フィルタ選択肢として使用するキャンペーン情報を表すDTO。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class CampaignFilter {
    private String campaignCode;
    private String campaignName;
  }

  /**
   * メタ情報クラス
   *
   * <p>ページネーション情報を含む。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class Meta {
    private Pagination pagination;
  }

  /**
   * ページネーション情報クラス
   *
   * <p>現在のページ、ページサイズ、合計件数、合計ページ数を含む。
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class Pagination {
    private Integer page;
    private Integer perPage;
    private Long total;
    private Integer pages;
  }
}
