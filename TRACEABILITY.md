# Requirement traceability

Generated from the `@Tag` annotations on the JUnit 5 tests. Each row lists the tests that check a
requirement. Unit tests run with `mvn verify` (no broker, database or internet); the `acceptance-tests`
module runs against the whole system with `mvn -pl acceptance-tests -Pacceptance verify`.

Run the tests for one requirement with, for example: `mvn verify -Dgroups=FR-7`

| ID | Tests | Where |
|---|---|---|
| FR-1 | `MealDbAdapterTest.categoryResultsGetTheRequestedCategory`<br>`MenuControllerTest.importReturnsCount`<br>`MenuControllerTest.importNeedsQueryOrCategory`<br>`MenuServiceTest.importBySearchTermSavesPricedItems`<br>`MenuServiceTest.importByCategory`<br>`MenuServiceTest.reimportUpdatesInPlace`<br>`AcceptanceTest.at1Menu` | acceptance-tests<br>menu-service |
| FR-2 | `MealDbAdapterTest.mapsSearchResponseToMenuItems`<br>`MealDbAdapterTest.emptyResultGivesEmptyList`<br>`MealDbAdapterTest.missingFieldsAreHandled`<br>`MealDbAdapterTest.categoryResultsGetTheRequestedCategory`<br>`MealDbAdapterTest.internalModelHasNoExternalFieldNames` | menu-service |
| FR-3 | `PriceRuleTest.knownCategoryPrice`<br>`PriceRuleTest.defaultPrice`<br>`PriceRuleTest.twoDecimals`<br>`MenuServiceTest.importBySearchTermSavesPricedItems`<br>`AcceptanceTest.at1Menu` | acceptance-tests<br>menu-service |
| FR-4 | `MenuControllerTest.listWithFilters`<br>`MenuServiceTest.listSearchAndFilter`<br>`AcceptanceTest.at1Menu` | acceptance-tests<br>menu-service |
| FR-5 | `MealDbClientTest.serverErrorIsUnavailable`<br>`MealDbClientTest.connectionResetIsUnavailable`<br>`MealDbClientTest.timeoutIsUnavailable`<br>`MealDbClientTest.unreachableHostIsUnavailable`<br>`MenuControllerTest.importOutageIs503`<br>`MenuServiceTest.outageKeepsStoredMenu`<br>`AcceptanceTest.at10ExternalOutage` | acceptance-tests<br>menu-service |
| FR-6 | `OrderFacadeTest.placesOrder`<br>`ValidatorsTest.missingPaymentMethod` | order-service |
| FR-7 | `AcceptanceTest.at3InvalidOrders`<br>`OrderFacadeTest.invalidOrderSavesNothing`<br>`OrderControllerTest.invalidOrderIs400`<br>`ValidatorsTest.missingCustomer`<br>`ValidatorsTest.noItems`<br>`ValidatorsTest.quantityOutOfRange`<br>`ValidatorsTest.quantityBoundaries`<br>`ValidatorsTest.unknownItem`<br>`ValidatorsTest.unavailableItem`<br>`ValidatorsTest.orderLimit`<br>`ValidatorsTest.stopsAtFirstFailure`<br>`ValidatorsTest.quantityCheckedBeforeMenuLookup`<br>`ValidatorsTest.validOrderPasses`<br>`ValidationChainConfigTest.chainIsLinkedInOrder` | acceptance-tests<br>order-service |
| FR-8 | `AcceptanceTest.at7Discounts`<br>`OrderFacadeTest.discountApplied`<br>`DiscountTest.promoCode`<br>`DiscountTest.bulk`<br>`DiscountTest.bulkAcrossLines`<br>`DiscountTest.noStacking`<br>`DiscountTest.nothingQualifies` | acceptance-tests<br>order-service |
| FR-9 | `OrderPersistenceTest.roundTrip`<br>`OrderFacadeTest.priceSnapshot`<br>`OrderTest.itemSnapshot` | order-service |
| FR-10 | `AcceptanceTest.at2HappyPath`<br>`OrderFacadeTest.placesOrder`<br>`OrderFacadeTest.publishesOrderPlaced`<br>`OrderControllerTest.placeOrderReturnsPending`<br>`OrderEventListenerTest.paymentSucceeded`<br>`OrderTest.newOrderIsPendingPayment` | acceptance-tests<br>order-service |
| FR-11 | `AcceptanceTest.at2HappyPath`<br>`OrderPersistenceTest.roundTrip`<br>`OrderControllerTest.getOrderWithHistory`<br>`OrderControllerTest.listCustomerOrders`<br>`OrderEventListenerTest.happyPathHistory`<br>`OrderTest.refundRecordedOnce` | acceptance-tests<br>order-service |
| FR-12 | `AcceptanceTest.at6Cancellation`<br>`OrderControllerTest.cancelAccepted`<br>`OrderEventListenerTest.cancelConfirmed`<br>`CancelOrderCommandTest.cancelPaidOrder`<br>`CancelOrderCommandTest.cannotCancelOncePreparing`<br>`CancelOrderCommandTest.cannotCancelUnpaid` | acceptance-tests<br>order-service |
| FR-13 | `OrderControllerTest.cancelRefusedIs409`<br>`CancelOrderCommandTest.cannotCancelOncePreparing`<br>`OrderStateTest.allowedTransitionSucceeds`<br>`OrderStateTest.otherTransitionsAreRefused`<br>`OrderStateTest.finalStatesAcceptNothing`<br>`OrderStateTest.cancellingReadyOrderIsRefused` | order-service |
| FR-14 | `PaymentProcessingTest.eachMethodHasItsProcessor`<br>`PaymentProcessingTest.cardFailToken`<br>`PaymentProcessingTest.cardOtherTokens`<br>`PaymentProcessingTest.walletLimit`<br>`PaymentProcessingTest.cashAlwaysAccepted`<br>`PaymentEventListenerTest.orderPlaced`<br>`PaymentServiceTest.success`<br>`OrderFacadeTest.publishesOrderPlaced` | order-service<br>payment-service |
| FR-15 | `PaymentProcessingTest.unknownMethodRejected`<br>`PaymentProcessingTest.addingAMethodNeedsOnlyNewClasses`<br>`PaymentServiceTest.unknownMethodFails` | payment-service |
| FR-16 | `AcceptanceTest.at4PaymentFailure`<br>`PaymentServiceTest.failure`<br>`OrderEventListenerTest.paymentFailed`<br>`OrderStateTest.paymentFailureReason` | acceptance-tests<br>order-service<br>payment-service |
| FR-17 | `AcceptanceTest.at5KitchenRejection`<br>`PaymentEventListenerTest.refundsOnKitchenEvents`<br>`PaymentServiceTest.refund`<br>`PaymentServiceTest.refundIsIdempotent`<br>`PaymentServiceTest.noRefundForFailedOrMissing`<br>`OrderEventListenerTest.kitchenRejected`<br>`OrderTest.refundRecordedOnce` | acceptance-tests<br>order-service<br>payment-service |
| FR-18 | `AcceptanceTest.at9DuplicateDelivery`<br>`PaymentServiceTest.idempotentProcessing`<br>`OrderEventListenerTest.duplicatePaymentSucceeded` | acceptance-tests<br>order-service<br>payment-service |
| FR-19 | `AcceptanceTest.at2HappyPath`<br>`OrderEventListenerTest.paymentSucceeded`<br>`KitchenEventListenerTest.orderPaid`<br>`KitchenServiceTest.createsTicket`<br>`KitchenServiceTest.duplicateOrderPaid` | acceptance-tests<br>kitchen-service<br>order-service |
| FR-20 | `AcceptanceTest.at2HappyPath`<br>`TicketControllerTest.listByStatus`<br>`TicketControllerTest.endpointsRunCommands`<br>`TicketCommandTest.start`<br>`TicketCommandTest.ready`<br>`TicketTest.happyPath`<br>`TicketTest.illegalSteps`<br>`KitchenServiceTest.listActive` | acceptance-tests<br>kitchen-service |
| FR-21 | `AcceptanceTest.at5KitchenRejection`<br>`PaymentEventListenerTest.refundsOnKitchenEvents`<br>`OrderEventListenerTest.kitchenRejected`<br>`OrderStateTest.kitchenRejectionReason`<br>`TicketCommandTest.reject`<br>`TicketTest.reject`<br>`KitchenServiceTest.rejectsUnavailableItem`<br>`KitchenServiceTest.rejectsAtLimit`<br>`KitchenServiceTest.finishedTicketsFreeCapacity` | acceptance-tests<br>kitchen-service<br>order-service<br>payment-service |
| FR-22 | `AcceptanceTest.at6Cancellation`<br>`OrderEventListenerTest.cancelConfirmed`<br>`OrderEventListenerTest.cancelRefused`<br>`KitchenEventListenerTest.cancelRequested`<br>`TicketTest.cancel`<br>`KitchenServiceTest.cancelQueued`<br>`KitchenServiceTest.cancelRefusedWhenPreparing`<br>`KitchenServiceTest.cancelIgnoredWhenAlreadyFinal` | acceptance-tests<br>kitchen-service<br>order-service |
| FR-23 | `AcceptanceTest.at2HappyPath`<br>`OrderEventListenerTest.happyPathHistory`<br>`TicketCommandTest.start`<br>`TicketCommandTest.ready`<br>`TicketCommandTest.reject`<br>`TicketCommandTest.illegalCommandPublishesNothing` | acceptance-tests<br>kitchen-service<br>order-service |
| FR-24 | `RabbitConfigTest.bindings`<br>`PaymentEventListenerTest.handlesEveryBoundRoutingKey`<br>`RabbitConfigTest.bindings`<br>`OrderEventListenerTest.receiveDispatchesByRoutingKey`<br>`OrderEventListenerTest.handlesEveryBoundRoutingKey`<br>`RabbitConfigTest.bindings`<br>`KitchenEventListenerTest.handlesEveryBoundRoutingKey` | kitchen-service<br>order-service<br>payment-service |
| FR-25 | `HealthEndpointTest.healthEndpointReportsUp`<br>`AcceptanceTest.healthEndpoints`<br>`HealthEndpointTest.healthEndpointReportsUp`<br>`HealthEndpointTest.healthEndpointReportsUp`<br>`HealthEndpointTest.healthEndpointReportsUp` | acceptance-tests<br>kitchen-service<br>menu-service<br>order-service<br>payment-service |
| FR-26 | `AcceptanceTest.deadLetterQueue`<br>`RabbitConfigTest.deadLettering`<br>`RabbitConfigTest.deadLettering`<br>`OrderEventListenerTest.unknownOrderThrows`<br>`RabbitConfigTest.deadLettering` | acceptance-tests<br>kitchen-service<br>order-service<br>payment-service |
| NFR-1 | `ArchitectureRulesTest.noOtherServiceCode`<br>`ArchitectureRulesTest.noOtherServiceCode`<br>`ArchitectureRulesTest.noOtherServiceCode`<br>`ArchitectureRulesTest.noOtherServiceCode` | kitchen-service<br>menu-service<br>order-service<br>payment-service |
| NFR-2 | `ArchitectureRulesTest.ownDatabaseOnly`<br>`ArchitectureRulesTest.ownDatabaseOnly`<br>`ArchitectureRulesTest.ownDatabaseOnly`<br>`ArchitectureRulesTest.ownDatabaseOnly` | kitchen-service<br>menu-service<br>order-service<br>payment-service |
| NFR-3 | `AcceptanceTest.at8Resilience`<br>`RabbitConfigTest.queueIsDurable`<br>`RabbitConfigTest.queueIsDurable`<br>`RabbitConfigTest.queueIsDurable` | acceptance-tests<br>kitchen-service<br>order-service<br>payment-service |
| NFR-4 | `AcceptanceTest.at2HappyPath`<br>`OrderEventListenerTest.lateEventOnFinalOrder`<br>`OrderStateTest.everyOrderCanEndInReadyOrCancelled` | acceptance-tests<br>order-service |
| NFR-5 | `AcceptanceTest.at9DuplicateDelivery`<br>`PaymentServiceTest.idempotentProcessing`<br>`PaymentServiceTest.refundIsIdempotent`<br>`OrderEventListenerTest.duplicatePaymentSucceeded`<br>`OrderEventListenerTest.duplicateKitchenEvents`<br>`KitchenServiceTest.duplicateOrderPaid`<br>`KitchenServiceTest.cancelIgnoredWhenAlreadyFinal` | acceptance-tests<br>kitchen-service<br>order-service<br>payment-service |
| NFR-6 | `AcceptanceTest.correlationIdInLogs`<br>`OrderEventListenerTest.correlationIdInLogs` | acceptance-tests<br>order-service |
| NFR-7 | `PaymentProcessingTest.addingAMethodNeedsOnlyNewClasses`<br>`ValidatorsTest.newRuleIsJustANewClass`<br>`ValidationChainConfigTest.chainIsLinkedInOrder`<br>`DiscountTest.newRuleIsANewClass` | order-service<br>payment-service |
| NFR-8 | `AcceptanceTest.healthEndpoints` | acceptance-tests |
| NFR-9 | `MealDbAdapterTest.mapsSearchResponseToMenuItems` | menu-service |
| NFR-10 | `AcceptanceTest.placingIsFast`<br>`OrderFacadeTest.placingIsFast` | acceptance-tests<br>order-service |
| NFR-11 | `ArchitectureRulesTest.credentialsFromEnvironment`<br>`MenuControllerTest.importNeedsQueryOrCategory`<br>`ArchitectureRulesTest.credentialsFromEnvironment`<br>`ArchitectureRulesTest.credentialsFromEnvironment`<br>`OrderControllerTest.malformedJsonIs400`<br>`ArchitectureRulesTest.credentialsFromEnvironment`<br>`TicketControllerTest.badStatusIs400` | kitchen-service<br>menu-service<br>order-service<br>payment-service |
| AT-1 | `AcceptanceTest.at1Menu` | acceptance-tests |
| AT-2 | `AcceptanceTest.at2HappyPath` | acceptance-tests |
| AT-3 | `AcceptanceTest.at3InvalidOrders` | acceptance-tests |
| AT-4 | `AcceptanceTest.at4PaymentFailure` | acceptance-tests |
| AT-5 | `AcceptanceTest.at5KitchenRejection` | acceptance-tests |
| AT-6 | `AcceptanceTest.at6Cancellation` | acceptance-tests |
| AT-7 | `AcceptanceTest.at7Discounts` | acceptance-tests |
| AT-8 | `AcceptanceTest.at8Resilience` | acceptance-tests |
| AT-9 | `AcceptanceTest.at9DuplicateDelivery` | acceptance-tests |
| AT-10 | `AcceptanceTest.at10ExternalOutage` | acceptance-tests |

