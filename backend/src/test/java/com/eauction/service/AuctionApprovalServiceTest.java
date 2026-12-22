package com.eauction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.eauction.entity.Auction;
import com.eauction.entity.AuctionStatus;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.BidRepository;
import com.eauction.repository.CategoryRepository;
import com.eauction.repository.WatchlistRepository;

@ExtendWith(MockitoExtension.class)
class AuctionApprovalServiceTest {

    @Mock
    private AuctionRepository auctionRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private BidRepository bidRepository;

    @Mock
    private WatchlistRepository watchlistRepository;

    @InjectMocks
    private AuctionService auctionService;

    @Test
    void approvesEveryPendingActiveOrUpcomingAuction() {
        List<Auction> pendingAuctions = List.of(mock(Auction.class), mock(Auction.class));
        when(auctionRepository.findByApprovedFalseAndStatusIn(
                List.of(AuctionStatus.ACTIVE, AuctionStatus.UPCOMING)))
                .thenReturn(pendingAuctions);

        int approvedCount = auctionService.adminApprovePendingAuctions();

        assertEquals(2, approvedCount);
        for (Auction auction : pendingAuctions) {
            verify(auction).setApproved(true);
        }
        verify(auctionRepository).saveAll(pendingAuctions);
    }

    @Test
    void returnsZeroWhenThereAreNoPendingAuctions() {
        when(auctionRepository.findByApprovedFalseAndStatusIn(
                List.of(AuctionStatus.ACTIVE, AuctionStatus.UPCOMING)))
                .thenReturn(List.of());

        assertEquals(0, auctionService.adminApprovePendingAuctions());
        verify(auctionRepository).saveAll(List.of());
    }
}
