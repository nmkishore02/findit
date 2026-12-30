package com.kishore.findit.service;

import com.kishore.findit.dto.ItemRequest;
import com.kishore.findit.dto.ItemResponse;
import com.kishore.findit.dto.ItemStatsResponse;
import com.kishore.findit.dto.PagedResponse;
import com.kishore.findit.exception.BadRequestException;
import com.kishore.findit.exception.ForbiddenOperationException;
import com.kishore.findit.exception.ResourceNotFoundException;
import com.kishore.findit.model.Categories;
import com.kishore.findit.model.Item;
import com.kishore.findit.model.ItemStatus;
import com.kishore.findit.model.ItemType;
import com.kishore.findit.model.User;
import com.kishore.findit.repository.ItemRepository;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Business logic for item reports: create, read, update, delete, search.
 * The ownership rule ("only the reporter can change a report") is enforced here.
 */
@Service
@Transactional(readOnly = true)
public class ItemService {

    public static final int DEFAULT_PAGE_SIZE = 12;
    public static final int MAX_PAGE_SIZE = 50;

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "id");

    private final ItemRepository itemRepository;
    private final ImageStorageService imageStorageService;

    public ItemService(ItemRepository itemRepository, ImageStorageService imageStorageService) {
        this.itemRepository = itemRepository;
        this.imageStorageService = imageStorageService;
    }

    /**
     * Search and filter in one query. Every argument is optional; the ones
     * that are given are combined with AND. The keyword matches the title,
     * description or location (case-insensitive, partial match).
     *
     * Results come back one page at a time (pagination), newest first.
     * page is 0-based; size is how many items per page (1 to 50).
     */
    public PagedResponse<ItemResponse> search(String keyword,
                                              String itemType,
                                              String category,
                                              String status,
                                              Integer page,
                                              Integer size,
                                              User currentUser) {

        int pageNumber = page == null ? 0 : page;
        int pageSize = size == null ? DEFAULT_PAGE_SIZE : size;
        if (pageNumber < 0) {
            throw new BadRequestException("Page must be 0 or greater");
        }
        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new BadRequestException("Size must be between 1 and " + MAX_PAGE_SIZE);
        }

        ItemType typeFilter = parseItemType(itemType);
        ItemStatus statusFilter = parseStatus(status);
        String categoryFilter = parseCategory(category);
        String keywordFilter = isBlank(keyword) ? null : keyword.trim().toLowerCase();

        Specification<Item> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (typeFilter != null) {
                predicates.add(builder.equal(root.get("itemType"), typeFilter));
            }
            if (statusFilter != null) {
                predicates.add(builder.equal(root.get("status"), statusFilter));
            }
            if (categoryFilter != null) {
                predicates.add(builder.equal(
                        builder.lower(root.get("category")), categoryFilter.toLowerCase()));
            }
            if (keywordFilter != null) {
                String pattern = "%" + escapeLike(keywordFilter) + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("title")), pattern, '\\'),
                        builder.like(builder.lower(root.get("description")), pattern, '\\'),
                        builder.like(builder.lower(root.get("location")), pattern, '\\')));
            }

            return builder.and(predicates.toArray(new Predicate[0]));
        };

        Page<Item> result = itemRepository.findAll(
                specification, PageRequest.of(pageNumber, pageSize, NEWEST_FIRST));

        List<ItemResponse> items = result.getContent().stream()
                .map(item -> toResponse(item, currentUser))
                .toList();

        return PagedResponse.from(result, items);
    }

    public ItemResponse getById(Long id, User currentUser) {
        return toResponse(findItem(id), currentUser);
    }

    public List<ItemResponse> getByOwner(User owner) {
        return itemRepository.findByOwnerIdOrderByIdDesc(owner.getId()).stream()
                .map(item -> toResponse(item, owner))
                .toList();
    }

    public ItemStatsResponse getStats() {
        return new ItemStatsResponse(
                itemRepository.count(),
                itemRepository.countByItemType(ItemType.LOST),
                itemRepository.countByItemType(ItemType.FOUND),
                itemRepository.countByStatus(ItemStatus.AVAILABLE),
                itemRepository.countByStatus(ItemStatus.CLAIMED));
    }

    @Transactional
    public ItemResponse create(ItemRequest request, User owner) {
        Item item = new Item();
        applyRequest(item, request);
        item.setOwner(owner);
        return toResponse(itemRepository.save(item), owner);
    }

    @Transactional
    public ItemResponse update(Long id, ItemRequest request, User currentUser) {
        Item item = findItem(id);
        requireOwner(item, currentUser, "edit");
        applyRequest(item, request);
        return toResponse(itemRepository.save(item), currentUser);
    }

    @Transactional
    public void delete(Long id, User currentUser) {
        Item item = findItem(id);
        requireOwner(item, currentUser, "delete");
        String imageFilename = item.getImageFilename();
        itemRepository.delete(item);
        imageStorageService.delete(imageFilename);
    }

    // ------------------------------------------------------------------ photos

    /** Adds or replaces the photo of an item. Only the owner may do this. */
    @Transactional
    public ItemResponse setImage(Long id, MultipartFile file, User currentUser) {
        Item item = findItem(id);
        requireOwner(item, currentUser, "edit");

        String oldFilename = item.getImageFilename();
        item.setImageFilename(imageStorageService.store(file));
        ItemResponse response = toResponse(itemRepository.save(item), currentUser);

        imageStorageService.delete(oldFilename);
        return response;
    }

    /** Removes the photo of an item. Only the owner may do this. */
    @Transactional
    public ItemResponse removeImage(Long id, User currentUser) {
        Item item = findItem(id);
        requireOwner(item, currentUser, "edit");

        String oldFilename = item.getImageFilename();
        item.setImageFilename(null);
        ItemResponse response = toResponse(itemRepository.save(item), currentUser);

        imageStorageService.delete(oldFilename);
        return response;
    }

    /** The photo file of an item. Throws 404 if the item has no photo. */
    public Path getImagePath(Long id) {
        Item item = findItem(id);
        return imageStorageService.find(item.getImageFilename())
                .orElseThrow(() -> new ResourceNotFoundException("This item has no photo"));
    }

    // ---------------------------------------------------------------- helpers

    private Item findItem(Long id) {
        return itemRepository.findWithOwnerById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with ID: " + id));
    }

    private void requireOwner(Item item, User currentUser, String action) {
        boolean isOwner = item.getOwner() != null
                && item.getOwner().getId().equals(currentUser.getId());

        if (!isOwner) {
            throw new ForbiddenOperationException(
                    "You can only " + action + " items that you reported");
        }
    }

    private void applyRequest(Item item, ItemRequest request) {
        item.setTitle(request.getTitle().trim());
        item.setDescription(request.getDescription().trim());
        item.setLocation(request.getLocation().trim());
        item.setCategory(parseCategory(request.getCategory()));
        item.setItemType(parseItemType(request.getItemType()));
        item.setDateOccurred(request.getDateOccurred());

        ItemStatus status = parseStatus(request.getStatus());
        if (status != null) {
            item.setStatus(status);
        } else if (item.getStatus() == null) {
            item.setStatus(ItemStatus.AVAILABLE);
        }
    }

    private ItemResponse toResponse(Item item, User currentUser) {
        User owner = item.getOwner();
        boolean loggedIn = currentUser != null;
        boolean ownedByCurrentUser = loggedIn && owner != null
                && owner.getId().equals(currentUser.getId());

        return new ItemResponse(
                item.getId(),
                item.getTitle(),
                item.getDescription(),
                item.getCategory(),
                item.getLocation(),
                item.getItemType() == null ? null : item.getItemType().name(),
                item.getStatus() == null ? null : item.getStatus().name(),
                item.getDateOccurred(),
                imageUrl(item),
                owner == null ? null : owner.getId(),
                owner == null ? null : owner.getName(),
                loggedIn && owner != null ? owner.getEmail() : null,
                ownedByCurrentUser,
                item.getCreatedAt(),
                item.getUpdatedAt());
    }

    /** The ?v= part changes when the photo changes, so browsers do not show an old cached photo. */
    private static String imageUrl(Item item) {
        String filename = item.getImageFilename();
        if (filename == null || filename.isBlank()) {
            return null;
        }
        String version = filename.length() >= 8 ? filename.substring(0, 8) : filename;
        return "/api/items/" + item.getId() + "/image?v=" + version;
    }

    private static ItemType parseItemType(String value) {
        if (isBlank(value)) {
            return null;
        }
        try {
            return ItemType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Item type must be LOST or FOUND");
        }
    }

    private static ItemStatus parseStatus(String value) {
        if (isBlank(value)) {
            return null;
        }
        try {
            return ItemStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Status must be AVAILABLE or CLAIMED");
        }
    }

    private static String parseCategory(String value) {
        if (isBlank(value)) {
            return null;
        }
        return Categories.normalize(value)
                .orElseThrow(() -> new BadRequestException(
                        "Category must be one of: " + String.join(", ", Categories.ALL)));
    }

    /** Makes % and _ in the user's keyword match literally instead of acting as wildcards. */
    private static String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
