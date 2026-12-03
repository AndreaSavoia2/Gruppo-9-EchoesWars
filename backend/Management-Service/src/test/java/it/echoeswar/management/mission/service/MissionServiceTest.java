package it.echoeswar.management.mission.service;

import it.echoeswar.management.collection.repository.UserCardRepository;
import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.credit.entity.CreditTransaction;
import it.echoeswar.management.credit.entity.CreditWallet;
import it.echoeswar.management.credit.repository.CreditTransactionRepository;
import it.echoeswar.management.credit.repository.CreditWalletRepository;
import it.echoeswar.management.deck.repository.DeckFactionRepository;
import it.echoeswar.management.deck.repository.DeckRepository;
import it.echoeswar.management.game.repository.MatchRepository;
import it.echoeswar.management.mission.entity.Mission;
import it.echoeswar.management.mission.entity.UserMission;
import it.echoeswar.management.mission.entity.UserMissionId;
import it.echoeswar.management.mission.enumerator.MissionCode;
import it.echoeswar.management.mission.payload.response.MissionResponse;
import it.echoeswar.management.mission.repository.MissionRepository;
import it.echoeswar.management.mission.repository.UserMissionRepository;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MissionServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock private MissionRepository missionRepository;
    @Mock private UserMissionRepository userMissionRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserCardRepository userCardRepository;
    @Mock private DeckRepository deckRepository;
    @Mock private DeckFactionRepository deckFactionRepository;
    @Mock private MatchRepository matchRepository;
    @Mock private CreditWalletRepository creditWalletRepository;
    @Mock private CreditTransactionRepository creditTransactionRepository;

    private MissionService missionService;
    private Clock clock;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.parse("2026-12-03T12:00:00Z"), ZoneOffset.UTC);
        missionService = new MissionService(
                missionRepository,
                userMissionRepository,
                userRepository,
                userCardRepository,
                deckRepository,
                deckFactionRepository,
                matchRepository,
                creditWalletRepository,
                creditTransactionRepository,
                clock
        );
    }

    @Test
    void getMissionsRejectsNullUserId() {
        assertThrows(IllegalArgumentException.class, () -> missionService.getMissions(null));
        verifyNoInteractions(userRepository, missionRepository, userMissionRepository);
    }

    @Test
    void getMissionsRejectsUnknownUser() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> missionService.getMissions(USER_ID));

        verify(userMissionRepository, never()).findAllByUserId(any());
        verify(missionRepository, never()).findAllByActiveTrueOrderByIdAsc();
    }

    @Test
    void getMissionsMapsCatalogAndUserProgress() {
        Mission mission = mission(1L, MissionCode.COLLECTOR.name(), 12L);
        Mission noProgressMission = mission(2L, MissionCode.FIRST_PACT.name(), 1L);
        UserMission progress = UserMission.builder()
                .id(new UserMissionId(USER_ID, 1L))
                .mission(mission)
                .progress(7L)
                .build();

        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(userMissionRepository.findAllByUserId(USER_ID)).thenReturn(List.of(progress));
        when(missionRepository.findAllByActiveTrueOrderByIdAsc())
                .thenReturn(List.of(mission, noProgressMission));

        List<MissionResponse> result = missionService.getMissions(USER_ID);

        assertEquals(2, result.size());
        assertEquals(7L, result.get(0).progress());
        assertFalse(result.get(0).completed());
        assertEquals(0L, result.get(1).progress());
        assertFalse(result.get(1).completed());
    }

    @Test
    void recordCollectionChangedUpdatesProgressBelowTarget() {
        Mission mission = mission(1L, MissionCode.COLLECTOR.name(), 12L);
        User user = User.builder().id(USER_ID).build();

        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(missionRepository.findAllByActiveTrueOrderByIdAsc()).thenReturn(List.of(mission));
        when(userCardRepository.countDistinctCardsByUserId(USER_ID)).thenReturn(7L);
        when(userMissionRepository.findByIdForUpdate(any(UserMissionId.class)))
                .thenReturn(Optional.empty());

        missionService.recordCollectionChanged(USER_ID);

        ArgumentCaptor<UserMission> captor = ArgumentCaptor.forClass(UserMission.class);
        verify(userMissionRepository).save(captor.capture());
        assertEquals(7L, captor.getValue().getProgress());
        assertEquals(null, captor.getValue().getCompletedAt());
        verify(creditWalletRepository, never()).findByUserIdForUpdate(any());
    }

    @Test
    void recordCollectionChangedCompletesMissionAndAwardsCredits() {
        Mission mission = mission(1L, MissionCode.COLLECTOR.name(), 12L);
        mission.setRewardCredits(150L);
        User user = User.builder().id(USER_ID).build();
        CreditWallet wallet = CreditWallet.builder().id(7L).user(user).balance(200L).build();

        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(missionRepository.findAllByActiveTrueOrderByIdAsc()).thenReturn(List.of(mission));
        when(userCardRepository.countDistinctCardsByUserId(USER_ID)).thenReturn(12L);
        when(userMissionRepository.findByIdForUpdate(any(UserMissionId.class)))
                .thenReturn(Optional.empty());
        when(creditWalletRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(wallet));

        missionService.recordCollectionChanged(USER_ID);

        ArgumentCaptor<UserMission> missionCaptor = ArgumentCaptor.forClass(UserMission.class);
        verify(userMissionRepository).save(missionCaptor.capture());
        assertEquals(12L, missionCaptor.getValue().getProgress());
        assertEquals(Instant.parse("2026-12-03T12:00:00Z"), missionCaptor.getValue().getCompletedAt());
        assertEquals(350L, wallet.getBalance());

        ArgumentCaptor<CreditTransaction> transactionCaptor = ArgumentCaptor.forClass(CreditTransaction.class);
        verify(creditTransactionRepository).saveAndFlush(transactionCaptor.capture());
        assertEquals(150L, transactionCaptor.getValue().getAmount());
        assertEquals("Mission reward for COLLECTOR.", transactionCaptor.getValue().getDescription());
    }

    @Test
    void recordCollectionChangedDoesNotRewardCompletedMissionAgain() {
        Mission mission = mission(1L, MissionCode.COLLECTOR.name(), 12L);
        mission.setRewardCredits(150L);
        User user = User.builder().id(USER_ID).build();
        UserMission alreadyCompleted = UserMission.builder()
                .id(new UserMissionId(USER_ID, 1L))
                .user(user)
                .mission(mission)
                .progress(12L)
                .completedAt(Instant.parse("2026-11-01T10:00:00Z"))
                .build();

        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(missionRepository.findAllByActiveTrueOrderByIdAsc()).thenReturn(List.of(mission));
        when(userCardRepository.countDistinctCardsByUserId(USER_ID)).thenReturn(15L);
        when(userMissionRepository.findByIdForUpdate(any(UserMissionId.class)))
                .thenReturn(Optional.of(alreadyCompleted));

        missionService.recordCollectionChanged(USER_ID);

        verify(userMissionRepository, never()).save(any());
        verify(creditWalletRepository, never()).findByUserIdForUpdate(any());
        verify(creditTransactionRepository, never()).saveAndFlush(any());
    }

    @Test
    void recordCompletedTradeRejectsSameUser() {
        assertThrows(
                IllegalArgumentException.class,
                () -> missionService.recordCompletedTrade(USER_ID, USER_ID)
        );
        verifyNoInteractions(userRepository);
    }

    private Mission mission(long id, String code, long targetProgress) {
        return Mission.builder()
                .id(id)
                .code(code)
                .nameIt(code.toLowerCase())
                .nameEn(code.toLowerCase())
                .targetProgress(targetProgress)
                .active(true)
                .build();
    }
}
