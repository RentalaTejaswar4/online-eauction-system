package com.eauction.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import com.eauction.entity.Auction;
import com.eauction.entity.AuctionStatus;

public interface AuctionRepository extends JpaRepository<Auction, Long> {

    @Query("select count(auction) from Auction auction left join auction.winner winner "
            + "where auction.seller.id = :userId or winner.id = :userId")
    long countReferencesToUser(@Param("userId") Long userId);

    default boolean existsBySellerOrWinnerId(Long userId) {
        return countReferencesToUser(userId) > 0;
    }

    Page<Auction> findByApprovedTrueAndStatus(AuctionStatus status, Pageable pageable);

    List<Auction> findByApprovedFalseAndStatusIn(List<AuctionStatus> statuses);

    Page<Auction> findBySellerId(Long sellerId, Pageable pageable);

        Page<Auction> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<Auction> findByStatusAndEndTimeLessThanEqual(AuctionStatus status, Instant endTime);

    List<Auction> findByStatusAndStartTimeLessThanEqual(AuctionStatus status, Instant startTime);

    List<Auction> findByWinnerIdAndStatusOrderByEndTimeDesc(Long winnerId, AuctionStatus status);

    List<Auction> findBySellerIdOrderByCreatedAtDesc(Long sellerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select auction from Auction auction where auction.id = :id")
    Optional<Auction> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select auction from Auction auction
            where auction.approved = true
              and (:status is null or auction.status = :status)
              and (:categoryId is null or auction.category.id = :categoryId)
              and (:search is null or lower(auction.title) like lower(concat('%', :search, '%')))
            """)
    Page<Auction> searchApprovedAuctions(
            @Param("status") AuctionStatus status,
            @Param("categoryId") Long categoryId,
            @Param("search") String search,
            Pageable pageable);

    @Query("select auction from Auction auction join fetch auction.seller join fetch auction.category where auction.id = :id")
    Optional<Auction> findDetailedById(@Param("id") Long id);
}
