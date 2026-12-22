package com.eauction.service;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.eauction.dto.AuctionRequest;
import com.eauction.dto.AuctionResponse;
import com.eauction.entity.Auction;
import com.eauction.entity.AuctionStatus;
import com.eauction.entity.Category;
import com.eauction.entity.User;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.BidRepository;
import com.eauction.repository.CategoryRepository;
import com.eauction.repository.WatchlistRepository;

@ExtendWith(MockitoExtension.class)
class AuctionAutoApprovalServiceTest {

    @Mock
    private AuctionRepository auctionRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private BidRepository bidRepository;

    @Mock
    private WatchlistRepository watchlistRepository;

    private AuctionService auctionService;

    @BeforeEach
    void setUp() {
        auctionService = new AuctionService(
                auctionRepository, categoryRepository, bidRepository, watchlistRepository);
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(new Category("Art")));
        when(auctionRepository.save(any(Auction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void newlyCreatedAuctionIsApprovedAutomatically() {
        Instant startTime = Instant.now().plusSeconds(60);
        AuctionResponse response = auctionService.create(
                auctionRequest(startTime), mock(User.class));

        assertTrue(response.approved());
    }

    @Test
    void updatedAuctionIsApprovedAutomatically() {
        Instant startTime = Instant.now().plusSeconds(60);
        User seller = mock(User.class);
        when(seller.getId()).thenReturn(7L);
        Auction auction = Auction.create();
        auction.setSeller(seller);
        auction.setStatus(AuctionStatus.UPCOMING);
        auction.setStartTime(startTime);
        auction.setEndTime(startTime.plusSeconds(60));
        when(auctionRepository.findById(12L)).thenReturn(Optional.of(auction));

        AuctionResponse response = auctionService.update(12L, auctionRequest(startTime), seller);

        assertTrue(response.approved());
    }

    private AuctionRequest auctionRequest(Instant startTime) {
        return new AuctionRequest(
                "Test auction",
                "Auction created for approval testing",
                null,
                null,
                new BigDecimal("100"),
                new BigDecimal("10"),
                startTime,
                startTime.plusSeconds(3600),
                5L);
    }
}
