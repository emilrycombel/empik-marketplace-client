package com.empik.marketplace.category;

import com.empik.marketplace.internal.Args;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * The marketplace category tree (H11). H11 is not paginated; it returns the whole tree, or the
 * part under one category.
 */
public class CategoryClient {

    private final RestClient restClient;

    public CategoryClient(RestClient restClient) {
        this.restClient = Args.notNull(restClient, "restClient");
    }

    /** Every category. */
    public List<Category> list() {
        return fetch(null, null);
    }

    /**
     * The given category and its descendants.
     *
     * @param code     category code to start from
     * @param maxLevel how many levels below it to include, or {@code null} for all
     */
    public List<Category> list(String code, Integer maxLevel) {
        if (maxLevel != null) {
            Args.notNegative(maxLevel, "maxLevel");
        }
        return fetch(Args.notBlank(code, "code"), maxLevel);
    }

    private List<Category> fetch(String code, Integer maxLevel) {
        HierarchiesResponse response = restClient.get()
                .uri(b -> {
                    b.path("/hierarchies");
                    if (code != null) b.queryParam("hierarchy", code);
                    if (maxLevel != null) b.queryParam("max_level", maxLevel);
                    return b.build();
                })
                .retrieve()
                .body(HierarchiesResponse.class);
        return response == null || response.hierarchies() == null ? List.of() : response.hierarchies();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record HierarchiesResponse(@JsonProperty("hierarchies") List<Category> hierarchies) {
    }
}
