package com.empik.marketplace;

import com.empik.marketplace.StubMiraklServer.Response;
import com.empik.marketplace.competition.CompetitionOffer;
import com.empik.marketplace.exception.MiraklApiException;
import com.empik.marketplace.exception.MiraklRateLimitException;
import com.empik.marketplace.message.Message;
import com.empik.marketplace.message.MessageClient;
import com.empik.marketplace.message.Recipient;
import com.empik.marketplace.offer.Offer;
import com.empik.marketplace.offer.OfferFilter;
import com.empik.marketplace.offer.OfferUpsert;
import com.empik.marketplace.order.Order;
import com.empik.marketplace.order.OrderFilter;
import com.empik.marketplace.product.Product;
import com.empik.marketplace.product.ProductFilter;
import com.empik.marketplace.http.MiraklRestClientFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Drives the real RestClient and Jackson stack against a local server returning Mirakl-shaped payloads.
 */
class MiraklClientHttpTest {

    private StubMiraklServer server;
    private MiraklClient client;

    @BeforeEach
    void setUp() throws Exception {
        server = new StubMiraklServer();
        client = MiraklClient.builder()
                .baseUrl(server.baseUrl() + "/")
                .apiKey("secret-key")
                .pageSize(2)
                .prefetchPages(2)
                .initialRetryDelay(Duration.ofMillis(10))
                .readTimeout(Duration.ofSeconds(2))
                .build();
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private static String offerJson(int id) {
        return """
                {"offer_id":%d,"shop_sku":"SKU-%d","product_sku":"P%d","price":19.99,"quantity":3,
                 "state_code":"11","active":true,"product_references":[{"reference_type":"EAN","reference":"590%d"}],
                 "available_start_date":"2026-01-01T00:00:00Z","unknown_field":"ignored"}""".formatted(id, id, id, id);
    }

    @Test
    void sendsRawApiKeyAndPagesOffersWithOffsetAndMax() {
        server.on("GET /api/offers", req -> {
            int offset = Integer.parseInt(req.query().get("offset"));
            int max = Integer.parseInt(req.query().get("max"));
            String offers = IntStream.range(offset, Math.min(offset + max, 5))
                    .mapToObj(MiraklClientHttpTest::offerJson).collect(Collectors.joining(","));
            return Response.json("{\"offers\":[" + offers + "],\"total_count\":5}");
        });

        List<Offer> offers;
        try (Stream<Offer> s = client.offers().list(new OfferFilter().sku("SKU-1").sort(OfferFilter.Sort.PRICE, true))) {
            offers = s.toList();
        }

        assertThat(offers).extracting(Offer::offerId).containsExactly(0L, 1L, 2L, 3L, 4L);
        assertThat(offers.getFirst().ean()).isEqualTo("5900");
        assertThat(offers.getFirst().availableStartDate()).isEqualTo(OffsetDateTime.of(2026, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC));
        var requests = server.requests("GET /api/offers");
        assertThat(requests).hasSize(3);
        var first = requests.stream().filter(r -> r.query().get("offset").equals("0")).findFirst().orElseThrow();
        assertThat(first.header("Authorization")).isEqualTo("secret-key");
        assertThat(first.query()).containsEntry("max", "2").containsEntry("sku", "SKU-1")
                .containsEntry("sort", "price").containsEntry("order", "desc");
    }

    @Test
    void upsertSendsFullOffersToOf24() {
        server.on("POST /api/offers", req -> Response.json("{\"import_id\":42}"));

        ImportTracking tracking = client.offers().create(List.of(
                OfferUpsert.forEan("SKU-1", "5901234123457", new BigDecimal("49.90"), 7)
                        .description("Nowa")
                        .leadtimeToShip(2)
                        .build()));

        assertThat(tracking.importId()).isEqualTo(42);
        String body = server.requests("POST /api/offers").getFirst().body();
        assertThat(body).contains("\"shop_sku\":\"SKU-1\"", "\"product_id\":\"5901234123457\"",
                "\"product_id_type\":\"EAN\"", "\"price\":49.90", "\"quantity\":7", "\"state_code\":\"11\"",
                "\"leadtime_to_ship\":2", "\"update_delete\":\"update\"");
        assertThat(body).doesNotContain("discount", "null");
    }

    @Test
    void deleteSendsUpdateDeleteFlag() {
        server.on("POST /api/offers", req -> Response.json("{\"import_id\":1}"));
        client.offers().delete(List.of("SKU-9"));
        assertThat(server.requests("POST /api/offers").getFirst().body())
                .isEqualTo("{\"offers\":[{\"shop_sku\":\"SKU-9\",\"update_delete\":\"delete\"}]}");
    }

    @Test
    void stockAndPriceUpdatesArePartialCsvImports() {
        server.on("POST /api/offers/imports", req -> Response.json("{\"import_id\":7}"));

        assertThat(client.offers().updateStock("SKU-1", 12).importId()).isEqualTo(7);
        client.offers().updatePrice("SKU;2", new BigDecimal("10.50"));
        client.offers().deactivate("SKU-3");

        var requests = server.requests("POST /api/offers/imports");
        assertThat(requests).hasSize(3);
        assertThat(requests.get(0).header("Content-Type")).startsWith("multipart/form-data");
        assertThat(requests.get(0).body()).contains("name=\"import_mode\"", "PARTIAL_UPDATE",
                "filename=\"offers.csv\"", "sku;quantity\nSKU-1;12\n");
        assertThat(requests.get(1).body()).contains("sku;price\n\"SKU;2\";10.50\n");
        assertThat(requests.get(2).body()).contains("sku;quantity\nSKU-3;0\n");
    }

    @Test
    void writeMethodsValidateInputBeforeSending() {
        assertThatThrownBy(() -> client.offers().updateStock(" ", 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> client.offers().updateStock("SKU", -1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> client.offers().updatePrice("SKU", new BigDecimal("-1"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> client.offers().list(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> client.competition().listByEan("")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> client.messages().list(null)).isInstanceOf(IllegalArgumentException.class);
        assertThat(server.requests).isEmpty();
    }

    @Test
    void competitionReturnsOffersFromAllShopsForAnEan() {
        server.on("GET /api/products/offers", req -> Response.json("""
                {"products":[{"product_sku":"P1","product_title":"Książka","total_count":2,"offers":[
                  {"offer_id":1,"shop_id":10,"shop_name":"Sklep A","price":30.00,"total_price":39.99,"quantity":5,"state_code":"11","active":true},
                  {"offer_id":2,"shop_id":20,"shop_name":"Sklep B","price":31.00,"total_price":31.00,"quantity":1,"state_code":"11","active":true}
                ]}]}"""));

        List<CompetitionOffer> offers;
        try (Stream<CompetitionOffer> s = client.competition().listByEan("5901234123457")) {
            offers = s.toList();
        }

        assertThat(offers).extracting(CompetitionOffer::shopName).containsExactly("Sklep A", "Sklep B");
        assertThat(offers.getFirst().productTitle()).isEqualTo("Książka");
        assertThat(server.requests("GET /api/products/offers").getFirst().query())
                .containsEntry("product_references", "EAN|5901234123457")
                .containsEntry("all_offers", "false")
                .containsEntry("sort", "bestPrice");
    }

    @Test
    void productsAreLookedUpByReference() {
        server.on("GET /api/products", req -> Response.json("""
                {"products":[{"product_sku":"P1","product_title":"T","category_code":"books",
                  "product_references":[{"reference_type":"EAN","reference":"5901234123457"}]}],"total_count":1}"""));

        assertThat(client.products().findByEan("5901234123457")).map(Product::productSku).contains("P1");
        assertThat(server.requests("GET /api/products").getFirst().query())
                .containsEntry("product_references", "EAN|5901234123457");
    }

    @Test
    void productLookupIsOneRequestEvenWithoutTotalCount() {
        server.on("GET /api/products", req -> Response.json("""
                {"products":[{"product_sku":"P1"},{"product_sku":"P2"}]}"""));

        try (Stream<Product> s = client.products().list(new ProductFilter().ean("1").ean("2"))) {
            assertThat(s.map(Product::productSku).toList()).containsExactly("P1", "P2");
        }
        assertThat(server.requests("GET /api/products")).hasSize(1);
        assertThat(server.requests("GET /api/products").getFirst().query())
                .containsEntry("max", "100").containsEntry("product_references", "EAN|1,EAN|2");
    }

    @Test
    void productFilterStaysWithinTheReferenceLimit() {
        ProductFilter filter = new ProductFilter();
        IntStream.range(0, ProductFilter.MAX_REFERENCES).forEach(i -> filter.ean("ean" + i));
        assertThatThrownBy(() -> filter.ean("one-too-many")).isInstanceOf(IllegalArgumentException.class);
        assertThat(filter.toQueryParams().getFirst("product_references").split(",")).hasSize(ProductFilter.MAX_REFERENCES);
    }

    @Test
    void orderGetIsASingleUnpagedRequest() {
        server.on("GET /api/orders", req -> Response.json("""
                {"orders":[{"order_id":"E-1","order_state":"SHIPPED"}],"total_count":1}"""));

        assertThat(client.orders().get("E-1")).map(Order::orderState).contains("SHIPPED");
        assertThat(server.requests("GET /api/orders")).singleElement().satisfies(r ->
                assertThat(r.query()).containsEntry("order_ids", "E-1").containsEntry("paginate", "false"));
    }

    @Test
    void threadsWithMoreMessagesThanReturnedAreReadInFull() {
        server.on("GET /api/inbox/threads", req -> Response.json("""
                {"data":[{"id":"t1","metadata":{"total_count":2},"messages":[{"id":"m2","body":"latest"}]}]}"""));
        server.on("GET /api/inbox/threads/t1", req -> Response.json("""
                {"id":"t1","metadata":{"total_count":2},"messages":[{"id":"m1","body":"first"},{"id":"m2","body":"latest"}]}"""));

        try (Stream<Message> s = client.messages().list("E-1")) {
            assertThat(s.map(Message::body).toList()).containsExactly("first", "latest");
        }
        assertThat(server.requests("GET /api/inbox/threads/t1")).hasSize(1);
    }

    @Test
    void threadsWithoutAMessageCountAreReadInFull() {
        server.on("GET /api/inbox/threads", req -> Response.json("""
                {"data":[{"id":"t9","messages":[{"id":"m2","body":"latest"}]}]}"""));
        server.on("GET /api/inbox/threads/t9", req -> Response.json("""
                {"id":"t9","messages":[{"id":"m1","body":"first"},{"id":"m2","body":"latest"}]}"""));

        try (Stream<Message> s = client.messages().list("E-1")) {
            assertThat(s.map(Message::body).toList()).containsExactly("first", "latest");
        }
    }

    @Test
    void failedFilterCallsLeaveTheFilterUnchanged() {
        var filter = new com.empik.marketplace.message.ThreadFilter().orders(List.of("E-1"));
        assertThatThrownBy(() -> filter.offers(List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThat(filter.toQueryParams()).containsEntry("entity_type", List.of("MMP_ORDER"));
    }

    @Test
    void offerUpsertRejectsNegativeLeadTime() {
        assertThatThrownBy(() -> new OfferUpsert("S", "590", "EAN", BigDecimal.ONE, 1, "11", null, null, -1,
                null, null, null, null, null, null, "update")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void productImportUploadsCsvWithHeaderUnion() {
        server.on("POST /api/products/imports", req -> Response.json("{\"import_id\":5}"));

        client.products().create(List.of(
                Map.of("category", "books", "title", "A"),
                Map.of("category", "books", "ean", "590")));

        String body = server.requests("POST /api/products/imports").getFirst().body();
        assertThat(body).contains("name=\"file\"", "name=\"operator_format\"");
        assertThat(body).containsAnyOf("category;title;ean", "title;category;ean", "category;ean;title");
    }

    @Test
    void ordersAreFilteredAndPaged() {
        server.on("GET /api/orders", req -> Response.json("""
                {"orders":[{"order_id":"E-1","order_state":"SHIPPING","total_price":59.99,
                  "customer":{"firstname":"Jan","shipping_address":{"city":"Kraków"}},
                  "order_lines":[{"order_line_id":"E-1-1","offer_sku":"SKU-1","quantity":2,"order_line_state":"SHIPPING"}]}],
                 "total_count":1}"""));

        List<Order> orders;
        try (Stream<Order> s = client.orders().list(new OrderFilter()
                .orderStateCodes(List.of("SHIPPING", "WAITING_ACCEPTANCE"))
                .updatedFrom(OffsetDateTime.parse("2026-11-01T10:00:00+01:00")))) {
            orders = s.toList();
        }

        assertThat(orders).hasSize(1);
        assertThat(orders.getFirst().customer().shippingAddress().city()).isEqualTo("Kraków");
        assertThat(orders.getFirst().orderLines().getFirst().offerSku()).isEqualTo("SKU-1");
        assertThat(server.requests("GET /api/orders").getFirst().query())
                .containsEntry("order_state_codes", "SHIPPING,WAITING_ACCEPTANCE")
                .containsEntry("start_update_date", "2026-11-01T09:00:00Z")
                .containsEntry("paginate", "true");
    }

    @Test
    void messageThreadsFollowPageTokens() {
        AtomicInteger calls = new AtomicInteger();
        server.on("GET /api/inbox/threads", req -> {
            calls.incrementAndGet();
            if (req.query().get("page_token") == null) {
                return Response.json("""
                        {"data":[{"id":"t1","metadata":{"total_count":1},"messages":[{"id":"m1","body":"Dzień dobry","from":{"type":"CUSTOMER"}}]}],
                         "next_page_token":"abc"}""");
            }
            return Response.json("""
                    {"data":[{"id":"t2","metadata":{"total_count":1},"messages":[{"id":"m2","body":"Second"}]}]}""");
        });

        List<Message> messages;
        try (Stream<Message> s = client.messages().list("E-1")) {
            messages = s.toList();
        }

        assertThat(messages).extracting(Message::body).containsExactly("Dzień dobry", "Second");
        var first = server.requests("GET /api/inbox/threads").getFirst();
        assertThat(first.query()).containsEntry("entity_type", "MMP_ORDER").containsEntry("entity_id", "E-1")
                .containsEntry("with_messages", "true").containsEntry("limit", "2");
        assertThat(server.requests("GET /api/inbox/threads").get(1).query()).containsOnlyKeys("page_token");
        assertThat(calls).hasValue(2);
    }

    @Test
    void orderThreadAndReplyAreMultipartJson() {
        server.on("POST /api/orders/E-1/threads", req -> Response.json("{\"thread_id\":\"t1\",\"message_id\":\"m1\"}"));
        server.on("POST /api/inbox/threads/t1/message", req -> Response.json("{\"thread_id\":\"t1\",\"message_id\":\"m2\"}"));

        MessageClient.MessageSent sent = client.messages()
                .createOrderThread("E-1", "Wysyłka", "Paczka wyszła", List.of("CUSTOMER"));
        client.messages().reply("t1", "Dziękujemy", List.of(Recipient.CUSTOMER, Recipient.OPERATOR));

        assertThat(sent.threadId()).isEqualTo("t1");
        String create = server.requests("POST /api/orders/E-1/threads").getFirst().body();
        assertThat(create).contains("name=\"thread_input\"", "application/json",
                "\"topic\":{", "\"type\":\"FREE_TEXT\"", "\"value\":\"Wysyłka\"", "\"to\":[\"CUSTOMER\"]");
        String reply = server.requests("POST /api/inbox/threads/t1/message").getFirst().body();
        assertThat(reply).contains("name=\"message_input\"", "\"body\":\"Dziękujemy\"",
                "{\"type\":\"CUSTOMER\"}", "{\"type\":\"OPERATOR\"}");
    }

    @Test
    void categoriesComeFromHierarchies() {
        server.on("GET /api/hierarchies", req -> Response.json("""
                {"hierarchies":[{"code":"books","label":"Książki","level":1,"parent_code":""},
                                {"code":"novels","label":"Powieści","level":2,"parent_code":"books"}]}"""));
        assertThat(client.categories().list()).extracting("code").containsExactly("books", "novels");
    }

    @Test
    void retriesAfter429HonouringRetryAfter() {
        AtomicInteger calls = new AtomicInteger();
        server.on("GET /api/offers/1", req -> calls.incrementAndGet() == 1
                ? new Response(429, "", Map.of("Retry-After", "0"))
                : Response.json(offerJson(1)));

        assertThat(client.offers().get(1).shopSku()).isEqualTo("SKU-1");
        assertThat(calls).hasValue(2);
        assertThat(server.requests("GET /api/offers/1")).allSatisfy(r ->
                assertThat(r.header("Authorization")).isEqualTo("secret-key"));
    }

    @Test
    void raisesRateLimitExceptionWhenRetriesRunOut() {
        server.on("GET /api/offers/1", req -> new Response(429, "", Map.of("Retry-After", "0")));
        assertThatThrownBy(() -> client.offers().get(1)).isInstanceOf(MiraklRateLimitException.class);
        assertThat(server.requests("GET /api/offers/1")).hasSize(4);
    }

    @Test
    void apiErrorsCarryStatusAndMessage() {
        server.on("GET /api/offers/1", req -> Response.status(400, "{\"status\":400,\"message\":\"Invalid offer\"}"));
        assertThatThrownBy(() -> client.offers().get(1))
                .isInstanceOfSatisfying(MiraklApiException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(400);
                    assertThat(e.getMessage()).contains("Invalid offer");
                });
    }

    @Test
    void apiErrorsSurfaceFromStreams() {
        server.on("GET /api/orders", req -> Response.status(500, "oops"));
        try (Stream<Order> s = client.orders().list()) {
            assertThatThrownBy(s::toList).isInstanceOfSatisfying(MiraklApiException.class,
                    e -> assertThat(e.getStatusCode()).isEqualTo(500));
        }
    }

    @Test
    void readTimeoutFailsTheCall() {
        server.on("GET /api/offers/1", req -> {
            try {
                Thread.sleep(5_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return Response.json(offerJson(1));
        });
        assertThatThrownBy(() -> client.offers().get(1)).isInstanceOf(RuntimeException.class);
    }

    @Test
    void baseUrlIsNormalised() {
        assertThat(MiraklRestClientFactory.apiBaseUrl("https://marketplace.empik.com")).isEqualTo("https://marketplace.empik.com/api");
        assertThat(MiraklRestClientFactory.apiBaseUrl("https://marketplace.empik.com/")).isEqualTo("https://marketplace.empik.com/api");
        assertThat(MiraklRestClientFactory.apiBaseUrl("https://marketplace.empik.com/api/")).isEqualTo("https://marketplace.empik.com/api");
        assertThatThrownBy(() -> MiraklRestClientFactory.apiBaseUrl(" ")).isInstanceOf(IllegalArgumentException.class);
    }
}
