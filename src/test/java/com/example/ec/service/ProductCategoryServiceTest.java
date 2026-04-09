package com.example.ec.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.example.ec.dto.CategoryDetailRequest;
import com.example.ec.dto.CategoryDetailResponse;
import com.example.ec.dto.CategoryListResponse;
import com.example.ec.dto.CategoryRecommendationResponse;
import com.example.ec.entity.Category;
import com.example.ec.entity.Product;
import com.example.ec.entity.ProductVariant;
import com.example.ec.exception.CategoryNotFoundException;
import com.example.ec.exception.InvalidFilterException;
import com.example.ec.repository.CategoryRepository;
import com.example.ec.repository.ProductRepository;
import com.example.ec.repository.ProductVariantRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

/**
 * ProductCategoryServiceのテストクラス
 *
 * <p>商品カテゴリサービスの単体テスト。
 */
@ExtendWith(MockitoExtension.class)
class ProductCategoryServiceTest {

  @Mock private CategoryRepository categoryRepository;

  @Mock private ProductRepository productRepository;

  @Mock private ProductVariantRepository productVariantRepository;

  @Mock private InventoryService inventoryService;

  @InjectMocks private ProductCategoryService productCategoryService;

  private Category testCategory;
  private Product testProduct;
  private ProductVariant testVariant;

  @BeforeEach
  void setUp() {
    testCategory =
        Category.builder()
            .categoryCode("iphone")
            .displayName("iPhone")
            .heroImageUrl("https://example.com/iphone.jpg")
            .leadText("最新のiPhoneをチェック")
            .displayOrder(1)
            .isActive(true)
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();

    testProduct =
        Product.builder()
            .id(1L)
            .name("iPhone 15 Pro")
            .description("最新のiPhone")
            .price(new BigDecimal("159800"))
            .category(testCategory)
            .isActive(true)
            .productCampaigns(new ArrayList<>())
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();

    testVariant =
        ProductVariant.builder()
            .id(1L)
            .product(testProduct)
            .manufacturer("Apple")
            .modelName("iPhone 15 Pro")
            .storageCapacity("256GB")
            .colorCode("#000000")
            .colorName("ブラック")
            .imageUrls(List.of("https://example.com/iphone15pro.jpg"))
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
  }

  @Test
  @DisplayName("カテゴリ一覧取得: 正常系")
  void getCategories_success() {
    when(categoryRepository.findByIsActiveTrueOrderByDisplayOrder())
        .thenReturn(List.of(testCategory));
    when(productRepository.countByCategoryCodeAndIsActiveTrue("iphone")).thenReturn(10L);

    CategoryListResponse response = productCategoryService.getCategories();

    assertThat(response.getSuccess()).isTrue();
    assertThat(response.getData()).hasSize(1);
    assertThat(response.getData().get(0).getCategoryCode()).isEqualTo("iphone");
    assertThat(response.getData().get(0).getProductCount()).isEqualTo(10L);
  }

  @Test
  @DisplayName("カテゴリ一覧取得: カテゴリが空の場合")
  void getCategories_empty() {
    when(categoryRepository.findByIsActiveTrueOrderByDisplayOrder()).thenReturn(new ArrayList<>());

    CategoryListResponse response = productCategoryService.getCategories();

    assertThat(response.getSuccess()).isTrue();
    assertThat(response.getData()).isEmpty();
  }

