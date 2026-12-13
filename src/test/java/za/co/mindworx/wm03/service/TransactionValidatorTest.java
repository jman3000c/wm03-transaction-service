package za.co.mindworx.wm03.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import za.co.mindworx.wm03.repository.AccountRepository;
import za.co.mindworx.wm03.repository.ChannelRepository;
import za.co.mindworx.wm03.repository.LocationRepository;
import za.co.mindworx.wm03.repository.TransactionTypeRepository;
import za.co.mindworx.wm03.support.TestData;
import za.co.mindworx.wm03.web.dto.TransactionRequest;

/**
 * US-03 business checks, each returning 422 with its own code (WA0101 Q-06, Q-07).
 */
@ExtendWith(MockitoExtension.class)
class TransactionValidatorTest {

    private static final String[] TYPES = {"ATM Withdrawal", "Cash Deposit", "Debit Order", "EFT Payment",
        "International Payment", "Online Transfer", "POS Purchase", "Salary Deposit"};
    private static final String[] CHANNELS = {"ATM", "Branch", "Mobile App", "Online Banking", "POS Terminal"};
    private static final Map<String, Set<String>> AGREED = Map.of(
            "ATM Withdrawal", Set.of("ATM"),
            "Cash Deposit", Set.of("ATM", "Branch"),
            "Debit Order", Set.of("Online Banking"),
            "EFT Payment", Set.of("Branch", "Mobile App", "Online Banking"),
            "International Payment", Set.of("Branch", "Mobile App", "Online Banking"),
            "Online Transfer", Set.of("Mobile App", "Online Banking"),
            "POS Purchase", Set.of("POS Terminal"),
            "Salary Deposit", Set.of("Online Banking"));

    @Mock
    private AccountRepository accounts;
    @Mock
    private TransactionTypeRepository types;
    @Mock
    private ChannelRepository channels;
    @Mock
    private LocationRepository locations;

    private TransactionValidator validator;

    @BeforeEach
    void setUp() {
        validator = new TransactionValidator(accounts, types, channels, locations, TestData.fixedClock(), TestData.PROPERTIES);
        lenient().when(accounts.findByAccountNumber("4163100814")).thenReturn(Optional.of(TestData.account()));
        lenient().when(types.findByTypeNameIgnoreCase(anyString()))
                .thenAnswer(i -> Optional.of(TestData.type(1, canonical(TYPES, i.getArgument(0)))));
        lenient().when(channels.findByChannelNameIgnoreCase(anyString()))
                .thenAnswer(i -> Optional.of(TestData.channel(1, canonical(CHANNELS, i.getArgument(0)))));
        lenient().when(locations.findByCityIgnoreCase("Durban")).thenReturn(Optional.of(TestData.location(1, "Durban")));
    }

    private static String canonical(String[] names, String given) {
        return Stream.of(names).filter(n -> n.equalsIgnoreCase(given)).findFirst().orElse(given);
    }

    private static TransactionRequest request(String account, String type, String channel, LocalDateTime date) {
        return new TransactionRequest(account, type, channel, "Durban", date, new BigDecimal("100.00"));
    }

    private static TransactionRequest valid() {
        return request("4163100814", "EFT Payment", "Mobile App", TestData.now().minusHours(1));
    }

    private void assertCode(TransactionRequest request, ErrorCode code) {
        assertThatThrownBy(() -> validator.validate(request))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(e -> ((BusinessRuleException) e).getCode()).isEqualTo(code);
    }

    @Test
    void validRequestReturnsTheRowsItLookedUp() {
        ValidatedTransaction result = validator.validate(valid());

        assertThat(result.account().getAccountNumber()).isEqualTo("4163100814");
        assertThat(result.transactionType().getTypeName()).isEqualTo("EFT Payment");
        assertThat(result.channel().getChannelName()).isEqualTo("Mobile App");
        assertThat(result.location().getCity()).isEqualTo("Durban");
    }

    @Test
    void unknownAccountIsRefused() {
        when(accounts.findByAccountNumber("9999999999")).thenReturn(Optional.empty());

        assertCode(request("9999999999", "EFT Payment", "Mobile App", TestData.now()), ErrorCode.UNKNOWN_ACCOUNT);
    }

    @Test
    void inactiveAccountIsRefused() {
        when(accounts.findByAccountNumber("4199000001")).thenReturn(Optional.of(TestData.account(13, "4199000001", false)));

        assertCode(request("4199000001", "EFT Payment", "Mobile App", TestData.now()), ErrorCode.ACCOUNT_INACTIVE);
    }

    @Test
    void unknownTypeChannelAndCityHaveTheirOwnCodes() {
        when(types.findByTypeNameIgnoreCase("Crypto")).thenReturn(Optional.empty());
        assertCode(request("4163100814", "Crypto", "Branch", TestData.now()), ErrorCode.UNKNOWN_TRANSACTION_TYPE);

        when(channels.findByChannelNameIgnoreCase("Fax")).thenReturn(Optional.empty());
        assertCode(request("4163100814", "EFT Payment", "Fax", TestData.now()), ErrorCode.UNKNOWN_CHANNEL);

        when(locations.findByCityIgnoreCase("Gotham")).thenReturn(Optional.empty());
        assertCode(new TransactionRequest("4163100814", "EFT Payment", "Branch", "Gotham", TestData.now(), BigDecimal.TEN),
                ErrorCode.UNKNOWN_CITY);
    }

    static Stream<Arguments> everyTypeAndChannel() {
        Stream.Builder<Arguments> all = Stream.builder();
        for (String type : TYPES) {
            for (String channel : CHANNELS) {
                all.add(Arguments.of(type, channel, AGREED.get(type).contains(channel)));
            }
        }
        return all.build();
    }

    @ParameterizedTest(name = "{0} through {1} allowed {2}")
    @MethodSource("everyTypeAndChannel")
    @DisplayName("All 40 type and channel pairs follow the Q-07 allow-list")
    void typeAndChannelAllowList(String type, String channel, boolean allowed) {
        TransactionRequest request = request("4163100814", type, channel, TestData.now());
        if (allowed) {
            assertThat(validator.validate(request)).isNotNull();
        } else {
            assertCode(request, ErrorCode.INVALID_TYPE_CHANNEL);
        }
    }

    @Test
    @DisplayName("Names are matched without case, eft payment through mobile app is accepted")
    void namesIgnoreCase() {
        assertThat(validator.validate(request("4163100814", "eft payment", "mobile app", TestData.now()))).isNotNull();
    }

    @Test
    @DisplayName("A date up to 5 minutes ahead of the server clock is allowed")
    void dateWithinToleranceIsAllowed() {
        assertThat(validator.validate(request("4163100814", "EFT Payment", "Branch", TestData.now().plusMinutes(5)))).isNotNull();
    }

    @Test
    @DisplayName("A date more than 5 minutes ahead is refused with FUTURE_DATE")
    void dateBeyondToleranceIsRefused() {
        assertCode(request("4163100814", "EFT Payment", "Branch", TestData.now().plusMinutes(5).plusSeconds(1)), ErrorCode.FUTURE_DATE);
    }

    @Test
    @DisplayName("The account is checked first, so an inactive account wins over a bad pair")
    void accountIsCheckedBeforeThePair() {
        when(accounts.findByAccountNumber("4199000001")).thenReturn(Optional.of(TestData.account(13, "4199000001", false)));

        assertCode(request("4199000001", "ATM Withdrawal", "Online Banking", TestData.now()), ErrorCode.ACCOUNT_INACTIVE);
    }
}
