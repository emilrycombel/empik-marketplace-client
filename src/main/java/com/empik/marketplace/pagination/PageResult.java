package com.empik.marketplace.pagination;

import java.util.List;

public record PageResult<T>(List<T> items, long totalCount) {
}