  @Test
  @DisplayName("カテゴリ詳細取得: 正常系")
  void getCategoryDetail_success() {
    CategoryDetailRequest request =
        CategoryDetailRequest.builder().page(0).size(20).sort("popularity").order("asc").build();

    Page<Product> productPage = new PageImpl<>(List.of(testProduct));

    when(categoryRepository.findActiveCategoryByCode("iphone"))
        .thenReturn(Optional.of(testCategory));
    when(productRepository.findByCategoryCodeAndIsActiveTrue(eq("iphone"), any(Pageable.class)))
        .thenReturn(productPage);
    when(productVariantRepository.findByProductIds(anyList())).thenReturn(List.of(testVariant));
    when(inventoryService.getInventoryByProductIds(anyList()))
        .thenReturn(Map.of(1L, new InventoryService.InventoryInfo("in_stock", "2-4日")));
    when(productRepository.findAllByCategoryCodeAndIsActiveTrue("iphone"))
        .thenReturn(List.of(testProduct));

    CategoryDetailResponse response = productCategoryService.getCategoryDetail("iphone", request);

    assertThat(response.getSuccess()).isTrue();
    assertThat(response.getData().getCategory().getCategoryCode()).isEqualTo("iphone");
    assertThat(response.getData().getProducts()).hasSize(1);
    assertThat(response.getData().getProducts().get(0).getProductName()).isEqualTo("iPhone 15 Pro");
    assertThat(response.getData().getProducts().get(0).getPrice().getRegular())
        .isEqualByComparingTo(new BigDecimal("159800"));
    assertThat(response.getData().getProducts().get(0).getAvailability()).isNotNull();
    assertThat(response.getData().getProducts().get(0).getAvailability().getOnlineStock())
        .isEqualTo("in_stock");
    assertThat(response.getData().getFilters()).isNotNull();
    assertThat(response.getWarnings()).isNull();
  }

  @Test
  @DisplayName("カテゴリ詳細取得: キーワード検索")
  void getCategoryDetail_withKeyword() {
    CategoryDetailRequest request =
        CategoryDetailRequest.builder()
            .keyword("Pro")
            .page(0)
            .size(20)
            .sort("popularity")
            .order("asc")
            .build();

    Page<Product> productPage = new PageImpl<>(List.of(testProduct));

    when(categoryRepository.findActiveCategoryByCode("iphone"))
        .thenReturn(Optional.of(testCategory));
    when(productRepository.findByCategoryCodeAndKeyword(
            eq("iphone"), eq("Pro"), any(Pageable.class)))
        .thenReturn(productPage);
    when(productVariantRepository.findByProductIds(anyList())).thenReturn(List.of(testVariant));
    when(inventoryService.getInventoryByProductIds(anyList())).thenReturn(new HashMap<>());
    when(productRepository.findAllByCategoryCodeAndIsActiveTrue("iphone"))
        .thenReturn(List.of(testProduct));

    CategoryDetailResponse response = productCategoryService.getCategoryDetail("iphone", request);

    assertThat(response.getSuccess()).isTrue();
    assertThat(response.getData().getProducts()).hasSize(1);
  }

  @Test
  @DisplayName("カテゴリ詳細取得: 価格フィルタリング")
  void getCategoryDetail_withPriceFilter() {
    CategoryDetailRequest request =
        CategoryDetailRequest.builder()
            .page(0)
            .size(20)
            .sort("priceAsc")
            .priceMin(new BigDecimal("100000"))
            .priceMax(new BigDecimal("200000"))
            .build();

    Page<Product> productPage = new PageImpl<>(List.of(testProduct));

    when(categoryRepository.findActiveCategoryByCode("iphone"))
        .thenReturn(Optional.of(testCategory));
    when(productRepository.findByCategoryCodeWithPriceFilter(
            eq("iphone"),
            eq(new BigDecimal("100000")),
            eq(new BigDecimal("200000")),
            any(Pageable.class)))
        .thenReturn(productPage);
    when(productVariantRepository.findByProductIds(anyList())).thenReturn(List.of(testVariant));
    when(inventoryService.getInventoryByProductIds(anyList())).thenReturn(new HashMap<>());
    when(productRepository.findAllByCategoryCodeAndIsActiveTrue("iphone"))
        .thenReturn(List.of(testProduct));

    CategoryDetailResponse response = productCategoryService.getCategoryDetail("iphone", request);

    assertThat(response.getSuccess()).isTrue();
    assertThat(response.getData().getProducts()).hasSize(1);
  }

