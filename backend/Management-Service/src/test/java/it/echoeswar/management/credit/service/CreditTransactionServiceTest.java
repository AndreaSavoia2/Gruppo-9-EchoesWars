package it.echoeswar.management.credit.service;

import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.credit.entity.CreditTransaction;
import it.echoeswar.management.credit.entity.CreditWallet;
import it.echoeswar.management.credit.enumerated.TransactionType;
import it.echoeswar.management.credit.payload.response.CreditBalanceResponse;
import it.echoeswar.management.credit.payload.response.CreditTransactionResponse;
import it.echoeswar.management.credit.repository.CreditTransactionRepository;
import it.echoeswar.management.credit.repository.CreditWalletRepository;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import it.echoeswar.management.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreditTransactionServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock
    private CreditTransactionRepository creditTransactionRepository;
    @Mock
    private CreditWalletRepository creditWalletRepository;
    @Mock
    private CustomUserDetails customUserDetails;

    private CreditTransactionService creditTransactionService;

    @BeforeEach
    void setUp() {
        creditTransactionService = new CreditTransactionService(
                creditTransactionRepository,
                creditWalletRepository
        );
        lenient().when(customUserDetails.getId()).thenReturn(USER_ID);
    }

    @Test
    void getAllTransactionForUserReturnsMappedPageAndMetadata() {
        CreditTransaction transaction = CreditTransaction.builder()
                .id(7L)
                .amount(25L)
                .description("match reward")
                .transactionType(TransactionType.MATCH_REWARD)
                .build();
        transaction.setCreatedAt(LocalDateTime.of(2026, 12, 3, 12, 30));

        Page<CreditTransaction> page = new PageImpl<>(
                List.of(transaction),
                PageRequest.of(1, 5),
                6
        );
        when(creditTransactionRepository.findAllByWalletUserId(eq(USER_ID), any(Pageable.class)))
                .thenReturn(page);

        Map<String, Object> response = creditTransactionService.getAllTransactionForUser(
                customUserDetails, 1, 5, "createdAt", "desc"
        );

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(creditTransactionRepository)
                .findAllByWalletUserId(eq(USER_ID), pageableCaptor.capture());
        Pageable pageable = pageableCaptor.getValue();
        assertEquals(1, pageable.getPageNumber());
        assertEquals(5, pageable.getPageSize());
        assertEquals(Sort.by(Sort.Direction.DESC, "createdAt"), pageable.getSort());

        assertEquals(2, response.get("totalPages"));
        assertEquals(6L, response.get("totalElements"));
        assertEquals(1, response.get("currentPage"));

        @SuppressWarnings("unchecked")
        List<CreditTransactionResponse> content =
                (List<CreditTransactionResponse>) response.get("content");
        assertEquals(1, content.size());
        assertEquals(7L, content.getFirst().id());
        assertEquals(25L, content.getFirst().amount());
        assertEquals(TransactionType.MATCH_REWARD, content.getFirst().transactionType());
    }

    @Test
    void getAllTransactionForUserReturnsEmptyPage() {
        Page<CreditTransaction> emptyPage = new PageImpl<>(
                List.of(),
                PageRequest.of(0, 10),
                0
        );
        when(creditTransactionRepository.findAllByWalletUserId(eq(USER_ID), any(Pageable.class)))
                .thenReturn(emptyPage);

        Map<String, Object> response = creditTransactionService.getAllTransactionForUser(
                customUserDetails, 0, 10, "amount", "asc"
        );

        assertTrue(((List<?>) response.get("content")).isEmpty());
        assertEquals(0, response.get("totalPages"));
        assertEquals(0L, response.get("totalElements"));
        assertEquals(0, response.get("currentPage"));
    }

    @Test
    void getAllTransactionForUserRejectsInvalidSortDirection() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> creditTransactionService.getAllTransactionForUser(
                        customUserDetails, 0, 10, "amount", "sideways"
                )
        );

        assertTrue(exception.getMessage().contains("SIDEWAYS"));
        verifyNoInteractions(creditTransactionRepository);
    }

    @Test
    void getCurrentCreditBalanceReturnsWalletBalance() {
        CreditWallet wallet = CreditWallet.builder()
                .id(3L)
                .user(User.builder().id(USER_ID).build())
                .balance(250L)
                .build();
        when(creditWalletRepository.findByUserId(USER_ID)).thenReturn(Optional.of(wallet));

        CreditBalanceResponse response = creditTransactionService.getCurrentCreditBalance(customUserDetails);

        assertEquals(250L, response.balance());
        verify(creditWalletRepository).findByUserId(USER_ID);
    }

    @Test
    void getCurrentCreditBalanceRejectsMissingWallet() {
        when(creditWalletRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> creditTransactionService.getCurrentCreditBalance(customUserDetails)
        );

        assertEquals("Credit wallet", exception.getResourceName());
        assertEquals("user id", exception.getFieldName());
        assertEquals(USER_ID, exception.getFieldValue());
    }
}