## Test descriptions

### FR-1
- `menu-service` MealDbAdapterTest.categoryResultsGetTheRequestedCategory: FR-1/FR-2: a category import fills in the category that filter.php leaves out
- `menu-service` MenuControllerTest.importReturnsCount: FR-1: POST /api/menu/import returns how many meals were imported
- `menu-service` MenuControllerTest.importNeedsQueryOrCategory: FR-1/NFR-11: an import without a search term or category is rejected with 400
- `menu-service` MenuServiceTest.importBySearchTermSavesPricedItems: FR-1/FR-3: importing by search term saves the meals as priced menu items
- `menu-service` MenuServiceTest.importByCategory: FR-1: importing by category asks the source for that category
- `menu-service` MenuServiceTest.reimportUpdatesInPlace: FR-1: re-importing a meal updates it in place and keeps its id and availability
- `acceptance-tests` AcceptanceTest.at1Menu: AT-1 (FR-1, FR-3, FR-4): imported meals appear with prices and can be searched and filtered

### FR-2
- `menu-service` MealDbAdapterTest.mapsSearchResponseToMenuItems: FR-2: a recorded search response maps to MenuItems with name, category, area and image
- `menu-service` MealDbAdapterTest.emptyResultGivesEmptyList: FR-2: an empty TheMealDB result ({"meals": null}) gives an empty list, not an error
- `menu-service` MealDbAdapterTest.missingFieldsAreHandled: FR-2: missing optional fields stay null and meals without id or name are skipped
- `menu-service` MealDbAdapterTest.categoryResultsGetTheRequestedCategory: FR-1/FR-2: a category import fills in the category that filter.php leaves out
- `menu-service` MealDbAdapterTest.internalModelHasNoExternalFieldNames: FR-2: no TheMealDB field name (idMeal, strMeal ...) appears in the internal MenuItem model