  @Test
  @DisplayName("カテゴリ詳細取得: ストレージフィルタリング")
  void getCategoryDetail_withStorageFilter() {
    CategoryDetailRequest request =
        CategoryDetailRequest.builder()
            .page(0)
            .size(20)
            .sort("popularity")
            .storage(List.of("256GB"))
            .build();

    Page<Product> productPage = new PageImpl<>(List.of(testProduct));

    when(categoryRepository.findActiveCategoryByCode("iphone"))
        .thenReturn(Optional.of(testCategory));
    when(productRepository.findByCategoryCodeAndIsActiveTrue(eq("iphone"), any(Pageable.class)))
        .thenReturn(productPage);
    when(productVariantRepository.findByProductIds(anyList())).thenReturn(List.of(testVariant));
    when(inventoryService.getInventoryByProductIds(anyList())).thenReturn(new HashMap<>());
    when(productRepository.findAllByCategoryCodeAndIsActiveTrue("iphone"))
        .thenReturn(List.of(testProduct));

    CategoryDetailResponse response = productCategoryService.getCategoryDetail("iphone", request);

    assertThat(response.getSuccess()).isTrue();
    assertThat(response.getData().getProducts()).hasSize(1);
    assertThat(response.getData().getProducts().get(0).getStorageOptions()).contains("256GB");
  }

  @Test
  @DisplayName("カテゴリ詳細取得: 在庫サービス連携エラー時のGraceful Degradation")
  void getCategoryDetail_inventoryServiceUnavailable() {
    CategoryDetailRequest request =
        CategoryDetailRequest.builder().page(0).size(20).sort("popularity").build();

    Page<Product> productPage = new PageImpl<>(List.of(testProduct));

    when(categoryRepository.findActiveCategoryByCode("iphone"))
        .thenReturn(Optional.of(testCategory));
    when(productRepository.findByCategoryCodeAndIsActiveTrue(eq("iphone"), any(Pageable.class)))
        .thenReturn(productPage);
    when(productVariantRepository.findByProductIds(anyList())).thenReturn(List.of(testVariant));
    when(inventoryService.getInventoryByProductIds(anyList())).thenReturn(null);
    when(productRepository.findAllByCategoryCodeAndIsActiveTrue("iphone"))
        .thenReturn(List.of(testProduct));

    CategoryDetailResponse response = productCategoryService.getCategoryDetail("iphone", request);

    assertThat(response.getSuccess()).isTrue();
    assertThat(response.getData().getProducts().get(0).getAvailability()).isNull();
    assertThat(response.getWarnings()).contains("inventory_service_unavailable");
  }

  @Test
  @DisplayName("カテゴリ詳細取得: 在庫サービス例外時のGraceful Degradation")
  void getCategoryDetail_inventoryServiceException() {
    CategoryDetailRequest request =
        CategoryDetailRequest.builder().page(0).size(20).sort("popularity").build();

    Page<Product> productPage = new PageImpl<>(List.of(testProduct));

    when(categoryRepository.findActiveCategoryByCode("iphone"))
        .thenReturn(Optional.of(testCategory));
    when(productRepository.findByCategoryCodeAndIsActiveTrue(eq("iphone"), any(Pageable.class)))
        .thenReturn(productPage);
    when(productVariantRepository.findByProductIds(anyList())).thenReturn(List.of(testVariant));
    when(inventoryService.getInventoryByProductIds(anyList()))
        .thenThrow(new RuntimeException("接続タイムアウト"));
    when(productRepository.findAllByCategoryCodeAndIsActiveTrue("iphone"))
        .thenReturn(List.of(testProduct));

    CategoryDetailResponse response = productCategoryService.getCategoryDetail("iphone", request);

    assertThat(response.getSuccess()).isTrue();
    assertThat(response.getData().getProducts().get(0).getAvailability()).isNull();
    assertThat(response.getWarnings()).contains("inventory_service_unavailable");
  }

  @Test
  @DisplayName("カテゴリ詳細取得: 不正なsort値でInvalidFilterException")
  void getCategoryDetail_invalidSort() {
    CategoryDetailRequest request =
        CategoryDetailRequest.builder().page(0).size(20).sort("invalidSort").build();

    assertThatThrownBy(() -> productCategoryService.getCategoryDetail("iphone", request))
        .isInstanceOf(InvalidFilterException.class)
        .hasMessageContaining("フィルタ値のバリデーションに失敗しました");
  }

