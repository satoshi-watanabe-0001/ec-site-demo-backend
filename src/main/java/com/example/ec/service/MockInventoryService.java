package com.example.ec.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 在庫サービスモック実装
 *
 * <p>在庫管理マイクロサービスが未実装のため、モックデータを返す実装。 在庫連携エラー時のGraceful Degradationをサポートする。
 */
@Service
@Slf4j
public class MockInventoryService implements InventoryService {

  private volatile boolean forceError = false;

  /**
   * 商品IDリストに対する在庫情報を取得する
   *
   * <p>モック実装では全商品を「在庫あり」として返す。 forceErrorフラグが設定されている場合はnullを返し、在庫連携不可をシミュレートする。
   *
   * @param productIds 商品IDリスト
   * @return 商品IDをキー、在庫情報を値とするマップ。エラー時はnull。
   */
  @Override
  public Map<Long, InventoryInfo> getInventoryByProductIds(List<Long> productIds) {
    if (forceError) {
      log.warn("在庫サービス連携エラーをシミュレート中");
      return null;
    }

    try {
      Map<Long, InventoryInfo> result = new HashMap<>();
      for (Long productId : productIds) {
        result.put(productId, new InventoryInfo("in_stock", "2-4日"));
      }
      return result;
    } catch (Exception e) {
      log.error("在庫情報の取得に失敗しました", e);
      return null;
    }
  }

  /**
   * テスト用: エラーモードを設定する
   *
   * @param forceError trueの場合、在庫取得時にnullを返す
   */
  public void setForceError(boolean forceError) {
    this.forceError = forceError;
  }
}
