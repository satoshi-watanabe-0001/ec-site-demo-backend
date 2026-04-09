package com.example.ec.service;

import com.example.ec.dto.CategoryDetailRequest;
import com.example.ec.dto.CategoryDetailResponse;
import com.example.ec.dto.CategoryListResponse;
import com.example.ec.dto.CategoryRecommendationResponse;
import com.example.ec.entity.Campaign;
import com.example.ec.entity.Category;
import com.example.ec.entity.Product;
import com.example.ec.entity.ProductCampaign;
import com.example.ec.entity.ProductVariant;
import com.example.ec.exception.CategoryNotFoundException;
import com.example.ec.exception.InvalidFilterException;
import com.example.ec.repository.CategoryRepository;
import com.example.ec.repository.ProductRepository;
import com.example.ec.repository.ProductVariantRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 商品カテゴリサービス
 *
 * <p>商品カテゴリに関するビジネスロジックを提供するサービスクラス。 フィルタリング、ソート、在庫連携、フィルタメタデータの生成をサポートする。
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class ProductCategoryService {

  private final CategoryRepository categoryRepository;
  private final ProductRepository productRepository;
  private final ProductVariantRepository productVariantRepository;
  private final InventoryService inventoryService;

  private static final List<String> VALID_SORT_VALUES =
      List.of("popularity", "priceAsc", "priceDesc", "newArrival");

  /**
   * カテゴリ一覧を取得する
   *
   * @return カテゴリ一覧レスポンス
   */
  public CategoryListResponse getCategories() {
    log.info("カテゴリ一覧を取得します");

    List<Category> categories = categoryRepository.findByIsActiveTrueOrderByDisplayOrder();

    List<CategoryListResponse.CategorySummary> summaries =
        categories.stream()
            .map(
                category -> {
                  Long productCount =
                      productRepository.countByCategoryCodeAndIsActiveTrue(
                          category.getCategoryCode());
                  return CategoryListResponse.CategorySummary.builder()
                      .categoryCode(category.getCategoryCode())
                      .displayName(category.getDisplayName())
                      .heroImageUrl(category.getHeroImageUrl())
                      .leadText(category.getLeadText())
                      .productCount(productCount)
                      .build();
                })
            .collect(Collectors.toList());

    return CategoryListResponse.builder()
        .success(true)
        .message("カテゴリ一覧を取得しました")
        .data(summaries)
        .timestamp(Instant.now())
        .requestId(UUID.randomUUID().toString())
        .build();
  }

  /**
   * カテゴリ詳細を取得する
   *
   * <p>フィルタリング、ソート、ページネーション、在庫連携をサポートする。
   *
   * @param categoryCode カテゴリコード
   * @param request リクエストパラメータ
   * @return カテゴリ詳細レスポンス
   * @throws CategoryNotFoundException カテゴリが見つからない場合
   * @throws InvalidFilterException フィルタ値が不正な場合
   */
  public CategoryDetailResponse getCategoryDetail(
      String categoryCode, CategoryDetailRequest request) {
    log.info("カテゴリ詳細を取得します: categoryCode={}", categoryCode);

    validateFilters(request);

    Category category =
        categoryRepository
            .findActiveCategoryByCode(categoryCode)
            .orElseThrow(() -> new CategoryNotFoundException(categoryCode));

    Pageable pageable = createPageable(request);
    Page<Product> productPage = fetchProducts(categoryCode, request, pageable);

    List<Long> productIds =
        productPage.getContent().stream().map(Product::getId).collect(Collectors.toList());

    List<ProductVariant> variants =
        productIds.isEmpty()
            ? new ArrayList<>()
            : productVariantRepository.findByProductIds(productIds);

    List<String> warnings = new ArrayList<>();
    Map<Long, InventoryService.InventoryInfo> inventoryMap = fetchInventory(productIds, warnings);

    List<CategoryDetailResponse.ProductItem> productItems =
        productPage.getContent().stream()
            .map(product -> convertToProductItem(product, variants, inventoryMap))
            .collect(Collectors.toList());

    productItems = applyVariantFilters(productItems, request);

    CategoryDetailResponse.CategoryInfo categoryInfo = buildCategoryInfo(category);
    CategoryDetailResponse.Filters filters = buildFilters(categoryCode);
    CategoryDetailResponse.Pagination pagination = buildPagination(request, productPage);

    CategoryDetailResponse.Meta meta =
        CategoryDetailResponse.Meta.builder().pagination(pagination).build();

    CategoryDetailResponse.DataWrapper data =
        CategoryDetailResponse.DataWrapper.builder()
            .category(categoryInfo)
            .products(productItems)
            .filters(filters)
            .meta(meta)
            .build();

    return CategoryDetailResponse.builder()
        .success(true)
        .message("カテゴリ詳細を取得しました")
        .data(data)
        .warnings(warnings.isEmpty() ? null : warnings)
        .timestamp(Instant.now())
        .requestId(UUID.randomUUID().toString())
        .build();
  }

  /**
   * おすすめ商品を取得する
   *
   * @param categoryCode カテゴリコード
   * @return おすすめ商品レスポンス
   * @throws CategoryNotFoundException カテゴリが見つからない場合
   */
  public CategoryRecommendationResponse getRecommendations(String categoryCode) {
    log.info("おすすめ商品を取得します: categoryCode={}", categoryCode);

    categoryRepository
        .findActiveCategoryByCode(categoryCode)
        .orElseThrow(() -> new CategoryNotFoundException(categoryCode));

    CategoryRecommendationResponse.DataWrapper data =
        CategoryRecommendationResponse.DataWrapper.builder()
            .featuredProducts(new ArrayList<>())
            .bundleRecommendations(new ArrayList<>())
            .build();

    return CategoryRecommendationResponse.builder()
        .success(true)
        .message("おすすめ商品を取得しました（現在おすすめ商品はありません）")
        .data(data)
        .timestamp(Instant.now())
        .requestId(UUID.randomUUID().toString())
        .build();
  }

  /**
   * フィルタパラメータのバリデーションを行う
   *
   * @param request リクエストパラメータ
   * @throws InvalidFilterException フィルタ値が不正な場合
   */
  private void validateFilters(CategoryDetailRequest request) {
    List<String> errors = new ArrayList<>();

    if (request.getSort() != null && !VALID_SORT_VALUES.contains(request.getSort())) {
      errors.add("sort値が不正です: " + request.getSort());
    }

    if (request.getPriceMin() != null
        && request.getPriceMax() != null
        && request.getPriceMin().compareTo(request.getPriceMax()) > 0) {
      errors.add("priceMinはpriceMax以下である必要があります");
    }

    if (!errors.isEmpty()) {
      throw new InvalidFilterException("フィルタ値のバリデーションに失敗しました", errors);
    }
  }

  /**
   * 商品データを取得する
   *
   * @param categoryCode カテゴリコード
   * @param request リクエストパラメータ
   * @param pageable ページング情報
   * @return 商品ページ
   */
  private Page<Product> fetchProducts(
      String categoryCode, CategoryDetailRequest request, Pageable pageable) {
    boolean hasPriceFilter = request.getPriceMin() != null || request.getPriceMax() != null;
    boolean hasKeyword = request.getKeyword() != null && !request.getKeyword().isEmpty();

    if (hasKeyword) {
      return productRepository.findByCategoryCodeAndKeyword(
          categoryCode, request.getKeyword(), pageable);
    } else if (hasPriceFilter) {
      return productRepository.findByCategoryCodeWithPriceFilter(
          categoryCode, request.getPriceMin(), request.getPriceMax(), pageable);
    } else {
      return productRepository.findByCategoryCodeAndIsActiveTrue(categoryCode, pageable);
    }
  }

  /**
   * 在庫情報を取得する（Graceful Degradation対応）
   *
   * @param productIds 商品IDリスト
   * @param warnings 警告メッセージリスト
   * @return 在庫情報マップ。取得不可時はnull。
   */
  private Map<Long, InventoryService.InventoryInfo> fetchInventory(
      List<Long> productIds, List<String> warnings) {
    if (productIds.isEmpty()) {
      return null;
    }
    try {
      Map<Long, InventoryService.InventoryInfo> inventoryMap =
          inventoryService.getInventoryByProductIds(productIds);
      if (inventoryMap == null) {
        warnings.add("inventory_service_unavailable");
      }
      return inventoryMap;
    } catch (Exception e) {
      log.warn("在庫サービスとの連携に失敗しました", e);
      warnings.add("inventory_service_unavailable");
      return null;
    }
  }

  /**
   * バリアントベースのフィルタリングを適用する
   *
   * @param items 商品アイテムリスト
   * @param request リクエストパラメータ
   * @return フィルタ適用後の商品アイテムリスト
   */
  private List<CategoryDetailResponse.ProductItem> applyVariantFilters(
      List<CategoryDetailResponse.ProductItem> items, CategoryDetailRequest request) {
    List<CategoryDetailResponse.ProductItem> filtered = items;

    if (request.getStorage() != null && !request.getStorage().isEmpty()) {
      filtered =
          filtered.stream()
              .filter(
                  item ->
                      item.getStorageOptions() != null
                          && item.getStorageOptions().stream()
                              .anyMatch(request.getStorage()::contains))
              .collect(Collectors.toList());
    }

    if (request.getColor() != null && !request.getColor().isEmpty()) {
      filtered =
          filtered.stream()
              .filter(
                  item ->
                      item.getColorOptions() != null
                          && item.getColorOptions().stream().anyMatch(request.getColor()::contains))
              .collect(Collectors.toList());
    }

    if (request.getCampaignId() != null && !request.getCampaignId().isEmpty()) {
      filtered =
          filtered.stream()
              .filter(
                  item ->
                      item.getCampaignBadges() != null
                          && item.getCampaignBadges().stream()
                              .anyMatch(
                                  badge -> request.getCampaignId().equals(badge.getCampaignCode())))
              .collect(Collectors.toList());
    }

    return filtered;
  }

  /**
   * カテゴリ情報DTOを構築する
   *
   * @param category カテゴリエンティティ
   * @return カテゴリ情報DTO
   */
  private CategoryDetailResponse.CategoryInfo buildCategoryInfo(Category category) {
    CategoryDetailResponse.Banner banner = null;
    if (category.getBannerTitle() != null) {
      CategoryDetailResponse.CallToAction cta = null;
      if (category.getBannerCtaLabel() != null) {
        cta =
            CategoryDetailResponse.CallToAction.builder()
                .label(category.getBannerCtaLabel())
                .url(category.getBannerCtaUrl())
                .build();
      }
      banner =
          CategoryDetailResponse.Banner.builder()
              .title(category.getBannerTitle())
              .imageUrl(category.getBannerImageUrl())
              .cta(cta)
              .build();
    }

    return CategoryDetailResponse.CategoryInfo.builder()
        .categoryCode(category.getCategoryCode())
        .displayName(category.getDisplayName())
        .heroImageUrl(category.getHeroImageUrl())
        .leadText(category.getLeadText())
        .banner(banner)
        .build();
  }

  /**
   * フィルタメタデータを構築する
   *
   * @param categoryCode カテゴリコード
   * @return フィルタメタデータDTO
   */
  private CategoryDetailResponse.Filters buildFilters(String categoryCode) {
    List<Product> allProducts =
        productRepository.findAllByCategoryCodeAndIsActiveTrue(categoryCode);

    List<Long> allProductIds =
        allProducts.stream().map(Product::getId).collect(Collectors.toList());

    List<ProductVariant> allVariants =
        allProductIds.isEmpty()
            ? new ArrayList<>()
            : productVariantRepository.findByProductIds(allProductIds);

    List<String> storageOptions =
        allVariants.stream()
            .map(ProductVariant::getStorageCapacity)
            .filter(s -> s != null && !s.isEmpty())
            .distinct()
            .sorted()
            .collect(Collectors.toList());

    List<String> colorOptions =
        allVariants.stream()
            .map(ProductVariant::getColorCode)
            .filter(c -> c != null && !c.isEmpty())
            .distinct()
            .sorted()
            .collect(Collectors.toList());

    BigDecimal minPrice =
        allProducts.stream()
            .map(Product::getPrice)
            .filter(p -> p != null)
            .min(BigDecimal::compareTo)
            .orElse(BigDecimal.ZERO);

    BigDecimal maxPrice =
        allProducts.stream()
            .map(Product::getPrice)
            .filter(p -> p != null)
            .max(BigDecimal::compareTo)
            .orElse(BigDecimal.ZERO);

    CategoryDetailResponse.PriceRange priceRange =
        CategoryDetailResponse.PriceRange.builder().min(minPrice).max(maxPrice).build();

    List<CategoryDetailResponse.CampaignFilter> campaignFilters =
        allProducts.stream()
            .flatMap(p -> p.getProductCampaigns().stream())
            .map(ProductCampaign::getCampaign)
            .filter(Campaign::isCurrentlyValid)
            .map(
                c ->
                    CategoryDetailResponse.CampaignFilter.builder()
                        .campaignCode(c.getCampaignCode())
                        .campaignName(c.getCampaignName())
                        .build())
            .distinct()
            .collect(Collectors.toList());

    return CategoryDetailResponse.Filters.builder()
        .storage(storageOptions)
        .color(colorOptions)
        .priceRange(priceRange)
        .campaigns(campaignFilters)
        .build();
  }

  /**
   * ページネーション情報を構築する
   *
   * @param request リクエストパラメータ
   * @param productPage 商品ページ
   * @return ページネーション情報DTO
   */
  private CategoryDetailResponse.Pagination buildPagination(
      CategoryDetailRequest request, Page<Product> productPage) {
    return CategoryDetailResponse.Pagination.builder()
        .page(request.getPage())
        .perPage(request.getSize())
        .total(productPage.getTotalElements())
        .pages(productPage.getTotalPages())
        .build();
  }

  /**
   * ページング情報を作成する
   *
   * @param request リクエストパラメータ
   * @return ページング情報
   */
  private Pageable createPageable(CategoryDetailRequest request) {
    Sort sort = mapSort(request.getSort());
    return PageRequest.of(request.getPage(), request.getSize(), sort);
  }

  /**
   * ソート条件をマッピングする
   *
   * @param sortParam クライアントから指定されたソートパラメータ
   * @return Sortオブジェクト
   */
  private Sort mapSort(String sortParam) {
    if (sortParam == null) {
      return Sort.by(Sort.Direction.ASC, "name");
    }
    return switch (sortParam) {
      case "priceAsc" -> Sort.by(Sort.Direction.ASC, "price");
      case "priceDesc" -> Sort.by(Sort.Direction.DESC, "price");
      case "newArrival" -> Sort.by(Sort.Direction.DESC, "createdAt");
      case "popularity" -> Sort.by(Sort.Direction.ASC, "name");
      default -> Sort.by(Sort.Direction.ASC, "name");
    };
  }

  /**
   * 商品エンティティをDTOに変換する
   *
   * @param product 商品エンティティ
   * @param allVariants 全バリアントリスト
   * @param inventoryMap 在庫情報マップ（nullの場合は在庫情報なし）
   * @return 商品アイテムDTO
   */
  private CategoryDetailResponse.ProductItem convertToProductItem(
      Product product,
      List<ProductVariant> allVariants,
      Map<Long, InventoryService.InventoryInfo> inventoryMap) {
    List<ProductVariant> productVariants =
        allVariants.stream()
            .filter(v -> v.getProduct().getId().equals(product.getId()))
            .collect(Collectors.toList());

    List<String> storageOptions =
        productVariants.stream()
            .map(ProductVariant::getStorageCapacity)
            .filter(s -> s != null && !s.isEmpty())
            .distinct()
            .collect(Collectors.toList());

    List<String> colorOptions =
        productVariants.stream()
            .map(ProductVariant::getColorCode)
            .filter(c -> c != null && !c.isEmpty())
            .distinct()
            .collect(Collectors.toList());

    List<String> imageUrls =
        productVariants.stream()
            .flatMap(
                v ->
                    v.getImageUrls() != null
                        ? v.getImageUrls().stream()
                        : List.<String>of().stream())
            .distinct()
            .collect(Collectors.toList());

    ProductVariant firstVariant = productVariants.isEmpty() ? null : productVariants.get(0);

    CategoryDetailResponse.PriceInfo priceInfo =
        CategoryDetailResponse.PriceInfo.builder()
            .regular(product.getPrice())
            .campaign(product.getCampaignPrice())
            .installment(
                product.getInstallmentMonths() != null
                    ? CategoryDetailResponse.Installment.builder()
                        .months(product.getInstallmentMonths())
                        .monthly(product.getInstallmentMonthly())
                        .build()
                    : null)
            .build();

    CategoryDetailResponse.Availability availability = null;
    if (inventoryMap != null && inventoryMap.containsKey(product.getId())) {
      InventoryService.InventoryInfo info = inventoryMap.get(product.getId());
      availability =
          CategoryDetailResponse.Availability.builder()
              .onlineStock(info.onlineStock())
              .deliveryLeadTime(info.deliveryLeadTime())
              .build();
    }

    List<CategoryDetailResponse.CampaignBadge> campaignBadges =
        product.getProductCampaigns().stream()
            .map(ProductCampaign::getCampaign)
            .filter(Campaign::isCurrentlyValid)
            .map(
                campaign ->
                    CategoryDetailResponse.CampaignBadge.builder()
                        .campaignCode(campaign.getCampaignCode())
                        .badgeText(campaign.getBadgeText())
                        .build())
            .collect(Collectors.toList());

    return CategoryDetailResponse.ProductItem.builder()
        .productId(product.getId())
        .productName(product.getName())
        .description(product.getDescription())
        .manufacturer(firstVariant != null ? firstVariant.getManufacturer() : null)
        .modelName(firstVariant != null ? firstVariant.getModelName() : null)
        .storageOptions(storageOptions)
        .colorOptions(colorOptions)
        .price(priceInfo)
        .availability(availability)
        .imageUrls(imageUrls)
        .campaignBadges(campaignBadges)
        .build();
  }
}
