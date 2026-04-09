package com.example.ec.repository;

import com.example.ec.entity.Product;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * 商品リポジトリ
 *
 * <p>商品エンティティのデータアクセスを提供するリポジトリインターフェース。
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

  /**
   * カテゴリコードでアクティブな商品を取得する
   *
   * @param categoryCode カテゴリコード
   * @param pageable ページング情報
   * @return 商品のページ
   */
  @Query(
      "SELECT p FROM Product p WHERE p.category.categoryCode = :categoryCode AND p.isActive = true")
  Page<Product> findByCategoryCodeAndIsActiveTrue(
      @Param("categoryCode") String categoryCode, Pageable pageable);

  /**
   * カテゴリコードとキーワードでアクティブな商品を検索する
   *
   * @param categoryCode カテゴリコード
   * @param keyword 検索キーワード
   * @param pageable ページング情報
   * @return 商品のページ
   */
  @Query(
      "SELECT p FROM Product p WHERE p.category.categoryCode = :categoryCode "
          + "AND p.isActive = true "
          + "AND (LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) "
          + "OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')))")
  Page<Product> findByCategoryCodeAndKeyword(
      @Param("categoryCode") String categoryCode,
      @Param("keyword") String keyword,
      Pageable pageable);

  /**
   * カテゴリコードでアクティブな商品数を取得する
   *
   * @param categoryCode カテゴリコード
   * @return 商品数
   */
  @Query(
      "SELECT COUNT(p) FROM Product p WHERE p.category.categoryCode = :categoryCode "
          + "AND p.isActive = true")
  Long countByCategoryCodeAndIsActiveTrue(@Param("categoryCode") String categoryCode);

  /**
   * カテゴリコードと価格帯でアクティブな商品を取得する
   *
   * @param categoryCode カテゴリコード
   * @param priceMin 最低価格（nullの場合は下限なし）
   * @param priceMax 最高価格（nullの場合は上限なし）
   * @param pageable ページング情報
   * @return 商品のページ
   */
  @Query(
      "SELECT p FROM Product p WHERE p.category.categoryCode = :categoryCode "
          + "AND p.isActive = true "
          + "AND (:priceMin IS NULL OR p.price >= :priceMin) "
          + "AND (:priceMax IS NULL OR p.price <= :priceMax)")
  Page<Product> findByCategoryCodeWithPriceFilter(
      @Param("categoryCode") String categoryCode,
      @Param("priceMin") BigDecimal priceMin,
      @Param("priceMax") BigDecimal priceMax,
      Pageable pageable);

  /**
   * カテゴリコードでアクティブな全商品を取得する（フィルタメタデータ取得用）
   *
   * @param categoryCode カテゴリコード
   * @return 商品リスト
   */
  @Query(
      "SELECT p FROM Product p WHERE p.category.categoryCode = :categoryCode "
          + "AND p.isActive = true")
  List<Product> findAllByCategoryCodeAndIsActiveTrue(@Param("categoryCode") String categoryCode);
}