### FR-3
- `menu-service` PriceRuleTest.knownCategoryPrice: FR-3: a known category gets its own price, matched without regard to case
- `menu-service` PriceRuleTest.defaultPrice: FR-3 (A-3): any other category, or none, gets the default price
- `menu-service` PriceRuleTest.twoDecimals: FR-3 (A-3): prices are stored in USD with two decimals
- `menu-service` MenuServiceTest.importBySearchTermSavesPricedItems: FR-1/FR-3: importing by search term saves the meals as priced menu items
- `acceptance-tests` AcceptanceTest.at1Menu: AT-1 (FR-1, FR-3, FR-4): imported meals appear with prices and can be searched and filtered

### FR-4
- `menu-service` MenuControllerTest.listWithFilters: FR-4: GET /api/menu passes the category and name filters and returns items with prices
- `menu-service` MenuServiceTest.listSearchAndFilter: FR-4: the menu can be listed, searched by name and filtered by category
- `acceptance-tests` AcceptanceTest.at1Menu: AT-1 (FR-1, FR-3, FR-4): imported meals appear with prices and can be searched and filtered

### FR-5
- `menu-service` MealDbClientTest.serverErrorIsUnavailable: FR-5: a server error from TheMealDB becomes MealDbUnavailableException
- `menu-service` MealDbClientTest.connectionResetIsUnavailable: FR-5: a dropped connection becomes MealDbUnavailableException
- `menu-service` MealDbClientTest.timeoutIsUnavailable: FR-5: a slow TheMealDB times out and becomes MealDbUnavailableException
- `menu-service` MealDbClientTest.unreachableHostIsUnavailable: FR-5: an unreachable host becomes MealDbUnavailableException
- `menu-service` MenuControllerTest.importOutageIs503: FR-5: an import that can not reach TheMealDB returns 503 with a clear message
- `menu-service` MenuServiceTest.outageKeepsStoredMenu: FR-5: when TheMealDB is down, the import fails clearly and stored items are still served
- `acceptance-tests` AcceptanceTest.at10ExternalOutage: AT-10 (FR-5): with TheMealDB unreachable, the stored menu is still served and an import returns a clear error

