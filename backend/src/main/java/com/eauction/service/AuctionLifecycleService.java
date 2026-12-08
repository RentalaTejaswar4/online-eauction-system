package com.eauction.service;

import java.time.Instant;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eauction.entity.Auction;
import com.eauction.entity.AuctionStatus;
import com.eauction.entity.PaymentStatus;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.BidRepository;

@Service
public class AuctionLifecycleService {

    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;

    public AuctionLifecycleService(AuctionRepository auctionRepository, BidRepository bidRepository) {
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
    }

    @Scheduled(fixedDelayString = "${app.auction.scheduler-delay-ms:30000}")
    @Transactional
    public void processAuctionLifecycle() {
        Instant now = Instant.now();
        activateStartedAuctions(now);
        endExpiredAuctions(now);
    }

    private void activateStartedAuctions(Instant now) {
        auctionRepository.findByStatusAndStartTimeLessThanEqual(AuctionStatus.UPCOMING, now)
                .forEach(candidate -> {
                    Auction auction = auctionRepository.findByIdForUpdate(candidate.getId()).orElse(null);
                    if (auction != null && auction.getStatus() == AuctionStatus.UPCOMING
                            && auction.isApproved() && !now.isBefore(auction.getStartTime())) {
                        auction.setStatus(AuctionStatus.ACTIVE);
                    }
                });
    }

    private void endExpiredAuctions(Instant now) {
        auctionRepository.findByStatusAndEndTimeLessThanEqual(AuctionStatus.ACTIVE, now)
                .forEach(candidate -> {
                    Auction auction = auctionRepository.findByIdForUpdate(candidate.getId()).orElse(null);
                    if (auction != null && auction.getStatus() == AuctionStatus.ACTIVE
                            && !now.isBefore(auction.getEndTime())) {
                        auction.setStatus(AuctionStatus.ENDED);
                        bidRepository.findTopByAuctionIdOrderByAmountDescPlacedAtAsc(auction.getId())
                                .ifPresentOrElse(
                                        highestBid -> {
                                            auction.setWinner(highestBid.getBidder());
                                            auction.setPaymentStatus(PaymentStatus.PENDING);
                                        },
                                        () -> auction.setPaymentStatus(PaymentStatus.NOT_DUE));
                    }
                });
    }
}