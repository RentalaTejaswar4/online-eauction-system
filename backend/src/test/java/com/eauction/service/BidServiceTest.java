package com.eauction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.eauction.dto.BidRequest;
import com.eauction.entity.Auction;
import com.eauction.entity.AuctionStatus;
import com.eauction.entity.Bid;
import com.eauction.entity.User;
import com.eauction.exception.InvalidBidException;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.BidRepository;

@ExtendWith(MockitoExtension.class)
class BidServiceTest {

    @Mock
    private AuctionRepository auctionRepository;

    @Mock
    private BidRepository bidRepository;

    private BidService bidService;
    private Auction auction;
    private User bidder;
    private User seller;

    @BeforeEach
    void setUp() {
        bidService = new BidService(auctionRepository, bidRepository);
        auction = Auction.create();
        auction.setApproved(true);
        auction.setStatus(AuctionStatus.ACTIVE);
        auction.setStartingPrice(new BigDecimal("10000"));
        auction.setMinimumBidIncrement(new BigDecimal("500"));
        auction.setEndTime(Instant.now().plusSeconds(3600));
        seller = mock(User.class);
        bidder = mock(User.class);
        lenient().when(seller.getId()).thenReturn(1L);
        lenient().when(bidder.getId()).thenReturn(2L);
        auction.setSeller(seller);
        when(auctionRepository.findByIdForUpdate(7L)).thenReturn(java.util.Optional.of(auction));
    }

    @Test
    void placesBidAtMinimumAllowedAmount() {
        Bid currentBid = mock(Bid.class);
        Bid savedBid = mock(Bid.class);
        when(currentBid.getAmount()).thenReturn(new BigDecimal("10000"));
        when(bidRepository.findTopByAuctionIdOrderByAmountDescPlacedAtAsc(null)).thenReturn(java.util.Optional.of(currentBid));
        when(bidRepository.save(any(Bid.class))).thenReturn(savedBid);
        when(savedBid.getAmount()).thenReturn(new BigDecimal("10500"));
        when(savedBid.getAuction()).thenReturn(auction);
        when(savedBid.getBidder()).thenReturn(bidder);

        var response = bidService.placeBid(7L, new BidRequest(new BigDecimal("10500")), bidder);

        assertEquals(new BigDecimal("10500"), response.amount());
        verify(bidRepository).save(any(Bid.class));
    }

    @Test
    void rejectsBidBelowMinimumIncrement() {
        Bid currentBid = mock(Bid.class);
        when(currentBid.getAmount()).thenReturn(new BigDecimal("10000"));
        when(bidRepository.findTopByAuctionIdOrderByAmountDescPlacedAtAsc(null)).thenReturn(java.util.Optional.of(currentBid));
        when(auctionRepository.findByIdForUpdate(7L)).thenReturn(java.util.Optional.of(auction));

        assertThrows(InvalidBidException.class,
                () -> bidService.placeBid(7L, new BidRequest(new BigDecimal("10499")), bidder));
    }

    @Test
    void rejectsSellerBiddingOnOwnAuction() {
        when(bidder.getId()).thenReturn(1L);
        when(auctionRepository.findByIdForUpdate(7L)).thenReturn(java.util.Optional.of(auction));

        assertThrows(InvalidBidException.class,
                () -> bidService.placeBid(7L, new BidRequest(new BigDecimal("10500")), bidder));
    }

    @Test
    void rejectsBidAfterAuctionEnds() {
        auction.setEndTime(Instant.now().minusSeconds(1));
        when(auctionRepository.findByIdForUpdate(7L)).thenReturn(java.util.Optional.of(auction));

        assertThrows(InvalidBidException.class,
                () -> bidService.placeBid(7L, new BidRequest(new BigDecimal("10500")), bidder));
    }
}