### FR-6
- `order-service` OrderFacadeTest.placesOrder: FR-6/FR-10: a valid order with items, quantities and a payment method is saved as PENDING_PAYMENT
- `order-service` ValidatorsTest.missingPaymentMethod: FR-6: an order without a payment method is rejected

### FR-7
- `acceptance-tests` AcceptanceTest.at3InvalidOrders: AT-3 (FR-7): an empty order, a quantity of 0 or an unknown item is rejected with a reason, and nothing is saved
- `order-service` OrderFacadeTest.invalidOrderSavesNothing: FR-7: an invalid order is rejected with the reason and nothing is saved or published
- `order-service` OrderControllerTest.invalidOrderIs400: FR-7: an invalid order gets 400 with the reason
- `order-service` ValidatorsTest.missingCustomer: FR-7: an order without customer details is rejected
- `order-service` ValidatorsTest.noItems: FR-7: an order with no items is rejected
- `order-service` ValidatorsTest.quantityOutOfRange: FR-7: a quantity outside 1..10 is rejected
- `order-service` ValidatorsTest.quantityBoundaries: FR-7: quantities 1 and 10 (the boundaries) are accepted
- `order-service` ValidatorsTest.unknownItem: FR-7: an item that does not exist is rejected
- `order-service` ValidatorsTest.unavailableItem: FR-7: an item that is not available is rejected
- `order-service` ValidatorsTest.orderLimit: FR-7: an order over $200 is rejected; exactly $200 is accepted
- `order-service` ValidatorsTest.stopsAtFirstFailure: FR-7: the chain stops at the first failing rule and returns its reason
- `order-service` ValidatorsTest.quantityCheckedBeforeMenuLookup: FR-7: a quantity error is reported before the item is looked up in the menu
- `order-service` ValidatorsTest.validOrderPasses: FR-7: a valid order passes every link and its menu items are resolved for pricing
- `order-service` ValidationChainConfigTest.chainIsLinkedInOrder: FR-7/NFR-7: validator beans are linked automatically in the order Customer, Payment, Items, Availability, Limit

