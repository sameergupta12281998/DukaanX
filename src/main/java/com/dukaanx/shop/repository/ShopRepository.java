package com.dukaanx.shop.repository;

import com.dukaanx.shop.entity.Shop;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface ShopRepository extends JpaRepository<Shop, UUID>, JpaSpecificationExecutor<Shop> {

    Optional<Shop> findByUserId(UUID userId);

    boolean existsByGstNumber(String gstNumber);

    boolean existsByMobile(String mobile);

    @Query("SELECT s FROM Shop s JOIN FETCH s.user WHERE s.id = :shopId")
    Optional<Shop> findByIdWithUser(@Param("shopId") UUID shopId);

    /**
     * Row-locks the shop for the duration of the caller's transaction. Used only where a
     * counter on Shop (invoice number, etc.) is read-then-incremented, so concurrent
     * requests for the same shop serialize instead of racing to the same counter value.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Shop s WHERE s.id = :shopId")
    Optional<Shop> findByIdForUpdate(@Param("shopId") UUID shopId);

    @Query("SELECT s.invoiceCounter FROM Shop s WHERE s.id = :shopId")
    Long getInvoiceCounter(@Param("shopId") UUID shopId);

    @Query("""
            SELECT s FROM Shop s JOIN FETCH s.user
            WHERE (:keyword IS NULL
              OR LOWER(s.shopName) LIKE LOWER(CONCAT('%', :keyword, '%'))
              OR LOWER(s.ownerName) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<Shop> findAllWithUserByKeyword(@Param("keyword") String keyword, Pageable pageable);
}
