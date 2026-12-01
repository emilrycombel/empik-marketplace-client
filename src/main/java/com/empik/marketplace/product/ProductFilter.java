package com.empik.marketplace.product;

import com.empik.marketplace.internal.Args;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.util.ArrayList;
import java.util.List;

/**
 * Criteria for P31. Mirakl's seller API looks products up by reference only, so at least one
 * reference (for example an EAN) is required, and at most {@value #MAX_REFERENCES}.
 */
public class ProductFilter {

    public static final int MAX_REFERENCES = 100;

    private final List<ProductReference> references = new ArrayList<>();
    private String locale;

    public ProductFilter ean(String ean) {
        return reference(ProductReference.ean(ean));
    }

    public ProductFilter reference(ProductReference reference) {
        Args.notNull(reference, "reference");
        if (references.size() >= MAX_REFERENCES) {
            throw new IllegalArgumentException("references accepts at most " + MAX_REFERENCES + " values");
        }
        references.add(reference);
        return this;
    }

    public ProductFilter references(List<ProductReference> refs) {
        Args.notEmpty(refs, "references");
        if (references.size() + refs.size() > MAX_REFERENCES) {
            throw new IllegalArgumentException("references accepts at most " + MAX_REFERENCES + " values");
        }
        refs.forEach(this::reference);
        return this;
    }

    /** Locale for labels, e.g. {@code pl_PL}. */
    public ProductFilter locale(String locale) {
        this.locale = Args.notBlank(locale, "locale");
        return this;
    }

    public MultiValueMap<String, String> toQueryParams() {
        if (references.isEmpty()) {
            throw new IllegalStateException("ProductFilter needs at least one product reference");
        }
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("product_references", String.join(",", references.stream().map(ProductReference::toParam).toList()));
        if (locale != null) params.add("locale", locale);
        return params;
    }
}
