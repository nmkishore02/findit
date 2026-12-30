package com.kishore.findit.repository;

import com.kishore.findit.model.Item;
import com.kishore.findit.model.ItemStatus;
import com.kishore.findit.model.ItemType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

/**
 * Database access for items.
 *
 * @EntityGraph("owner") tells JPA to load the reporter in the same SQL query
 * as the item (a JOIN) instead of running one extra query per item.
 */
public interface ItemRepository
        extends JpaRepository<Item, Long>, JpaSpecificationExecutor<Item> {

    /** One page of items matching the search. Pageable carries page number, size and sort order. */
    @Override
    @EntityGraph(attributePaths = "owner")
    Page<Item> findAll(Specification<Item> spec, Pageable pageable);

    @EntityGraph(attributePaths = "owner")
    Optional<Item> findWithOwnerById(Long id);

    @EntityGraph(attributePaths = "owner")
    List<Item> findByOwnerIdOrderByIdDesc(Long ownerId);

    long countByItemType(ItemType itemType);

    long countByStatus(ItemStatus status);
}
