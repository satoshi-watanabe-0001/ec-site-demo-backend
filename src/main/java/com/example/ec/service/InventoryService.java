package com.example.ec.service;

import java.util.Map;

/**
 * 在庫サービスインターフェース
 *
 * <p>在庫管理マイクロサービスとの連携を抽象化するインターフェース。 在庫状況とお届け目安の取得を提供する。
 */
public interface InventoryService {

  /**
   * 商品IDリストに対する在庫情報を取得する
   *
   * @param productIds 商品IDリスト
   * @return 商品IDをキー、在庫情報を値とするマップ。取得不可時はnullを返す。
   */
  Map<Long, InventoryInfo> getInventoryByProductIds(java.util.List<Long> productIds);

  /**
   * 在庫情報DTO
   *
   * <p>オンライン在庫状況とお届け目安を保持する。
   */
  record InventoryInfo(String onlineStock, String deliveryLeadTime) {}
}
