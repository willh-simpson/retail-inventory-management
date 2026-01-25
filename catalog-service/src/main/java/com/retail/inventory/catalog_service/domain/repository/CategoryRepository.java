package com.retail.inventory.catalog_service.domain.repository;

import com.retail.inventory.catalog_service.domain.model.catalog.Category;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CategoryRepository extends MongoRepository<Category, String> {
    List<Category> findByParentId(String parentId);
}
