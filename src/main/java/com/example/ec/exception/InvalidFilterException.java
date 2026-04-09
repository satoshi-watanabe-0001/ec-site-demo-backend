package com.example.ec.exception;

import java.util.List;

/**
 * フィルタ値不正例外
 *
 * <p>フィルタパラメータのバリデーションに失敗した場合にスローされる例外。
 */
public class InvalidFilterException extends RuntimeException {

  private final List<String> details;

  /**
   * コンストラクタ
   *
   * @param message エラーメッセージ
   * @param details バリデーションエラーの詳細リスト
   */
  public InvalidFilterException(String message, List<String> details) {
    super(message);
    this.details = details;
  }

  /**
   * コンストラクタ
   *
   * @param message エラーメッセージ
   */
  public InvalidFilterException(String message) {
    super(message);
    this.details = List.of(message);
  }

  /**
   * バリデーションエラーの詳細リストを取得する
   *
   * @return 詳細リスト
   */
  public List<String> getDetails() {
    return details;
  }
}