### FR-8
- `acceptance-tests` AcceptanceTest.at7Discounts: AT-7 (FR-8): WELCOME10 takes 10% off, five or more items 5% off, and they do not stack
- `order-service` OrderFacadeTest.discountApplied: FR-8: the order total has the best discount applied
- `order-service` DiscountTest.promoCode: FR-8: WELCOME10 takes 10% off
- `order-service` DiscountTest.bulk: FR-8: five or more items take 5% off; four items do not
- `order-service` DiscountTest.bulkAcrossLines: FR-8: five items counted across several lines qualify for the bulk discount
- `order-service` DiscountTest.noStacking: FR-8: when both qualify, only the larger (10%) applies; they do not stack
- `order-service` DiscountTest.nothingQualifies: FR-8: no discount applies when nothing qualifies, including an unknown promo code

### FR-9
- `order-service` OrderPersistenceTest.roundTrip: FR-9/FR-11: items (with price snapshot), status and history are stored and read back
- `order-service` OrderFacadeTest.priceSnapshot: FR-9: a later menu price change does not alter an existing order
- `order-service` OrderTest.itemSnapshot: FR-9: each order item keeps the name and unit price it had when ordered

### FR-10
- `acceptance-tests` AcceptanceTest.at2HappyPath: AT-2 (FR-10, FR-11, FR-19, FR-20, FR-23): PENDING_PAYMENT -> PAID -> PREPARING -> READY, all in the history
- `order-service` OrderFacadeTest.placesOrder: FR-6/FR-10: a valid order with items, quantities and a payment method is saved as PENDING_PAYMENT
- `order-service` OrderFacadeTest.publishesOrderPlaced: FR-10/FR-14: placing an order publishes order.placed with the total, method and card token
- `order-service` OrderControllerTest.placeOrderReturnsPending: FR-10: POST /api/orders returns 201 with the order id and status PENDING_PAYMENT
- `order-service` OrderEventListenerTest.paymentSucceeded: FR-19: payment.succeeded makes the order PAID and publishes order.paid carrying the items
- `order-service` OrderTest.newOrderIsPendingPayment: FR-10: a new order starts as PENDING_PAYMENT with one history entry

### FR-11
- `acceptance-tests` AcceptanceTest.at2HappyPath: AT-2 (FR-10, FR-11, FR-19, FR-20, FR-23): PENDING_PAYMENT -> PAID -> PREPARING -> READY, all in the history
- `order-service` OrderPersistenceTest.roundTrip: FR-9/FR-11: items (with price snapshot), status and history are stored and read back
- `order-service` OrderControllerTest.getOrderWithHistory: FR-11: GET /api/orders/{id} shows the current status and the status history
- `order-service` OrderControllerTest.listCustomerOrders: FR-11: GET /api/orders?customerId= lists that customer's orders
- `order-service` OrderEventListenerTest.happyPathHistory: FR-23/FR-11: kitchen events move the order to PREPARING then READY, all in the history
- `order-service` OrderTest.refundRecordedOnce: FR-11/FR-17: a refund is recorded once in the status history; a duplicate is ignored

### FR-12
- `acceptance-tests` AcceptanceTest.at6Cancellation: AT-6 (FR-12, FR-22): cancelling before preparation is refunded; after preparation starts it is refused
- `order-service` OrderControllerTest.cancelAccepted: FR-12: POST /api/orders/{id}/cancel on a paid order returns 202 CANCEL_REQUESTED
- `order-service` OrderEventListenerTest.cancelConfirmed: FR-12/FR-22: a confirmed cancellation ends CANCELLED with a refund
- `order-service` CancelOrderCommandTest.cancelPaidOrder: FR-12: cancelling a PAID order moves it to CANCEL_REQUESTED and asks the kitchen
- `order-service` CancelOrderCommandTest.cannotCancelOncePreparing: FR-12/FR-13: an order already PREPARING can not be cancelled, and nothing is published
- `order-service` CancelOrderCommandTest.cannotCancelUnpaid: FR-12: an order still PENDING_PAYMENT is not a paid order and can not be cancelled

### FR-13
- `order-service` OrderControllerTest.cancelRefusedIs409: FR-13: cancelling in a state that does not allow it returns 409
- `order-service` CancelOrderCommandTest.cannotCancelOncePreparing: FR-12/FR-13: an order already PREPARING can not be cancelled, and nothing is published
- `order-service` OrderStateTest.allowedTransitionSucceeds: FR-13: every allowed lifecycle transition succeeds and is recorded in the history
- `order-service` OrderStateTest.otherTransitionsAreRefused: FR-13: every transition not in the lifecycle table is refused and changes nothing
- `order-service` OrderStateTest.finalStatesAcceptNothing: FR-13: the two final states, READY and CANCELLED, accept no change at all
- `order-service` OrderStateTest.cancellingReadyOrderIsRefused: FR-13: cancelling a READY order is refused (the example in the requirement)

### FR-14
- `payment-service` PaymentProcessingTest.eachMethodHasItsProcessor: FR-14: each method's creator produces its own processor
- `payment-service` PaymentProcessingTest.cardFailToken: A-4: a card payment with token tok_fail is declined
- `payment-service` PaymentProcessingTest.cardOtherTokens: A-4: a card payment with any other token succeeds
- `payment-service` PaymentProcessingTest.walletLimit: A-4: a wallet payment fails for orders over $100
- `payment-service` PaymentProcessingTest.cashAlwaysAccepted: A-4: cash on pickup is always accepted
- `payment-service` PaymentEventListenerTest.orderPlaced: FR-14: order.placed is processed as a payment
- `payment-service` PaymentServiceTest.success: FR-14: a successful charge is saved as SUCCEEDED and publishes payment.succeeded
- `order-service` OrderFacadeTest.publishesOrderPlaced: FR-10/FR-14: placing an order publishes order.placed with the total, method and card token

