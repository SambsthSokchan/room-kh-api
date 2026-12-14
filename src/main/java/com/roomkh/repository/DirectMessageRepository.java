package com.roomkh.repository;

import com.roomkh.entity.DirectMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DirectMessageRepository extends JpaRepository<DirectMessage, Long> {
    List<DirectMessage> findByRoomRoomIdAndRenterUserIdAndLandlordUserIdOrderByCreatedAtAscMessageIdAsc(
            Long roomId, Long renterId, Long landlordId);

    boolean existsByRoomRoomIdAndRenterUserIdAndLandlordUserId(Long roomId, Long renterId, Long landlordId);

    @Query("select m from DirectMessage m where m.renter.userId = :userId or m.landlord.userId = :userId order by m.createdAt desc, m.messageId desc")
    List<DirectMessage> findInbox(@Param("userId") Long userId);
}