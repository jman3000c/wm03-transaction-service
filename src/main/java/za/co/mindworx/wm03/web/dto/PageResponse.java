package za.co.mindworx.wm03.web.dto;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/**
 * One page of results. Used instead of returning a Spring {@link Page} directly, because the JSON
 * shape of {@code PageImpl} is not a stable contract.
 *
 * @param content       the rows on this page
 * @param page          the page number, starting at 0
 * @param size          the page size that was applied, at most 100
 * @param totalElements the number of rows on all pages
 * @param totalPages    the number of pages
 * @param <T>           the row type
 * @author MANDLA_JIANE
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    /**
     * Converts a Spring Data page, mapping each row.
     *
     * @param page   the page from the repository
     * @param mapper converts one entity into a response row
     * @param <E>    the entity type
     * @param <T>    the row type
     * @return the page response
     */
    public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.getContent().stream().map(mapper).toList(), page.getNumber(),
                page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