### FR-15
- `payment-service` PaymentProcessingTest.unknownMethodRejected: FR-15: an unknown payment method is rejected
- `payment-service` PaymentProcessingTest.addingAMethodNeedsOnlyNewClasses: FR-15/NFR-7: a new method is added with a new creator and processor; existing classes are unchanged
- `payment-service` PaymentServiceTest.unknownMethodFails: FR-15: an unknown method fails the payment instead of crashing the consumer

### FR-16
- `acceptance-tests` AcceptanceTest.at4PaymentFailure: AT-4 (FR-16): a tok_fail card payment ends CANCELLED with PAYMENT_FAILED and never reaches the kitchen
- `payment-service` PaymentServiceTest.failure: FR-16: a declined charge is saved as FAILED and publishes payment.failed
- `order-service` OrderEventListenerTest.paymentFailed: FR-16: payment.failed cancels the order with PAYMENT_FAILED and the kitchen is never told
- `order-service` OrderStateTest.paymentFailureReason: FR-16: a failed payment cancels the order with reason PAYMENT_FAILED

### FR-17
- `acceptance-tests` AcceptanceTest.at5KitchenRejection: AT-5 (FR-17, FR-21): a kitchen rejection ends CANCELLED and the payment is refunded
- `payment-service` PaymentEventListenerTest.refundsOnKitchenEvents: FR-17/FR-21: kitchen.rejected and kitchen.cancel_confirmed both trigger a refund
- `payment-service` PaymentServiceTest.refund: FR-17: refunding a paid order marks it REFUNDED and publishes payment.refunded
- `payment-service` PaymentServiceTest.refundIsIdempotent: FR-17/NFR-5: a second refund message for the same order does nothing
- `payment-service` PaymentServiceTest.noRefundForFailedOrMissing: FR-17: a failed payment is never refunded, and an order with no payment is ignored
- `order-service` OrderEventListenerTest.kitchenRejected: FR-21/FR-17: kitchen.rejected cancels a paid order; the later payment.refunded is recorded
- `order-service` OrderTest.refundRecordedOnce: FR-11/FR-17: a refund is recorded once in the status history; a duplicate is ignored

### FR-18
- `acceptance-tests` AcceptanceTest.at9DuplicateDelivery: AT-9 (FR-18, NFR-5): the same order.placed sent twice results in one payment
- `payment-service` PaymentServiceTest.idempotentProcessing: FR-18/NFR-5: the same order.placed delivered twice charges the customer only once
- `order-service` OrderEventListenerTest.duplicatePaymentSucceeded: NFR-5: a duplicate payment.succeeded is ignored, so order.paid is published only once

### FR-19
- `acceptance-tests` AcceptanceTest.at2HappyPath: AT-2 (FR-10, FR-11, FR-19, FR-20, FR-23): PENDING_PAYMENT -> PAID -> PREPARING -> READY, all in the history
- `order-service` OrderEventListenerTest.paymentSucceeded: FR-19: payment.succeeded makes the order PAID and publishes order.paid carrying the items
- `kitchen-service` KitchenEventListenerTest.orderPaid: FR-19: order.paid creates a ticket
- `kitchen-service` KitchenServiceTest.createsTicket: FR-19: a paid order gets a QUEUED ticket with its items
- `kitchen-service` KitchenServiceTest.duplicateOrderPaid: NFR-5: a duplicate order.paid creates no second ticket

### FR-20
- `acceptance-tests` AcceptanceTest.at2HappyPath: AT-2 (FR-10, FR-11, FR-19, FR-20, FR-23): PENDING_PAYMENT -> PAID -> PREPARING -> READY, all in the history
- `kitchen-service` TicketControllerTest.listByStatus: FR-20: GET /api/tickets?status=QUEUED lists tickets with that status
- `kitchen-service` TicketControllerTest.endpointsRunCommands: Command pattern / FR-20: start, ready and reject each run their own command through KitchenService
- `kitchen-service` TicketCommandTest.start: FR-20/FR-23: StartPreparingCommand starts the ticket and publishes kitchen.preparing
- `kitchen-service` TicketCommandTest.ready: FR-20/FR-23: MarkReadyCommand finishes the ticket and publishes kitchen.ready
- `kitchen-service` TicketTest.happyPath: FR-20: a ticket goes QUEUED -> PREPARING -> READY
- `kitchen-service` TicketTest.illegalSteps: FR-20: a ticket can not be marked ready before preparing, or started twice
- `kitchen-service` KitchenServiceTest.listActive: FR-20: without a status filter, only active (QUEUED and PREPARING) tickets are listed

