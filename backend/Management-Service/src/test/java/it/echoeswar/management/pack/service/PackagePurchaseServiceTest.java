package it.echoeswar.management.pack.service;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.catalog.entity.School;
import it.echoeswar.management.catalog.entity.Tier;
import it.echoeswar.management.catalog.enumerated.TierCode;
import it.echoeswar.management.catalog.repository.CardRepository;
import it.echoeswar.management.collection.service.UserCardService;
import it.echoeswar.management.common.exception.ResourceConflictException;
import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.credit.entity.CreditTransaction;
import it.echoeswar.management.credit.entity.CreditWallet;
import it.echoeswar.management.credit.repository.CreditTransactionRepository;
import it.echoeswar.management.credit.repository.CreditWalletRepository;
import it.echoeswar.management.pack.entity.GamePackage;
import it.echoeswar.management.pack.entity.PackageOpening;
import it.echoeswar.management.pack.entity.PackagePullRule;
import it.echoeswar.management.pack.entity.PackagePurchase;
import it.echoeswar.management.pack.entity.PackageVersion;
import it.echoeswar.management.pack.exception.InsufficientCreditsException;
import it.echoeswar.management.pack.payload.response.PackageLegendaryProgressResponse;
import it.echoeswar.management.pack.payload.response.PackageOpeningResponse;
import it.echoeswar.management.pack.payload.response.PackagePurchaseResponse;
import it.echoeswar.management.pack.payload.response.UnopenedPackagePurchaseResponse;
import it.echoeswar.management.pack.repository.PackageOpeningRepository;
import it.echoeswar.management.pack.repository.PackagePullRuleRepository;
import it.echoeswar.management.pack.repository.PackagePurchaseRepository;
import it.echoeswar.management.pack.repository.PackageVersionRepository;
import it.echoeswar.management.pack.utils.ValidatePackUtils;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PackagePurchaseServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock private PackageVersionRepository packageVersionRepository;
    @Mock private PackagePullRuleRepository packagePullRuleRepository;
    @Mock private CreditWalletRepository creditWalletRepository;
    @Mock private CreditTransactionRepository creditTransactionRepository;
    @Mock private PackagePurchaseRepository packagePurchaseRepository;
    @Mock private PackageOpeningRepository packageOpeningRepository;
    @Mock private CardRepository cardRepository;
    @Mock private UserCardService userCardService;
    @Mock private UserRepository userRepository;

    private PackagePurchaseService service;
    private ValidatePackUtils validatePackUtils;

    @BeforeEach
    void setUp() {
        validatePackUtils = new ValidatePackUtils();
        service = new PackagePurchaseService(
                packageVersionRepository,
                packagePullRuleRepository,
                creditWalletRepository,
                creditTransactionRepository,
                packagePurchaseRepository,
                packageOpeningRepository,
                cardRepository,
                userCardService,
                userRepository,
                validatePackUtils
        );
    }

    @Test
    void purchasePackageRejectsUnavailablePackage() {
        when(packageVersionRepository.findAvailableByGamePackageId(42L)).thenReturn(List.of());

        assertThrows(ResourceNotFoundException.class,
                () -> service.purchasePackage(USER_ID, 42L));

        verifyNoInteractions(creditWalletRepository);
    }

    @Test
    void purchasePackageRejectsInsufficientCredits() {
        PackageVersion version = availableVersion(100L);
        when(packageVersionRepository.findAvailableByGamePackageId(42L)).thenReturn(List.of(version));
        when(packagePullRuleRepository.findByPackageVersionId(7L)).thenReturn(Optional.of(validRule(version)));
        when(creditWalletRepository.findByUserIdForUpdate(USER_ID))
                .thenReturn(Optional.of(CreditWallet.builder().id(3L).balance(99L).build()));

        assertThrows(InsufficientCreditsException.class,
                () -> service.purchasePackage(USER_ID, 42L));

        verify(creditTransactionRepository, never()).saveAndFlush(any());
        verify(packagePurchaseRepository, never()).saveAndFlush(any());
    }

    @Test
    void purchasePackageDebitsWalletAndReturnsConfirmation() {
        PackageVersion version = availableVersion(100L);
        CreditWallet wallet = CreditWallet.builder().id(3L).balance(250L).build();
        CreditTransaction transaction = CreditTransaction.builder().id(11L).wallet(wallet).amount(-100L).build();
        PackagePurchase purchase = PackagePurchase.builder()
                .id(21L)
                .packageVersion(version)
                .creditTransaction(transaction)
                .pricePaidCredits(100L)
                .purchasedAt(LocalDateTime.of(2026, 12, 3, 13, 0))
                .build();

        when(packageVersionRepository.findAvailableByGamePackageId(42L)).thenReturn(List.of(version));
        when(packagePullRuleRepository.findByPackageVersionId(7L)).thenReturn(Optional.of(validRule(version)));
        when(creditWalletRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(wallet));
        when(creditTransactionRepository.saveAndFlush(any(CreditTransaction.class)))
                .thenReturn(transaction);
        when(packagePurchaseRepository.saveAndFlush(any(PackagePurchase.class))).thenReturn(purchase);

        PackagePurchaseResponse response = service.purchasePackage(USER_ID, 42L);

        assertEquals(150L, wallet.getBalance());
        assertEquals(21L, response.purchaseId());
        assertEquals(42L, response.packageId());
        assertEquals(7L, response.packageVersionId());
        assertEquals(100L, response.pricePaidCredits());
        assertEquals(150L, response.remainingBalance());
        assertEquals(11L, response.creditTransactionId());
        assertEquals(false, response.opened());

        ArgumentCaptor<CreditTransaction> transactionCaptor = ArgumentCaptor.forClass(CreditTransaction.class);
        verify(creditTransactionRepository).saveAndFlush(transactionCaptor.capture());
        assertEquals(-100L, transactionCaptor.getValue().getAmount());
    }

    @Test
    void purchasePackageRejectsInvalidPullRule() {
        PackageVersion version = availableVersion(100L);
        PackagePullRule invalidRule = PackagePullRule.builder()
                .packageVersion(version)
                .cardsPerPackage(3)
                .guaranteedCommonCards(3)
                .guaranteedRareCards(0)
                .cycleLength(10)
                .randomCommonThreshold(20)
                .randomRareThreshold(50)
                .build();
        when(packageVersionRepository.findAvailableByGamePackageId(42L)).thenReturn(List.of(version));
        when(packagePullRuleRepository.findByPackageVersionId(7L)).thenReturn(Optional.of(invalidRule));

        assertThrows(ResourceConflictException.class,
                () -> service.purchasePackage(USER_ID, 42L));

        verifyNoInteractions(creditWalletRepository);
    }

    @Test
    void getUnopenedPurchasesMapsResults() {
        PackagePurchase purchase = packagePurchase();
        when(packagePurchaseRepository.findUnopenedByUserId(USER_ID)).thenReturn(List.of(purchase));

        List<UnopenedPackagePurchaseResponse> response = service.getUnopenedPurchases(USER_ID);

        assertEquals(1, response.size());
        assertEquals(21L, response.getFirst().purchaseId());
        assertEquals(42L, response.getFirst().gamePackage().id());
        assertEquals(100L, response.getFirst().pricePaidCredits());
    }

    @Test
    void getLegendaryGuaranteeProgressCalculatesNextGuaranteedOpening() {
        PackagePurchase purchase = packagePurchase();
        PackagePullRule rule = validRule(purchase.getPackageVersion());
        when(packagePurchaseRepository.findUnopenedByIdAndUserId(21L, USER_ID))
                .thenReturn(Optional.of(purchase));
        when(packagePullRuleRepository.findByPackageVersionId(7L)).thenReturn(Optional.of(rule));
        when(packageOpeningRepository.countByUserId(USER_ID)).thenReturn(19L);

        PackageLegendaryProgressResponse response =
                service.getLegendaryGuaranteeProgress(USER_ID, 21L);

        assertEquals(21L, response.packagePurchaseId());
        assertEquals(10, response.cycleLength());
        assertEquals(19L, response.completedOpenings());
        assertEquals(9, response.completedOpeningsInCurrentCycle());
        assertEquals(1, response.openingsUntilGuaranteedLegendary());
        assertEquals(20L, response.guaranteedOpeningNumber());
        assertTrue(response.legendaryGuaranteedIfOpenedNext());
    }

    @Test
    void openPackageRejectsAlreadyOpenedPurchase() {
        PackagePurchase purchase = packagePurchase();
        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(User.builder().id(USER_ID).build()));
        when(packagePurchaseRepository.findByIdAndUserIdForUpdate(21L, USER_ID))
                .thenReturn(Optional.of(purchase));
        when(packageOpeningRepository.existsByPackagePurchaseId(21L)).thenReturn(true);

        assertThrows(ResourceConflictException.class,
                () -> service.openPackage(USER_ID, 21L));

        verifyNoInteractions(cardRepository, userCardService);
    }

    @Test
    void openPackageGuaranteesOnlyOneVariableLegendaryAtEndOfCycle() {
        PackagePurchase purchase = packagePurchase();
        PackagePullRule rule = PackagePullRule.builder()
                .packageVersion(purchase.getPackageVersion())
                .cardsPerPackage(5)
                .guaranteedCommonCards(0)
                .guaranteedRareCards(0)
                .cycleLength(10)
                .randomCommonThreshold(100)
                .randomRareThreshold(100)
                .build();
        Faction faction = Faction.builder().build();
        School school = School.builder().build();
        Card common = Card.builder()
                .id(1L)
                .faction(faction)
                .school(school)
                .tier(Tier.builder().code(TierCode.COMMON).build())
                .build();
        Card legendary = Card.builder()
                .id(2L)
                .faction(faction)
                .school(school)
                .tier(Tier.builder().code(TierCode.LEGENDARY).build())
                .build();

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(User.builder().id(USER_ID).build()));
        when(packagePurchaseRepository.findByIdAndUserIdForUpdate(21L, USER_ID))
                .thenReturn(Optional.of(purchase));
        when(packagePullRuleRepository.findByPackageVersionId(7L)).thenReturn(Optional.of(rule));
        when(packageOpeningRepository.countByUserId(USER_ID)).thenReturn(9L);
        when(cardRepository.findActiveByTierCode(TierCode.COMMON)).thenReturn(List.of(common));
        when(cardRepository.findActiveByTierCode(TierCode.LEGENDARY)).thenReturn(List.of(legendary));
        when(packageOpeningRepository.saveAndFlush(any(PackageOpening.class))).thenAnswer(invocation -> {
            PackageOpening opening = invocation.getArgument(0);
            opening.setId(88L);
            return opening;
        });

        PackageOpeningResponse response = service.openPackage(USER_ID, 21L);

        assertTrue(response.legendaryGuaranteed());
        assertEquals(10, response.cyclePosition());
        assertEquals(5, response.cards().size());
        assertEquals(1, response.cards().stream()
                .filter(card -> "LEGENDARY".equals(card.tierCode())).count());
        assertEquals(4, response.cards().stream()
                .filter(card -> "COMMON".equals(card.tierCode())).count());
    }

    private PackageVersion availableVersion(long price) {
        GamePackage gamePackage = GamePackage.builder().id(42L).code("PACK_042").build();
        return PackageVersion.builder()
                .id(7L)
                .gamePackage(gamePackage)
                .versionNumber(3)
                .priceCredits(price)
                .active(true)
                .build();
    }

    private PackagePullRule validRule(PackageVersion version) {
        return PackagePullRule.builder()
                .packageVersion(version)
                .cardsPerPackage(5)
                .guaranteedCommonCards(2)
                .guaranteedRareCards(1)
                .cycleLength(10)
                .randomCommonThreshold(20)
                .randomRareThreshold(50)
                .build();
    }

    private PackagePurchase packagePurchase() {
        PackageVersion version = availableVersion(100L);
        CreditTransaction transaction = CreditTransaction.builder().id(11L).amount(-100L).build();
        return PackagePurchase.builder()
                .id(21L)
                .packageVersion(version)
                .creditTransaction(transaction)
                .pricePaidCredits(100L)
                .purchasedAt(LocalDateTime.of(2026, 12, 3, 13, 0))
                .build();
    }
}
