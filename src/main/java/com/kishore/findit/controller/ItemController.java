package com.kishore.findit.controller;

import com.kishore.findit.dto.ItemRequest;
import com.kishore.findit.dto.ItemResponse;
import com.kishore.findit.dto.ItemStatsResponse;
import com.kishore.findit.dto.PagedResponse;
import com.kishore.findit.model.Categories;
import com.kishore.findit.model.User;
import com.kishore.findit.service.ImageStorageService;
import com.kishore.findit.service.ItemService;
import com.kishore.findit.service.UserService;

import jakarta.validation.Valid;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.List;

/**
 * REST endpoints for lost and found items.
 * Reading is public; creating needs a login; editing and deleting need the owner.
 */
@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;
    private final UserService userService;

    public ItemController(ItemService itemService, UserService userService) {
        this.itemService = itemService;
        this.userService = userService;
    }

    /**
     * GET /api/items?keyword=&itemType=&category=&status=&page=0&size=12
     * All parameters are optional. Returns one page of results.
     */
    @GetMapping
    public PagedResponse<ItemResponse> getItems(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            Authentication authentication) {

        return itemService.search(keyword, itemType, category, status, page, size,
                optionalUser(authentication));
    }

    /** GET /api/items/search?keyword=wallet  (keyword search only) */
    @GetMapping("/search")
    public PagedResponse<ItemResponse> searchItems(
            @RequestParam String keyword,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            Authentication authentication) {

        return itemService.search(keyword, null, null, null, page, size,
                optionalUser(authentication));
    }

    /** GET /api/items/mine - the reports created by the logged-in user. */
    @GetMapping("/mine")
    public List<ItemResponse> getMyItems(Authentication authentication) {
        return itemService.getByOwner(requiredUser(authentication));
    }

    /** GET /api/items/stats - counts for the dashboard. */
    @GetMapping("/stats")
    public ItemStatsResponse getStats() {
        return itemService.getStats();
    }

    /** GET /api/items/categories - the categories the API accepts. */
    @GetMapping("/categories")
    public List<String> getCategories() {
        return Categories.ALL;
    }

    @GetMapping("/{id}")
    public ItemResponse getItemById(@PathVariable Long id, Authentication authentication) {
        return itemService.getById(id, optionalUser(authentication));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse createItem(
            @Valid @RequestBody ItemRequest request,
            Authentication authentication) {

        return itemService.create(request, requiredUser(authentication));
    }

    @PutMapping("/{id}")
    public ItemResponse updateItem(
            @PathVariable Long id,
            @Valid @RequestBody ItemRequest request,
            Authentication authentication) {

        return itemService.update(id, request, requiredUser(authentication));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(@PathVariable Long id, Authentication authentication) {
        itemService.delete(id, requiredUser(authentication));
    }

    // ------------------------------------------------------------------ photos

    /** GET /api/items/{id}/image - the photo itself (public, like the item). */
    @GetMapping("/{id}/image")
    public ResponseEntity<Resource> getImage(@PathVariable Long id) {
        Path path = itemService.getImagePath(id);

        return ResponseEntity.ok()
                .contentType(ImageStorageService.mediaTypeFor(path.getFileName().toString()))
                .body(new FileSystemResource(path));
    }

    /** POST /api/items/{id}/image - upload or replace the photo (form field name: file). */
    @PostMapping(path = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ItemResponse uploadImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {

        return itemService.setImage(id, file, requiredUser(authentication));
    }

    /** DELETE /api/items/{id}/image - remove the photo. */
    @DeleteMapping("/{id}/image")
    public ItemResponse deleteImage(@PathVariable Long id, Authentication authentication) {
        return itemService.removeImage(id, requiredUser(authentication));
    }

    private User optionalUser(Authentication authentication) {
        return userService.findCurrentUser(authentication).orElse(null);
    }

    private User requiredUser(Authentication authentication) {
        return userService.findCurrentUser(authentication)
                .orElseThrow(() -> new InsufficientAuthenticationException("Not logged in"));
    }
}
