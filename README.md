# empik-marketplace-client

Java client for the Empik marketplace seller API (Mirakl Marketplace Platform), built on Spring Boot 4 / Spring Framework 7 `RestClient`, Jackson 3, records and the Log4j 2 API.

## Setup

In a Spring Boot application, add the dependency and configure:

```yaml
empik:
  marketplace:
    base-url: https://marketplace.empik.com   # /api is appended when missing
    api-key: ${EMPIK_API_KEY}
```

Then inject `MiraklClient`. Without an API key source the application starts normally and no client is created.

Without Spring:

```java
MiraklClient client = MiraklClient.builder()
        .baseUrl("https://marketplace.empik.com")
        .apiKey(System.getenv("EMPIK_API_KEY"))
        .build();
```

### All settings (`empik.marketplace.*`)

| Property | Default | Meaning |
|---|---|---|
| `base-url` | none (required) | Mirakl host |
| `api-key` | none | Shop API key, sent as the raw `Authorization` header |
| `api-key-file` | none | Keep the key in this file (owner-only, written atomically) |
| `token-store` | none | `jdbc` keeps the key in a database table (needs a `DataSource`) |
| `connect-timeout` | `10s` | |
| `read-timeout` | `30s` | |
| `rate-limit.max-retries` | `3` | Retries after HTTP 429; `0` disables retrying |
| `rate-limit.initial-delay` | `1s` | Backoff before the first retry, doubled each time; `Retry-After` wins when longer |
| `pagination.page-size` | `50` | Items per request (Mirakl allows at most 100) |
| `pagination.prefetch-pages` | `2` | Pages loaded ahead of the one being read |
| `jdbc.table-name` | `mirakl_token` | |
| `jdbc.store-key` | `default` | Row key, so several shops can share the table |
| `jdbc.init-table` | `true` | Create the table on startup when missing |

### Persisting the API key

The key can be kept in a file (`api-key-file`), a database (`token-store: jdbc`) or your own `TokenStore` bean. When a store is used, `api-key` only seeds an empty store; a stored key wins over configuration, so a key rotated with `PersistedTokenProvider.saveToken(..)` survives restarts.

## Usage

Fetch operations return lazy `Stream`s that page through results on demand, keeping two pages loading ahead. **Close them** (try-with-resources) unless you read them to the end.

```java
try (Stream<Offer> offers = client.offers().list(new OfferFilter().offerStateCodes(List.of("11")))) {
    offers.filter(o -> o.quantity() == 0).forEach(System.out::println);
}

try (Stream<Order> orders = client.orders().list(new OrderFilter()
        .orderStateCodes(List.of("WAITING_ACCEPTANCE"))
        .updatedFrom(OffsetDateTime.now().minusDays(1)))) {
    orders.forEach(this::handle);
}
```

| Operation | Method | Mirakl API |
|---|---|---|
| List / get offers | `offers().list(filter)`, `offers().get(id)` | OF21, OF22 |
| Create / update offers (whole offer) | `offers().create(..)`, `offers().update(..)` | OF24 |
| Delete offers | `offers().delete(skus)` | OF24 `update_delete=delete` |
| Update stock / price only | `offers().updateStock(..)`, `offers().updatePrice(..)` | OF01 `PARTIAL_UPDATE` |
| Deactivate offer | `offers().deactivate(sku)` | OF01, stock set to 0 |
| Import status | `offers().getImport(id)` | OF02 |
| Find products | `products().list(filter)`, `products().findByEan(ean)` | P31 |
| Create products | `products().create(rows)`, `products().importFile(..)` | P41, status P42 |
| List / get orders | `orders().list(filter)`, `orders().get(id)` | OR11 |
| Read messages | `messages().listThreads(filter)`, `messages().list(orderId)`, `messages().getThread(id)` | M11, M10 |
| Write messages | `messages().reply(..)`, `messages().createOrderThread(..)` | M12, OR43 |
| Competing offers for an EAN | `competition().listByEan(ean)` | P11 |
| Categories | `categories().list()` | H11 |

Notes:
- OF24 replaces the whole offer: fields you leave `null` are reset. Use `updateStock` / `updatePrice` to change one field.
- Mirakl has no "active" flag to set, so `deactivate` sets stock to 0; setting stock again reactivates the offer. Use `delete` to remove it.
- Imports (OF24, OF01, P41) are asynchronous: they return an `ImportTracking` id to check with `getImport`.
- `competition().listByEan` includes your own offers; compare `shopId` with your shop to tell them apart.
- Errors raise `MiraklApiException` (status, error code, body); exhausted 429 retries raise `MiraklRateLimitException`.

## Logging

The library logs through the Log4j 2 API under `com.empik.marketplace` and ships no logging backend or configuration. Add `spring-boot-starter-log4j2` (or another Log4j 2 API backend) to your application and configure the logger in your own `log4j2.xml`:

```xml
<Logger name="com.empik.marketplace" level="debug" additivity="false">
    <AppenderRef ref="Console"/>
</Logger>
```

## Building

```
gradle build
```

The project targets Java 26; `build.gradle` currently compiles with `release 21` because the build container only has JDK 21. Raise both values to 26 when building on a JDK 26 toolchain.
