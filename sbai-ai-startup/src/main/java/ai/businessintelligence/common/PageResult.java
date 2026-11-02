package ai.businessintelligence.common;

import lombok.Data;
import java.util.List;

@Data
public class PageResult<T> {
    private List<T> items;
    private long total;
    private int page;
    private int size;

    public static <T> PageResult<T> of(List<T> items, long total, int page, int size) {
        PageResult<T> r = new PageResult<>();
        r.setItems(items);
        r.setTotal(total);
        r.setPage(page);
        r.setSize(size);
        return r;
    }
}
