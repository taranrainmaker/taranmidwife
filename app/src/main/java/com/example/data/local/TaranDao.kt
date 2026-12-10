package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaranDao {
    // Users
    @Query("SELECT * FROM users WHERE email = :email AND status = 'active' LIMIT 1")
    suspend fun getActiveUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id AND status = 'active' LIMIT 1")
    suspend fun getActiveUserById(id: Int): UserEntity?

    @Query("SELECT COALESCE(MAX(id), 0) FROM users")
    suspend fun maxUserId(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    // Catalog
    @Query("SELECT * FROM services WHERE active = 1 ORDER BY name ASC")
    fun observeServices(): Flow<List<ServiceEntity>>

    @Query("SELECT * FROM services WHERE active = 1 ORDER BY name ASC")
    suspend fun getServices(): List<ServiceEntity>

    @Query("SELECT * FROM services WHERE id = :id LIMIT 1")
    suspend fun getService(id: String): ServiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServices(items: List<ServiceEntity>)

    @Query("SELECT * FROM areas WHERE active = 1 ORDER BY name ASC")
    fun observeAreas(): Flow<List<AreaEntity>>

    @Query("SELECT * FROM areas WHERE active = 1 ORDER BY name ASC")
    suspend fun getAreas(): List<AreaEntity>

    @Query("SELECT * FROM areas WHERE id = :id LIMIT 1")
    suspend fun getArea(id: String): AreaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAreas(items: List<AreaEntity>)

    // Bookings
    @Query("SELECT * FROM bookings WHERE patientId = :patientId ORDER BY createdAtEpochMs DESC")
    fun observePatientBookings(patientId: Int): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE partnerId = :partnerId ORDER BY createdAtEpochMs DESC")
    fun observePartnerBookings(partnerId: Int): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE id = :id LIMIT 1")
    suspend fun getBooking(id: String): BookingEntity?

    @Query("SELECT * FROM bookings WHERE patientId = :patientId AND idempotencyKey = :key LIMIT 1")
    suspend fun getBookingByIdempotency(patientId: Int, key: String): BookingEntity?

    @Query("SELECT * FROM bookings WHERE (patientId = :userId OR partnerId = :userId) AND status IN ('REQUESTED', 'NEEDS_INFO', 'WAITING_MIDWIFE', 'OFFERED', 'CONFIRMED', 'IN_PROGRESS')")
    suspend fun getActiveBookingsForUser(userId: Int): List<BookingEntity>

    @Query("SELECT * FROM bookings WHERE patientId = :patientId ORDER BY createdAtEpochMs DESC")
    suspend fun getAllPatientBookings(patientId: Int): List<BookingEntity>

    @Query("SELECT * FROM bookings WHERE partnerId = :partnerId ORDER BY createdAtEpochMs DESC")
    suspend fun getAllPartnerBookings(partnerId: Int): List<BookingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBooking(booking: BookingEntity)

    @Query("SELECT * FROM booking_history WHERE bookingId = :bookingId ORDER BY orderIndex ASC")
    suspend fun getBookingHistory(bookingId: String): List<BookingHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookingHistory(event: BookingHistoryEntity)

    // Partner Profile & Documents
    @Query("SELECT * FROM partner_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getPartnerProfile(userId: Int): PartnerProfileEntity?

    @Query("SELECT * FROM partner_profiles WHERE verificationStatus = 'ACTIVE' AND acceptingRequests = 1")
    suspend fun getActiveAcceptingPartners(): List<PartnerProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPartnerProfile(profile: PartnerProfileEntity)

    @Query("SELECT * FROM partner_documents WHERE userId = :userId")
    suspend fun getPartnerDocuments(userId: Int): List<PartnerDocumentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPartnerDocument(doc: PartnerDocumentEntity)

    @Query("DELETE FROM partner_documents WHERE userId = :userId")
    suspend fun deletePartnerDocuments(userId: Int)

    // Complaints
    @Query("SELECT * FROM complaints WHERE reporterId = :reporterId ORDER BY createdAtIso DESC")
    fun observeComplaints(reporterId: Int): Flow<List<ComplaintEntity>>

    @Query("SELECT * FROM complaints WHERE reporterId = :reporterId ORDER BY createdAtIso DESC")
    suspend fun getComplaints(reporterId: Int): List<ComplaintEntity>

    @Query("SELECT COUNT(*) FROM complaints WHERE bookingId = :bookingId AND reporterId = :reporterId AND category = :category AND status IN ('OPEN', 'IN_REVIEW')")
    suspend fun countActiveDuplicateComplaints(bookingId: String, reporterId: Int, category: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertComplaint(complaint: ComplaintEntity)
}
