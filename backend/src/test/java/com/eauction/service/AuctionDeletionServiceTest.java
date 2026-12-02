package com.eauction.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.eauction.entity.Auction;
import com.eauction.entity.User;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.BidRepository;
import com.eauction.repository.CategoryRepository;
import com.eauction.repository.WatchlistRepository;

@ExtendWith(MockitoExtension.class)
class AuctionDeletionServiceTest {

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
    }

    @Test
    void sellerCanDeleteOwnedAuctionAndItsRelatedRecords() {
        Auction auction = mock(Auction.class);
        User seller = mock(User.class);
        when(auctionRepository.findById(12L)).thenReturn(Optional.of(auction));
        when(auction.getId()).thenReturn(12L);
        when(auction.getSeller()).thenReturn(seller);
        when(seller.getId()).thenReturn(4L);

        auctionService.delete(12L, seller);

        verify(bidRepository).deleteByAuctionId(12L);
        verify(watchlistRepository).deleteByAuctionId(12L);
        verify(auctionRepository).delete(auction);
    }

    @Test
    void sellerCannotDeleteAnotherSellersAuction() {
        Auction auction = mock(Auction.class);
        User owner = mock(User.class);
        User requester = mock(User.class);
        when(auctionRepository.findById(12L)).thenReturn(Optional.of(auction));
        when(auction.getSeller()).thenReturn(owner);
        when(owner.getId()).thenReturn(4L);
        when(requester.getId()).thenReturn(9L);

        assertThrows(AccessDeniedException.class, () -> auctionService.delete(12L, requester));

        verify(bidRepository, never()).deleteByAuctionId(12L);
        verify(watchlistRepository, never()).deleteByAuctionId(12L);
        verify(auctionRepository, never()).delete(auction);
    }

    @Test
    void adminCanDeleteAnyAuctionAndItsRelatedRecords() {
        Auction auction = mock(Auction.class);
        when(auctionRepository.findById(12L)).thenReturn(Optional.of(auction));
        when(auction.getId()).thenReturn(12L);

        auctionService.adminDeleteAuction(12L);

        verify(bidRepository).deleteByAuctionId(12L);
        verify(watchlistRepository).deleteByAuctionId(12L);
        verify(auctionRepository).delete(auction);
    }
}
