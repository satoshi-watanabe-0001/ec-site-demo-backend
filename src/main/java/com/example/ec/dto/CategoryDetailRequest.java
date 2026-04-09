package com.example.ec.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * カテゴリ詳細リクエストDTO
 *
 * <p>カテゴリ詳細・フィルタリングAPIのリクエストパラメータを表すDTO。 ソート、価格帯、ストレージ、カラー、キャンペーンによるフィルタリングをサポートする。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryDetailRequest {

  @Size(max = 100, message = "キーワードは100文字以内で指定してください")
  private String keyword;

  @Min(value = 0, message = "ページ番号は0以上である必要があります")
  @Builder.Default
  private Integer page = 0;

  @Min(value = 1, message = "ページサイズは1以上である必要があります")
  @Max(value = 100, message = "ページサイズは100以下である必要があります")
  @Builder.Default
  private Integer size = 20;

  @Builder.Default private String sort = "popularity";

  @Builder.Default private String order = "asc";

  @Min(value = 0, message = "最低価格は0以上である必要があります")
  private BigDecimal priceMin;

  @Min(value = 0, message = "最高価格は0以上である必要があります")
  private BigDecimal priceMax;

  private List<String> storage;

  private List<String> color;

  @Size(max = 100, message = "キャンペーンIDは100文字以内で指定してください")
  private String campaignId;
}