### FR-21
- `acceptance-tests` AcceptanceTest.at5KitchenRejection: AT-5 (FR-17, FR-21): a kitchen rejection ends CANCELLED and the payment is refunded
- `payment-service` PaymentEventListenerTest.refundsOnKitchenEvents: FR-17/FR-21: kitchen.rejected and kitchen.cancel_confirmed both trigger a refund
- `order-service` OrderEventListenerTest.kitchenRejected: FR-21/FR-17: kitchen.rejected cancels a paid order; the later payment.refunded is recorded
- `order-service` OrderStateTest.kitchenRejectionReason: FR-21: a kitchen rejection cancels the order with reason KITCHEN_REJECTED
- `kitchen-service` TicketCommandTest.reject: FR-21/FR-23: RejectTicketCommand rejects with the reason and publishes kitchen.rejected
- `kitchen-service` TicketTest.reject: FR-21: only a queued ticket can be rejected, and the reason is kept
- `kitchen-service` KitchenServiceTest.rejectsUnavailableItem: FR-21: an order with an item the kitchen marked unavailable is rejected
- `kitchen-service` KitchenServiceTest.rejectsAtLimit: FR-21: when active tickets are at the limit, the next paid order is rejected
- `kitchen-service` KitchenServiceTest.finishedTicketsFreeCapacity: FR-21: READY tickets no longer count toward the limit

### FR-22
- `acceptance-tests` AcceptanceTest.at6Cancellation: AT-6 (FR-12, FR-22): cancelling before preparation is refunded; after preparation starts it is refused
- `order-service` OrderEventListenerTest.cancelConfirmed: FR-12/FR-22: a confirmed cancellation ends CANCELLED with a refund
- `order-service` OrderEventListenerTest.cancelRefused: FR-22: a refused cancellation returns the order to the kitchen's status and it continues
- `kitchen-service` KitchenEventListenerTest.cancelRequested: FR-22: order.cancel_requested is handled as a cancel request
- `kitchen-service` TicketTest.cancel: FR-22: only a queued ticket can be cancelled
- `kitchen-service` KitchenServiceTest.cancelQueued: FR-22: a cancel request for a QUEUED ticket is confirmed
- `kitchen-service` KitchenServiceTest.cancelRefusedWhenPreparing: FR-22: a cancel request after preparation started is refused and carries the ticket status
- `kitchen-service` KitchenServiceTest.cancelIgnoredWhenAlreadyFinal: FR-22/NFR-5: a cancel request for a rejected or already cancelled ticket does nothing

### FR-23
- `acceptance-tests` AcceptanceTest.at2HappyPath: AT-2 (FR-10, FR-11, FR-19, FR-20, FR-23): PENDING_PAYMENT -> PAID -> PREPARING -> READY, all in the history
- `order-service` OrderEventListenerTest.happyPathHistory: FR-23/FR-11: kitchen events move the order to PREPARING then READY, all in the history
- `kitchen-service` TicketCommandTest.start: FR-20/FR-23: StartPreparingCommand starts the ticket and publishes kitchen.preparing
- `kitchen-service` TicketCommandTest.ready: FR-20/FR-23: MarkReadyCommand finishes the ticket and publishes kitchen.ready
- `kitchen-service` TicketCommandTest.reject: FR-21/FR-23: RejectTicketCommand rejects with the reason and publishes kitchen.rejected
- `kitchen-service` TicketCommandTest.illegalCommandPublishesNothing: FR-23: a command that is not allowed changes nothing and publishes nothing

### FR-24
- `payment-service` RabbitConfigTest.bindings: FR-24: the Payment Service receives state changes only as events bound from food.events
- `payment-service` PaymentEventListenerTest.handlesEveryBoundRoutingKey: FR-24: the Payment Service handles exactly the routing keys its queue is bound to
- `order-service` OrderEventListenerTest.receiveDispatchesByRoutingKey: FR-24: a JSON message from RabbitMQ is dispatched by its routing key
- `order-service` OrderEventListenerTest.handlesEveryBoundRoutingKey: FR-24: the Order Service handles exactly the routing keys its queue is bound to
- `kitchen-service` KitchenEventListenerTest.handlesEveryBoundRoutingKey: FR-24: the Kitchen Service handles exactly the routing keys its queue is bound to

### FR-25
- `menu-service` HealthEndpointTest.healthEndpointReportsUp: FR-25: Menu Service exposes a health endpoint that reports UP
- `acceptance-tests` AcceptanceTest.healthEndpoints: FR-25/NFR-8: after one docker compose up, every service's health endpoint reports UP

### FR-26
- `acceptance-tests` AcceptanceTest.deadLetterQueue: FR-26: a message that can not be processed ends in the food.dead-letter queue
- `payment-service` RabbitConfigTest.deadLettering: FR-26: the Payment Service queue dead-letters failed messages to food.dlx -> food.dead-letter
- `order-service` OrderEventListenerTest.unknownOrderThrows: FR-26: an event for an unknown order throws, so the broker retries and then dead-letters it

### NFR-1
- `menu-service` ArchitectureRulesTest.noOtherServiceCode: NFR-1: Menu Service code imports no other service's code, only the shared contracts

### NFR-2
- `menu-service` ArchitectureRulesTest.ownDatabaseOnly: NFR-2: Menu Service connects only to its own database (menu_db)

### NFR-3
- `acceptance-tests` AcceptanceTest.at8Resilience: AT-8 (NFR-3): with the Kitchen Service stopped, orders are accepted and paid, and the ticket appears after restart
- `payment-service` RabbitConfigTest.queueIsDurable: NFR-3: the Payment Service queue is durable, so messages wait while the service is down

### NFR-4
- `acceptance-tests` AcceptanceTest.at2HappyPath: AT-2 (FR-10, FR-11, FR-19, FR-20, FR-23): PENDING_PAYMENT -> PAID -> PREPARING -> READY, all in the history
- `order-service` OrderEventListenerTest.lateEventOnFinalOrder: NFR-4: a late event that reaches a final order is ignored and the order stays final
- `order-service` OrderStateTest.everyOrderCanEndInReadyOrCancelled: NFR-4: every state can reach READY or CANCELLED, and only those two are final

