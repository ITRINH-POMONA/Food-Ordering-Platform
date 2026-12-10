package com.foodordering.payment.processing;

import com.foodordering.payment.domain.PaymentMethods;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Factory Method pattern / FR-14, FR-15, A-4. */
class PaymentProcessingTest {

    private final PaymentCreatorRegistry registry = new PaymentCreatorRegistry(
            List.of(new CardPaymentCreator(), new WalletPaymentCreator(), new CashPaymentCreator()));

    private static PaymentRequest request(String method, String amount, String token) {
        return new PaymentRequest("o1", new BigDecimal(amount), method, token);
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"CARD, CardProcessor", "WALLET, WalletProcessor", "CASH_ON_PICKUP, CashOnPickupProcessor",
            "card, CardProcessor"})
    @Tag("FR-14")
    @DisplayName("FR-14: each method's creator produces its own processor")
    void eachMethodHasItsProcessor(String method, String processor) {
        assertThat(registry.creatorFor(method).createProcessor().getClass().getSimpleName()).isEqualTo(processor);
    }

    @Test
    @Tag("FR-15")
    @DisplayName("FR-15: an unknown payment method is rejected")
    void unknownMethodRejected() {
        assertThatThrownBy(() -> registry.creatorFor("BITCOIN")).isInstanceOf(UnsupportedPaymentMethodException.class);
        assertThatThrownBy(() -> registry.creatorFor(null)).isInstanceOf(UnsupportedPaymentMethodException.class);
    }

    @Test
    @Tag("FR-14")
    @DisplayName("A-4: a card payment with token tok_fail is declined")
    void cardFailToken() {
        assertThat(registry.creatorFor(PaymentMethods.CARD).charge(request("CARD", "10.00", "tok_fail")).success())
                .isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"tok_visa", "tok_123", "anything"})
    @Tag("FR-14")
    @DisplayName("A-4: a card payment with any other token succeeds")
    void cardOtherTokens(String token) {
        assertThat(registry.creatorFor("CARD").charge(request("CARD", "10.00", token)).success()).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @DisplayName("A card payment without a token is declined")
    void cardNoToken(String token) {
        assertThat(registry.creatorFor("CARD").charge(request("CARD", "10.00", token)).success()).isFalse();
    }

    @ParameterizedTest(name = "wallet ${0} succeeds={1}")
    @CsvSource({"99.99, true", "100.00, true", "100.01, false", "150.00, false"})
    @Tag("FR-14")
    @DisplayName("A-4: a wallet payment fails for orders over $100")
    void walletLimit(String amount, boolean succeeds) {
        assertThat(registry.creatorFor("WALLET").charge(request("WALLET", amount, null)).success())
                .isEqualTo(succeeds);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "100.00", "200.00"})
    @Tag("FR-14")
    @DisplayName("A-4: cash on pickup is always accepted")
    void cashAlwaysAccepted(String amount) {
        assertThat(registry.creatorFor("CASH_ON_PICKUP").charge(request("CASH_ON_PICKUP", amount, null)).success())
                .isTrue();
    }

    @Test
    @Tag("FR-15")
    @Tag("NFR-7")
    @DisplayName("FR-15/NFR-7: a new method is added with a new creator and processor; existing classes are unchanged")
    void addingAMethodNeedsOnlyNewClasses() {
        class GiftCardProcessor implements PaymentProcessor {
            public PaymentResult charge(PaymentRequest r) {
                return PaymentResult.ok();
            }

            public PaymentResult refund(com.foodordering.payment.domain.Payment p) {
                return PaymentResult.ok();
            }
        }
        class GiftCardCreator extends PaymentCreator {
            public String method() {
                return "GIFT_CARD";
            }

            protected PaymentProcessor createProcessor() {
                return new GiftCardProcessor();
            }
        }
        PaymentCreatorRegistry extended = new PaymentCreatorRegistry(List.of(
                new CardPaymentCreator(), new WalletPaymentCreator(), new CashPaymentCreator(), new GiftCardCreator()));

        assertThat(extended.creatorFor("GIFT_CARD").charge(request("GIFT_CARD", "10.00", null)).success()).isTrue();
        assertThat(extended.creatorFor("CARD").charge(request("CARD", "10.00", "tok_fail")).success()).isFalse();
    }
}
