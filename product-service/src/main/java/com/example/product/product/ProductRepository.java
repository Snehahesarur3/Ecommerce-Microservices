package com.example.product.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByCategoryIgnoreCase(String category, Pageable pageable);

    boolean existsBySku(String sku);

    /**
     * Atomic "take stock if available": a single UPDATE with the check in the WHERE clause.
     * Two orders racing for the last unit can't both succeed; the second one updates 0 rows.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Product p
               set p.stockQuantity = p.stockQuantity - :qty, p.version = p.version + 1, p.updatedAt = :now
             where p.id = :id and p.stockQuantity >= :qty""")
    int reserveStock(@Param("id") Long id, @Param("qty") int qty, @Param("now") Instant now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Product p
               set p.stockQuantity = p.stockQuantity + :qty, p.version = p.version + 1, p.updatedAt = :now
             where p.id = :id""")
    int releaseStock(@Param("id") Long id, @Param("qty") int qty, @Param("now") Instant now);
}
