package pro.robomaster.aimiddleware.common;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * Pagination result wrapper
 */
@Data
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private long total;
    private long page;
    private long size;
    private long pages;
    private List<T> records;

    public PageResult() {
    }

    public PageResult(long total, long page, long size, List<T> records) {
        this.total = total;
        this.page = page;
        this.size = size;
        this.records = records;
        this.pages = (total + size - 1) / size;
    }

    public static <T> PageResult<T> build(long total, long page, long size, List<T> records) {
        return new PageResult<>(total, page, size, records);
    }
}
