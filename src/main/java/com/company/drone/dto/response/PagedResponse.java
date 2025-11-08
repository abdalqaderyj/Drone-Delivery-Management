package com.company.drone.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Generic DTO for paginated API responses.
 * <p>
 * Provides a consistent structure for paginated results across all list endpoints,
 * including pagination metadata to help clients navigate through results.
 * </p>
 * <p>
 * Example response:
 * <pre>
 * {
 *   "content": [
 *     { "id": "...", "status": "..." },
 *     { "id": "...", "status": "..." }
 *   ],
 *   "page": 0,
 *   "size": 50,
 *   "totalElements": 123,
 *   "totalPages": 3
 * }
 * </pre>
 * </p>
 *
 * @param <T> the type of elements in the page
 * @author Drone Delivery System
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PagedResponse<T> {

    /**
     * List of elements for the current page.
     */
    private List<T> content;

    /**
     * Current page number (zero-based).
     */
    private int page;

    /**
     * Number of elements per page.
     */
    private int size;

    /**
     * Total number of elements across all pages.
     */
    private long totalElements;

    /**
     * Total number of pages.
     */
    private int totalPages;
}