### NFR-5
- `acceptance-tests` AcceptanceTest.at9DuplicateDelivery: AT-9 (FR-18, NFR-5): the same order.placed sent twice results in one payment
- `payment-service` PaymentServiceTest.idempotentProcessing: FR-18/NFR-5: the same order.placed delivered twice charges the customer only once
- `payment-service` PaymentServiceTest.refundIsIdempotent: FR-17/NFR-5: a second refund message for the same order does nothing
- `order-service` OrderEventListenerTest.duplicatePaymentSucceeded: NFR-5: a duplicate payment.succeeded is ignored, so order.paid is published only once
- `order-service` OrderEventListenerTest.duplicateKitchenEvents: NFR-5: duplicate kitchen and refund events change nothing the second time
- `kitchen-service` KitchenServiceTest.duplicateOrderPaid: NFR-5: a duplicate order.paid creates no second ticket
- `kitchen-service` KitchenServiceTest.cancelIgnoredWhenAlreadyFinal: FR-22/NFR-5: a cancel request for a rejected or already cancelled ticket does nothing

### NFR-6
- `acceptance-tests` AcceptanceTest.correlationIdInLogs: NFR-6: the order id appears as the correlation id in the log lines of every service that handled it
- `order-service` OrderEventListenerTest.correlationIdInLogs: NFR-6: while an event is handled, the order id is in the logging context

### NFR-7
- `payment-service` PaymentProcessingTest.addingAMethodNeedsOnlyNewClasses: FR-15/NFR-7: a new method is added with a new creator and processor; existing classes are unchanged
- `order-service` ValidatorsTest.newRuleIsJustANewClass: NFR-7: a new rule is added by linking a new class, with no change to existing validators
- `order-service` ValidationChainConfigTest.chainIsLinkedInOrder: FR-7/NFR-7: validator beans are linked automatically in the order Customer, Payment, Items, Availability, Limit
- `order-service` DiscountTest.newRuleIsANewClass: NFR-7: a new discount rule is a new class handed to the selector; no existing class changes

### NFR-8
- `acceptance-tests` AcceptanceTest.healthEndpoints: FR-25/NFR-8: after one docker compose up, every service's health endpoint reports UP

### NFR-9
- `menu-service` MealDbAdapterTest.mapsSearchResponseToMenuItems: FR-2: a recorded search response maps to MenuItems with name, category, area and image

### NFR-10
- `acceptance-tests` AcceptanceTest.placingIsFast: NFR-10: placing an order returns within 500 ms
- `order-service` OrderFacadeTest.placingIsFast: NFR-10: placing an order (excluding external calls) returns well within 500 ms

### NFR-11
- `menu-service` ArchitectureRulesTest.credentialsFromEnvironment: NFR-11: Menu Service credentials come from environment variables with no default in the code
- `menu-service` MenuControllerTest.importNeedsQueryOrCategory: FR-1/NFR-11: an import without a search term or category is rejected with 400
- `order-service` OrderControllerTest.malformedJsonIs400: NFR-11: malformed JSON is rejected with 400
- `kitchen-service` TicketControllerTest.badStatusIs400: NFR-11: an invalid status filter is rejected with 400

### AT-1
- `acceptance-tests` AcceptanceTest.at1Menu: AT-1 (FR-1, FR-3, FR-4): imported meals appear with prices and can be searched and filtered

### AT-2
- `acceptance-tests` AcceptanceTest.at2HappyPath: AT-2 (FR-10, FR-11, FR-19, FR-20, FR-23): PENDING_PAYMENT -> PAID -> PREPARING -> READY, all in the history

### AT-3
- `acceptance-tests` AcceptanceTest.at3InvalidOrders: AT-3 (FR-7): an empty order, a quantity of 0 or an unknown item is rejected with a reason, and nothing is saved

### AT-4
- `acceptance-tests` AcceptanceTest.at4PaymentFailure: AT-4 (FR-16): a tok_fail card payment ends CANCELLED with PAYMENT_FAILED and never reaches the kitchen

### AT-5
- `acceptance-tests` AcceptanceTest.at5KitchenRejection: AT-5 (FR-17, FR-21): a kitchen rejection ends CANCELLED and the payment is refunded

### AT-6
- `acceptance-tests` AcceptanceTest.at6Cancellation: AT-6 (FR-12, FR-22): cancelling before preparation is refunded; after preparation starts it is refused

### AT-7
- `acceptance-tests` AcceptanceTest.at7Discounts: AT-7 (FR-8): WELCOME10 takes 10% off, five or more items 5% off, and they do not stack

### AT-8
- `acceptance-tests` AcceptanceTest.at8Resilience: AT-8 (NFR-3): with the Kitchen Service stopped, orders are accepted and paid, and the ticket appears after restart

### AT-9
- `acceptance-tests` AcceptanceTest.at9DuplicateDelivery: AT-9 (FR-18, NFR-5): the same order.placed sent twice results in one payment

### AT-10
- `acceptance-tests` AcceptanceTest.at10ExternalOutage: AT-10 (FR-5): with TheMealDB unreachable, the stored menu is still served and an import returns a clear error

