package com.msarvagya.ordermanagement.repository;

import com.msarvagya.ordermanagement.dto.ProductDto;
import com.msarvagya.ordermanagement.entity.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.*;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    @Query("SELECT p FROM Product p WHERE p.id IN :itemIds AND p.active = true")
    List<Product> findAllActiveProductsById(@Param("itemIds") Set<UUID> itemIds);
}