  @Test
  @DisplayName("カテゴリ詳細取得: priceMin > priceMaxでInvalidFilterException")
  void getCategoryDetail_invalidPriceRange() {
    CategoryDetailRequest request =
        CategoryDetailRequest.builder()
            .page(0)
            .size(20)
            .sort("popularity")
            .priceMin(new BigDecimal("200000"))
            .priceMax(new BigDecimal("100000"))
            .build();

    assertThatThrownBy(() -> productCategoryService.getCategoryDetail("iphone", request))
        .isInstanceOf(InvalidFilterException.class)
        .hasMessageContaining("フィルタ値のバリデーションに失敗しました");
  }

  @Test
  @DisplayName("カテゴリ詳細取得: カテゴリが見つからない場合")
  void getCategoryDetail_notFound() {
    CategoryDetailRequest request = CategoryDetailRequest.builder().build();

    when(categoryRepository.findActiveCategoryByCode("invalid")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> productCategoryService.getCategoryDetail("invalid", request))
        .isInstanceOf(CategoryNotFoundException.class)
        .hasMessageContaining("invalid");
  }

  @Test
  @DisplayName("カテゴリ詳細取得: バナー情報が含まれる")
  void getCategoryDetail_withBanner() {
    Category categoryWithBanner =
        Category.builder()
            .categoryCode("iphone")
            .displayName("iPhone")
            .heroImageUrl("https://example.com/iphone.jpg")
            .leadText("最新のiPhoneをチェック")
            .bannerTitle("iPhone 16シリーズ好評発売中")
            .bannerImageUrl("https://cdn.example.com/banners/iphone16.png")
            .bannerCtaLabel("対象キャンペーンを見る")
            .bannerCtaUrl("https://example.com/campaigns/iphone")
            .displayOrder(1)
            .isActive(true)
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();

    CategoryDetailRequest request =
        CategoryDetailRequest.builder().page(0).size(20).sort("popularity").build();

    Page<Product> productPage = new PageImpl<>(new ArrayList<>());

    when(categoryRepository.findActiveCategoryByCode("iphone"))
        .thenReturn(Optional.of(categoryWithBanner));
    when(productRepository.findByCategoryCodeAndIsActiveTrue(eq("iphone"), any(Pageable.class)))
        .thenReturn(productPage);
    when(productRepository.findAllByCategoryCodeAndIsActiveTrue("iphone"))
        .thenReturn(new ArrayList<>());

    CategoryDetailResponse response = productCategoryService.getCategoryDetail("iphone", request);

    assertThat(response.getSuccess()).isTrue();
    assertThat(response.getData().getCategory().getBanner()).isNotNull();
    assertThat(response.getData().getCategory().getBanner().getTitle())
        .isEqualTo("iPhone 16シリーズ好評発売中");
    assertThat(response.getData().getCategory().getBanner().getCta()).isNotNull();
    assertThat(response.getData().getCategory().getBanner().getCta().getLabel())
        .isEqualTo("対象キャンペーンを見る");
  }

  @Test
  @DisplayName("おすすめ商品取得: 正常系")
  void getRecommendations_success() {
    when(categoryRepository.findActiveCategoryByCode("iphone"))
        .thenReturn(Optional.of(testCategory));

    CategoryRecommendationResponse response = productCategoryService.getRecommendations("iphone");

    assertThat(response.getSuccess()).isTrue();
    assertThat(response.getData().getFeaturedProducts()).isEmpty();
    assertThat(response.getData().getBundleRecommendations()).isEmpty();
  }

  @Test
  @DisplayName("おすすめ商品取得: カテゴリが見つからない場合")
  void getRecommendations_notFound() {
    when(categoryRepository.findActiveCategoryByCode("invalid")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> productCategoryService.getRecommendations("invalid"))
        .isInstanceOf(CategoryNotFoundException.class)
        .hasMessageContaining("invalid");
  }
}
