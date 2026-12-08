package com.eauction.service;

import java.time.Instant;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eauction.dto.WonAuctionResponse;
import com.eauction.entity.Auction;
import com.eauction.entity.AuctionStatus;
import com.eauction.entity.Bid;
import com.eauction.entity.PaymentStatus;
import com.eauction.entity.User;
import com.eauction.exception.ResourceNotFoundException;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.BidRepository;

@Service
@Transactional
public class AuctionPaymentService {

    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;

    public AuctionPaymentService(AuctionRepository auctionRepository, BidRepository bidRepository) {
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
    }

    @Transactional(readOnly = true)
    public List<WonAuctionResponse> getWonAuctions(Long winnerId) {
        return auctionRepository.findByWinnerIdAndStatusOrderByEndTimeDesc(winnerId, AuctionStatus.ENDED)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public WonAuctionResponse simulatePayment(Long auctionId, User buyer) {
        Auction auction = auctionRepository.findByIdForUpdate(auctionId)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found: " + auctionId));

        if (auction.getStatus() != AuctionStatus.ENDED) {
            throw new IllegalStateException("Payment is available only after the auction has ended");
        }
        if (auction.getWinner() == null || !auction.getWinner().getId().equals(buyer.getId())) {
            throw new AccessDeniedException("Only the auction winner can complete payment");
        }

        Bid winningBid = bidRepository.findTopByAuctionIdOrderByAmountDescPlacedAtAsc(auctionId)
                .orElseThrow(() -> new IllegalStateException("The winning bid could not be found"));
        if (auction.getPaymentStatus() != PaymentStatus.PAID) {
            auction.setPaymentStatus(PaymentStatus.PAID);
            auction.setPaidAt(Instant.now());
        }
        return toResponse(auction, winningBid);
    }

    private WonAuctionResponse toResponse(Auction auction) {
        Bid winningBid = bidRepository.findTopByAuctionIdOrderByAmountDescPlacedAtAsc(auction.getId())
                .orElseThrow(() -> new IllegalStateException("The winning bid could not be found"));
        return toResponse(auction, winningBid);
    }

    private WonAuctionResponse toResponse(Auction auction, Bid winningBid) {
        PaymentStatus paymentStatus = auction.getPaymentStatus() == PaymentStatus.PAID
                ? PaymentStatus.PAID
                : PaymentStatus.PENDING;
        return new WonAuctionResponse(
                auction.getId(), auction.getTitle(), auction.getImageUrl(), winningBid.getAmount(),
                auction.getEndTime(), paymentStatus, auction.getPaidAt());
    }
}
