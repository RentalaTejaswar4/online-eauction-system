package com.eauction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.eauction.entity.Auction;
import com.eauction.entity.AuctionStatus;
import com.eauction.entity.Bid;
import com.eauction.entity.PaymentStatus;
import com.eauction.entity.User;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.BidRepository;

@ExtendWith(MockitoExtension.class)
class AuctionLifecycleServiceTest {

    @Mock
    private AuctionRepository auctionRepository;

    @Mock
    private BidRepository bidRepository;

    @Test
    void endsExpiredAuctionAndAssignsHighestBidder() {
        Auction auction = Auction.create();
        auction.setStatus(AuctionStatus.ACTIVE);
        auction.setEndTime(Instant.now().minusSeconds(1));
        auction.setApproved(true);
        User winner = mock(User.class);
        Bid highestBid = mock(Bid.class);
        when(auctionRepository.findByStatusAndEndTimeLessThanEqual(
                org.mockito.ArgumentMatchers.eq(AuctionStatus.ACTIVE), org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(auction));
        when(auctionRepository.findByIdForUpdate(auction.getId())).thenReturn(Optional.of(auction));
        when(bidRepository.findTopByAuctionIdOrderByAmountDescPlacedAtAsc(auction.getId()))
                .thenReturn(Optional.of(highestBid));
        when(highestBid.getBidder()).thenReturn(winner);

        new AuctionLifecycleService(auctionRepository, bidRepository).processAuctionLifecycle();

        assertEquals(AuctionStatus.ENDED, auction.getStatus());
        assertEquals(winner, auction.getWinner());
        assertEquals(PaymentStatus.PENDING, auction.getPaymentStatus());
        verify(auctionRepository).findByIdForUpdate(auction.getId());
    }
}
