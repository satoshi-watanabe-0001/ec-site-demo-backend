-- ============================================================================
-- Script: V005__Extend_Categories_And_Products.sql
-- Description: カテゴリテーブルにバナー情報、商品テーブルに価格構造・分割払い情報を追加
-- EC-270: 製品カテゴリ共通API提供
-- ============================================================================

-- カテゴリテーブルにバナー関連カラムを追加
ALTER TABLE categories ADD COLUMN banner_title VARCHAR(200);
ALTER TABLE categories ADD COLUMN banner_image_url TEXT;
ALTER TABLE categories ADD COLUMN banner_cta_label VARCHAR(100);
ALTER TABLE categories ADD COLUMN banner_cta_url TEXT;

-- 商品テーブルにキャンペーン価格・分割払い情報を追加
ALTER TABLE products ADD COLUMN campaign_price DECIMAL(10, 2);
ALTER TABLE products ADD COLUMN installment_months INTEGER;
ALTER TABLE products ADD COLUMN installment_monthly DECIMAL(10, 2);

-- 初期バナーデータの更新
UPDATE categories SET
    banner_title = 'iPhone 16シリーズ好評発売中',
    banner_image_url = 'https://cdn.example.com/banners/iphone16.png',
    banner_cta_label = '対象キャンペーンを見る',
    banner_cta_url = 'https://example.com/campaigns/iphone'
WHERE category_code = 'iphone';

UPDATE categories SET
    banner_title = '最新Androidスマートフォン',
    banner_image_url = 'https://cdn.example.com/banners/android.png',
    banner_cta_label = '対象キャンペーンを見る',
    banner_cta_url = 'https://example.com/campaigns/android'
WHERE category_code = 'android';

UPDATE categories SET
    banner_title = 'ドコモ認定リユース品',
    banner_image_url = 'https://cdn.example.com/banners/refurbished.png',
    banner_cta_label = 'リユース品を探す',
    banner_cta_url = 'https://example.com/campaigns/refurbished'
WHERE category_code = 'refurbished';

UPDATE categories SET
    banner_title = 'アクセサリ特集',
    banner_image_url = 'https://cdn.example.com/banners/accessories.png',
    banner_cta_label = 'アクセサリを探す',
    banner_cta_url = 'https://example.com/campaigns/accessories'
WHERE category_code = 'accessories';
