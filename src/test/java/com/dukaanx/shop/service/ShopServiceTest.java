package com.dukaanx.shop.service;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.DuplicateResourceException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.shop.dto.ShopResponse;
import com.dukaanx.shop.dto.UpdateInvoiceSettingsRequest;
import com.dukaanx.shop.dto.UpdateShopRequest;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.mapper.ShopMapper;
import com.dukaanx.shop.repository.ShopRepository;
import com.dukaanx.shop.serviceimpl.ShopServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ShopService Unit Tests")
class ShopServiceTest {

    @Mock private ShopRepository shopRepository;
    @Mock private ShopMapper shopMapper;
    @Mock private AuditService auditService;

    @InjectMocks private ShopServiceImpl shopService;

    private Shop buildShop(UUID id) {
        return Shop.builder()
                .id(id)
                .shopName("Test Shop")
                .ownerName("Owner")
                .mobile("9876543210")
                .invoicePrefix("INV")
                .invoiceCounter(0L)
                .status("ACTIVE")
                .build();
    }

    @Test
    @DisplayName("getMyShop - returns response for existing shop")
    void getMyShop_success() {
        UUID shopId = UUID.randomUUID();
        Shop shop = buildShop(shopId);
        ShopResponse expected = ShopResponse.builder().id(shopId).shopName("Test Shop").build();

        when(shopRepository.findById(shopId)).thenReturn(Optional.of(shop));
        when(shopMapper.toResponse(shop)).thenReturn(expected);

        ShopResponse result = shopService.getMyShop(shopId);

        assertThat(result.getId()).isEqualTo(shopId);
        assertThat(result.getShopName()).isEqualTo("Test Shop");
    }

    @Test
    @DisplayName("getMyShop - throws when shop not found")
    void getMyShop_notFound_throws() {
        UUID shopId = UUID.randomUUID();
        when(shopRepository.findById(shopId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shopService.getMyShop(shopId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("updateShop - throws when mobile already taken by another shop")
    void updateShop_duplicateMobile_throws() {
        UUID shopId = UUID.randomUUID();
        Shop shop = buildShop(shopId);
        UpdateShopRequest request = new UpdateShopRequest();
        request.setShopName("Updated");
        request.setOwnerName("Owner");
        request.setMobile("9999999999");

        when(shopRepository.findById(shopId)).thenReturn(Optional.of(shop));
        when(shopRepository.existsByMobile("9999999999")).thenReturn(true);

        assertThatThrownBy(() -> shopService.updateShop(shopId, request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("mobile");
    }

    @Test
    @DisplayName("updateInvoiceSettings - stores prefix in uppercase")
    void updateInvoiceSettings_storesUppercasePrefix() {
        UUID shopId = UUID.randomUUID();
        Shop shop = buildShop(shopId);
        UpdateInvoiceSettingsRequest request = new UpdateInvoiceSettingsRequest();
        request.setInvoicePrefix("bill");

        when(shopRepository.findById(shopId)).thenReturn(Optional.of(shop));
        when(shopRepository.save(any(Shop.class))).thenAnswer(inv -> inv.getArgument(0));
        when(shopMapper.toResponse(any())).thenReturn(ShopResponse.builder().id(shopId).build());

        shopService.updateInvoiceSettings(shopId, request);

        assertThat(shop.getInvoicePrefix()).isEqualTo("BILL");
    }

    @Test
    @DisplayName("generateNextInvoiceNumber - increments counter and formats correctly")
    void generateNextInvoiceNumber_formatsCorrectly() {
        UUID shopId = UUID.randomUUID();
        Shop shop = buildShop(shopId);
        shop.setInvoicePrefix("INV");
        shop.setInvoiceCounter(4L);

        when(shopRepository.findByIdForUpdate(shopId)).thenReturn(Optional.of(shop));
        when(shopRepository.save(any(Shop.class))).thenAnswer(inv -> inv.getArgument(0));

        String result = shopService.generateNextInvoiceNumber(shopId);

        assertThat(result).isEqualTo("INV-00005");
        assertThat(shop.getInvoiceCounter()).isEqualTo(5L);
    }

    @Test
    @DisplayName("uploadLogo - throws for oversized file")
    void uploadLogo_oversizedFile_throws() {
        UUID shopId = UUID.randomUUID();
        Shop shop = buildShop(shopId);
        when(shopRepository.findById(shopId)).thenReturn(Optional.of(shop));

        byte[] bigContent = new byte[3 * 1024 * 1024];
        MockMultipartFile file = new MockMultipartFile(
                "file", "logo.jpg", "image/jpeg", bigContent);

        assertThatThrownBy(() -> shopService.uploadLogo(shopId, file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("2MB");
    }

    @Test
    @DisplayName("uploadLogo - throws for invalid file type")
    void uploadLogo_invalidFileType_throws() {
        UUID shopId = UUID.randomUUID();
        Shop shop = buildShop(shopId);
        when(shopRepository.findById(shopId)).thenReturn(Optional.of(shop));

        MockMultipartFile file = new MockMultipartFile(
                "file", "doc.pdf", "application/pdf", "data".getBytes());

        assertThatThrownBy(() -> shopService.uploadLogo(shopId, file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("JPEG, PNG");
    }

    @Test
    @DisplayName("updateShopStatus - persists new status")
    void updateShopStatus_persists() {
        UUID shopId = UUID.randomUUID();
        Shop shop = buildShop(shopId);
        when(shopRepository.findById(shopId)).thenReturn(Optional.of(shop));
        when(shopRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        shopService.updateShopStatus(shopId, "BLOCKED");

        assertThat(shop.getStatus()).isEqualTo("BLOCKED");
        verify(auditService).log(eq("SHOP_STATUS_CHANGED"), eq("Shop"), anyString(), anyString());
    }
}
