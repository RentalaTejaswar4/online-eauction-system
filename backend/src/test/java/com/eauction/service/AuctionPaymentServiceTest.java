package com.eauction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.eauction.entity.Auction;
import com.eauction.entity.AuctionStatus;
import com.eauction.entity.Bid;
import com.eauction.entity.PaymentStatus;
import com.eauction.entity.User;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.BidRepository;

@ExtendWith(MockitoExtension.class)
class AuctionPaymentServiceTest {

    @Mock
    private AuctionRepository auctionRepository;

    @Mock
    private BidRepository bidRepository;

    @Test
    void winnerCanCompleteDemoPaymentAndRepeatRequestStaysPaid() {
        Auction auction = endedAuctionWithWinner(42L);
        Bid winningBid = mock(Bid.class);
        when(winningBid.getAmount()).thenReturn(new BigDecimal("1250.00"));
        when(auctionRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(auction));
        when(bidRepository.findTopByAuctionIdOrderByAmountDescPlacedAtAsc(7L))
                .thenReturn(Optional.of(winningBid));

        User buyer = userWithId(42L);
        AuctionPaymentService service = new AuctionPaymentService(auctionRepository, bidRepository);

        var firstResponse = service.simulatePayment(7L, buyer);
        var paidAt = auction.getPaidAt();
        var repeatedResponse = service.simulatePayment(7L, buyer);

        assertEquals(PaymentStatus.PAID, firstResponse.paymentStatus());
        assertEquals(new BigDecimal("1250.00"), firstResponse.winningAmount());
        assertNotNull(paidAt);
        assertEquals(PaymentStatus.PAID, repeatedResponse.paymentStatus());
        assertEquals(paidAt, repeatedResponse.paidAt());
    }

    @Test
    void nonWinnerCannotCompleteDemoPayment() {
        Auction auction = endedAuctionWithWinner(42L);
        when(auctionRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(auction));

        AuctionPaymentService service = new AuctionPaymentService(auctionRepository, bidRepository);

        assertThrows(AccessDeniedException.class, () -> service.simulatePayment(7L, userWithId(99L)));
    }

    @Test
    void paymentCannotBeCompletedBeforeAuctionEnds() {
        Auction auction = Auction.create();
        auction.setStatus(AuctionStatus.ACTIVE);
        when(auctionRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(auction));

        AuctionPaymentService service = new AuctionPaymentService(auctionRepository, bidRepository);
        User buyer = mock(User.class);

        assertThrows(IllegalStateException.class, () -> service.simulatePayment(7L, buyer));
    }

    private Auction endedAuctionWithWinner(Long winnerId) {
        Auction auction = Auction.create();
        auction.setTitle("Test lot");
        auction.setStatus(AuctionStatus.ENDED);
        auction.setPaymentStatus(PaymentStatus.PENDING);
        auction.setWinner(userWithId(winnerId));
        return auction;
    }

    private User userWithId(Long id) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        return user;
    }
}
