package com.empik.marketplace;

import com.empik.marketplace.competition.CompetitionClient;
import com.empik.marketplace.message.MessageClient;
import com.empik.marketplace.offer.OfferClient;
import com.empik.marketplace.order.OrderClient;
import com.empik.marketplace.product.ProductClient;

public class MiraklClient {

    private final ProductClient products;
    private final OfferClient offers;
    private final OrderClient orders;
    private final MessageClient messages;
    private final CompetitionClient competition;

    public MiraklClient(ProductClient products, OfferClient offers, OrderClient orders,
                        MessageClient messages, CompetitionClient competition) {
        this.products = products;
        this.offers = offers;
        this.orders = orders;
        this.messages = messages;
        this.competition = competition;
    }

    public ProductClient products() {
        return products;
    }

    public OfferClient offers() {
        return offers;
    }

    public OrderClient orders() {
        return orders;
    }

    public MessageClient messages() {
        return messages;
    }

    public CompetitionClient competition() {
        return competition;
    }
}
