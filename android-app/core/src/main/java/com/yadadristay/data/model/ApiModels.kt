package com.yadadristay.data.model

import com.squareup.moshi.Json

// ---------------------------------------------------------------------------
// Response wrappers
// ---------------------------------------------------------------------------

/** Every backend endpoint answers `{ success, message, data }`. */
data class ApiResponse<T>(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "message") val message: String? = null,
    @Json(name = "data") val data: T? = null,
    @Json(name = "errors") val errors: List<ApiError>? = null,
    @Json(name = "details") val details: ApiErrorDetails? = null
)

/** GET /sync/state — cheap public change feed used for live updates. */
data class SyncStateData(
    @Json(name = "seq") val seq: Long = 0,
    @Json(name = "at") val at: Long = 0,
    @Json(name = "entities") val entities: Map<String, Long> = emptyMap()
)

data class ApiErrorDetails(
    @Json(name = "errors") val errors: List<ApiError>? = null,
    @Json(name = "field") val field: String? = null
)

data class ApiError(
    @Json(name = "field") val field: String? = null,
    @Json(name = "message") val message: String? = null
)

/** Backend pagination block: `{ page, limit, total, pages }`. */
data class Pagination(
    @Json(name = "page") val page: Int = 1,
    @Json(name = "limit") val limit: Int = 20,
    @Json(name = "total") val total: Int = 0,
    @Json(name = "pages") val pages: Int = 0
)

/** Legacy shape kept for endpoints that still return a flat page. */
data class PaginatedResponse<T>(
    @Json(name = "data") val items: List<T> = emptyList(),
    @Json(name = "total") val total: Int = 0,
    @Json(name = "page") val page: Int = 1,
    @Json(name = "limit") val limit: Int = 20,
    @Json(name = "totalPages") val totalPages: Int = 0
)

// ---------------------------------------------------------------------------
// Envelopes actually returned by the backend
// ---------------------------------------------------------------------------

/** GET /lodges */
data class LodgeSearchResponse(
    @Json(name = "lodges") val lodges: List<Lodge> = emptyList(),
    @Json(name = "pagination") val pagination: Pagination = Pagination()
)

/** GET /lodges/{id} and /bookings/{id} */
data class LodgeEnvelope(
    @Json(name = "lodge") val lodge: Lodge? = null
)

/** GET /lodges/{id}/rooms */
data class RoomCategoriesEnvelope(
    @Json(name = "lodge") val lodge: RoomLodgeInfo? = null,
    @Json(name = "categories") val categories: List<RoomCategory> = emptyList()
)

data class RoomLodgeInfo(
    @Json(name = "id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "checkInTime") val checkInTime: String? = null,
    @Json(name = "checkOutTime") val checkOutTime: String? = null
)

/** POST /bookings -> { booking, payment } */
data class CreateBookingResponse(
    @Json(name = "booking") val booking: Booking? = null,
    @Json(name = "payment") val payment: CreatedPaymentInfo? = null
)

data class CreatedPaymentInfo(
    @Json(name = "id") val id: String? = null,
    @Json(name = "paymentId") val paymentId: String? = null,
    @Json(name = "amount") val amount: Double = 0.0,
    @Json(name = "status") val status: String? = null
)

/** GET /bookings */
data class MyBookingsEnvelope(
    @Json(name = "bookings") val bookings: List<Booking> = emptyList(),
    @Json(name = "pagination") val pagination: Pagination = Pagination()
)

/** GET /bookings/{id} */
data class BookingEnvelope(
    @Json(name = "booking") val booking: Booking? = null,
    @Json(name = "refundAmount") val refundAmount: Double? = null
)

/** PATCH /bookings/{id}/cancel: the nested booking is not populated, so only refund info is read. */
data class CancelBookingEnvelope(
    @Json(name = "refundAmount") val refundAmount: Double? = null
)

/** GET /lodges/{id}/reviews */
data class ReviewsEnvelope(
    @Json(name = "reviews") val reviews: List<Review> = emptyList(),
    @Json(name = "stats") val stats: ReviewStats? = null,
    @Json(name = "pagination") val pagination: Pagination = Pagination()
)

/** GET /reviews/lodge/{id}/stats */
data class ReviewStatsEnvelope(
    @Json(name = "stats") val stats: ReviewStats? = null
)

/** POST /reviews */
data class ReviewEnvelope(
    @Json(name = "review") val review: Review? = null
)

/** GET /notifications */
data class NotificationsEnvelope(
    @Json(name = "notifications") val notifications: List<Notification> = emptyList(),
    @Json(name = "unreadCount") val unreadCount: Int = 0,
    @Json(name = "pagination") val pagination: Pagination = Pagination()
)

/** POST /transport -> { request } */
data class TransportCreatedEnvelope(
    @Json(name = "request") val request: TransportRequest? = null
)

/** GET /transport */
data class TransportEnvelope(
    @Json(name = "requests") val requests: List<TransportRequest> = emptyList(),
    @Json(name = "pagination") val pagination: Pagination = Pagination()
)

/** GET /users/favorites */
data class FavoritesEnvelope(
    @Json(name = "favorites") val favorites: List<Lodge> = emptyList()
)

/** POST /users/favorites/{id} */
data class ToggleFavoriteResponse(
    @Json(name = "isFavorite") val isFavorite: Boolean = false
)

/** PATCH /users/profile */
data class UserEnvelope(
    @Json(name = "user") val user: User? = null
)

/** POST /payments/{id}/verify (admin) and GET /payments/{id} */
data class PaymentEnvelope(
    @Json(name = "payment") val payment: PaymentDetail? = null
)

data class PaymentDetail(
    @Json(name = "_id") val id: String = "",
    @Json(name = "paymentId") val paymentId: String = "",
    @Json(name = "amount") val amount: Double = 0.0,
    @Json(name = "status") val status: String = "",
    @Json(name = "upi") val upi: UpiInfo? = null,
    @Json(name = "screenshot") val screenshot: ScreenshotInfo? = null,
    @Json(name = "paidAt") val paidAt: String? = null,
    @Json(name = "verifiedAt") val verifiedAt: String? = null
)

// ---------------------------------------------------------------------------
// Auth
// ---------------------------------------------------------------------------

data class LoginRequest(
    @Json(name = "phone") val phone: String,
    @Json(name = "password") val password: String
)

data class RegisterRequest(
    @Json(name = "fullName") val fullName: String,
    @Json(name = "phone") val phone: String,
    @Json(name = "email") val email: String? = null,
    @Json(name = "password") val password: String,
    @Json(name = "role") val role: String = "customer"
)

data class AuthResponse(
    @Json(name = "user") val user: User,
    @Json(name = "accessToken") val accessToken: String,
    @Json(name = "refreshToken") val refreshToken: String
) {
    val token: String get() = accessToken
}

// OTP login (no password for customers)
data class OtpRequestRequest(
    @Json(name = "phone") val phone: String,
    @Json(name = "purpose") val purpose: String = "login"
)

data class OtpVerifyRequest(
    @Json(name = "phone") val phone: String,
    @Json(name = "code") val code: String,
    @Json(name = "purpose") val purpose: String = "login",
    @Json(name = "fullName") val fullName: String? = null
)

data class OtpRequestData(
    @Json(name = "phone") val phone: String = "",
    @Json(name = "purpose") val purpose: String = "login",
    @Json(name = "expiresInSeconds") val expiresInSeconds: Int = 300,
    @Json(name = "resendAfterSeconds") val resendAfterSeconds: Int = 30,
    @Json(name = "smsSent") val smsSent: Boolean = false,
    @Json(name = "devMode") val devMode: Boolean = false,
    @Json(name = "devCode") val devCode: String? = null
)

data class RefreshTokenRequest(
    @Json(name = "refreshToken") val refreshToken: String
)

data class RefreshTokenResponse(
    @Json(name = "accessToken") val accessToken: String,
    @Json(name = "refreshToken") val refreshToken: String = ""
)

// ---------------------------------------------------------------------------
// User
// ---------------------------------------------------------------------------

data class User(
    @Json(name = "id") val id: String = "",
    @Json(name = "_id") val mongoId: String = "",
    @Json(name = "fullName") val fullName: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "email") val email: String? = null,
    @Json(name = "role") val role: String = "customer",
    @Json(name = "avatar") val avatar: String? = null,
    @Json(name = "isVerified") val isVerified: Boolean = false,
    @Json(name = "isEmailVerified") val isEmailVerified: Boolean = false,
    @Json(name = "isPhoneVerified") val isPhoneVerified: Boolean = false,
    @Json(name = "createdAt") val createdAt: String = "",
    @Json(name = "lastLogin") val lastLogin: String? = null,
    @Json(name = "language") val language: String = "en",
    @Json(name = "businessName") val businessName: String? = null,
    @Json(name = "gstNumber") val gstNumber: String? = null,
    @Json(name = "panNumber") val panNumber: String? = null,
    @Json(name = "upiId") val upiId: String? = null,
    @Json(name = "bankName") val bankName: String? = null,
    @Json(name = "accountNumber") val accountNumber: String? = null,
    @Json(name = "ifscCode") val ifscCode: String? = null,
    @Json(name = "commissionRate") val commissionRate: Int = 10,
    @Json(name = "lodgeCount") val lodgeCount: Int = 0,
    @Json(name = "totalBookings") val totalBookings: Int = 0,
    @Json(name = "totalSpent") val totalSpent: Double = 0.0,
    @Json(name = "completedBookings") val completedBookings: Int = 0,
    @Json(name = "cancelledBookings") val cancelledBookings: Int = 0,
    @Json(name = "reviewsCount") val reviewsCount: Int = 0,
    @Json(name = "favoriteLodges") val favoriteLodges: List<String> = emptyList()
) {
    val isLodgeOwner: Boolean get() = role == "lodge_owner"
    val isCustomer: Boolean get() = role == "customer"
    val isAdmin: Boolean get() = role == "super_admin"
}

// ---------------------------------------------------------------------------
// Lodge
// ---------------------------------------------------------------------------

data class Lodge(
    @Json(name = "_id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "shortDescription") val shortDescription: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "address") val address: Address = Address(),
    @Json(name = "contact") val contact: Contact? = null,
    @Json(name = "images") val images: List<LodgeImage> = emptyList(),
    @Json(name = "facilities") val facilities: Facilities = Facilities(),
    @Json(name = "policies") val policies: Policies = Policies(),
    @Json(name = "pricing") val pricing: Pricing = Pricing(),
    @Json(name = "roomCategories") val roomCategories: List<RoomCategory> = emptyList(),
    @Json(name = "status") val status: String = "approved",
    @Json(name = "ownerId") val ownerId: String? = null,
    @Json(name = "ownerName") val ownerName: String? = null,
    @Json(name = "ownerPhone") val ownerPhone: String? = null,
    @Json(name = "ownerEmail") val ownerEmail: String? = null,
    @Json(name = "bookingCount") val bookingCount: Int = 0,
    @Json(name = "totalRooms") val totalRoomsField: Int = 0,
    @Json(name = "rating") val rating: LodgeRating? = null,
    @Json(name = "stats") val stats: LodgeStats? = null,
    @Json(name = "minPrice") val minPrice: Double? = null,
    @Json(name = "calculatedDistanceFromTemple") val calculatedDistanceFromTemple: Double? = null,
    @Json(name = "createdAt") val createdAt: String = "",
    @Json(name = "updatedAt") val updatedAt: String = ""
) {
    val primaryImageUrl: String?
        get() = images.firstOrNull { it.isPrimary }?.url ?: images.firstOrNull()?.url

    val distanceFromTempleKm: Double?
        get() = address.distanceFromTemple ?: calculatedDistanceFromTemple

    val averageRating: Double
        get() = rating?.average ?: 0.0

    val reviewCount: Int
        get() = rating?.count ?: 0

    val totalRooms: Int
        get() = if (totalRoomsField > 0) totalRoomsField else roomCategories.sumOf { it.totalRooms }

    val effectiveMinPrice: Double
        get() = minPrice ?: roomCategories.minOfOrNull { it.effectiveBasePrice } ?: pricing.basePrice
}

data class LodgeRating(
    @Json(name = "average") val average: Double = 0.0,
    @Json(name = "count") val count: Int = 0
)

data class LodgeStats(
    @Json(name = "totalRooms") val totalRooms: Int = 0,
    @Json(name = "totalBookings") val totalBookings: Int = 0,
    @Json(name = "totalRevenue") val totalRevenue: Double = 0.0,
    @Json(name = "averageOccupancy") val averageOccupancy: Double = 0.0
)

data class Address(
    @Json(name = "street") val street: String = "",
    @Json(name = "city") val city: String = "",
    @Json(name = "state") val state: String = "",
    @Json(name = "pincode") val pincode: String = "",
    @Json(name = "landmark") val landmark: String? = null,
    @Json(name = "coordinates") val coordinates: List<Double> = emptyList(),
    @Json(name = "distanceFromTemple") val distanceFromTemple: Double? = null
) {
    val fullAddress: String
        get() = listOf(street, city, "$state - $pincode")
            .filter { it.isNotBlank() && it != " - " }
            .joinToString(", ")

    val latLng: Pair<Double, Double>?
        get() = if (coordinates.size >= 2) coordinates[1] to coordinates[0] else null
}

data class Contact(
    @Json(name = "phone") val phone: String = "",
    @Json(name = "alternatePhone") val alternatePhone: String? = null,
    @Json(name = "email") val email: String? = null,
    @Json(name = "whatsappNumber") val whatsappNumber: String? = null
)

data class LodgeImage(
    @Json(name = "url") val url: String = "",
    @Json(name = "caption") val caption: String? = null,
    @Json(name = "isPrimary") val isPrimary: Boolean = false
)

data class Facilities(
    @Json(name = "wifi") val wifi: Boolean = false,
    @Json(name = "parking") val parking: Boolean = false,
    @Json(name = "ac") val ac: Boolean = false,
    @Json(name = "hotWater") val hotWater: Boolean = false,
    @Json(name = "roomService") val roomService: Boolean = false,
    @Json(name = "laundry") val laundry: Boolean = false,
    @Json(name = "cctv") val cctv: Boolean = false,
    @Json(name = "security") val security: Boolean = false,
    @Json(name = "restaurant") val restaurant: Boolean = false,
    @Json(name = "templeView") val templeView: Boolean = false
) {
    val availableFacilities: List<String>
        get() = buildList {
            if (wifi) add("WiFi")
            if (parking) add("Parking")
            if (ac) add("AC")
            if (hotWater) add("Hot Water")
            if (roomService) add("Room Service")
            if (laundry) add("Laundry")
            if (cctv) add("CCTV")
            if (security) add("Security")
            if (restaurant) add("Restaurant")
            if (templeView) add("Temple View")
        }
}

data class Policies(
    @Json(name = "checkInTime") val checkInTime: String = "12:00",
    @Json(name = "checkOutTime") val checkOutTime: String = "11:00",
    @Json(name = "cancellationPolicy") val cancellationPolicy: String = "moderate",
    @Json(name = "advancePaymentPercentage") val advancePaymentPercentage: Int = 20,
    @Json(name = "allowPets") val allowPets: Boolean = false,
    @Json(name = "allowSmoking") val allowSmoking: Boolean = false
)

data class Pricing(
    @Json(name = "basePrice") val basePrice: Double = 0.0,
    @Json(name = "taxPercentage") val taxPercentage: Double = 18.0,
    @Json(name = "serviceChargePercentage") val serviceChargePercentage: Double = 0.0
)

// ---------------------------------------------------------------------------
// Room categories / inventory
// ---------------------------------------------------------------------------

data class RoomCategory(
    @Json(name = "_id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "description") val description: String? = null,
    @Json(name = "pricing") val pricing: RoomCategoryPricing? = null,
    @Json(name = "basePrice") val basePrice: Double = 0.0,
    @Json(name = "weekendPrice") val weekendPrice: Double = 0.0,
    @Json(name = "holidayPrice") val holidayPrice: Double = 0.0,
    @Json(name = "capacity") val capacity: RoomCategoryCapacity? = null,
    @Json(name = "maxOccupancy") val maxOccupancy: Int = 0,
    @Json(name = "totalRooms") val totalRooms: Int = 0,
    @Json(name = "type") val type: String = "double",
    @Json(name = "acType") val acType: String = "ac",
    @Json(name = "amenities") val amenities: RoomCategoryAmenities? = null,
    @Json(name = "amenitiesList") val amenitiesList: List<String> = emptyList(),
    @Json(name = "images") val images: List<RoomCategoryImage> = emptyList(),
    @Json(name = "bedType") val bedType: String = "double",
    @Json(name = "roomSize") val roomSize: Int? = null,
    @Json(name = "isActive") val isActive: Boolean = true,
    @Json(name = "displayOrder") val displayOrder: Int = 0
) {
    val effectiveBasePrice: Double
        get() = pricing?.basePrice ?: basePrice

    val effectiveWeekendPrice: Double
        get() = pricing?.weekendPrice ?: weekendPrice

    val effectiveHolidayPrice: Double
        get() = pricing?.holidayPrice ?: holidayPrice

    val effectiveMaxOccupancy: Int
        get() = capacity?.maxOccupancy ?: maxOccupancy

    val effectiveAmenities: List<String>
        get() = amenitiesList.ifEmpty { amenities?.toAmenitiesList() ?: emptyList() }
}

fun RoomCategoryAmenities.toAmenitiesList(): List<String> {
    return buildList {
        if (wifi) add("WiFi")
        if (ac) add("AC")
        if (hotWater) add("Hot Water")
        if (tv) add("TV")
        if (fan) add("Fan")
        if (attachedBathroom) add("Attached Bathroom")
        if (wardrobe) add("Wardrobe")
        if (dressingTable) add("Dressing Table")
        if (balcony) add("Balcony")
        if (window) add("Window")
        if (intercom) add("Intercom")
        if (safe) add("Safe")
        if (miniFridge) add("Mini Fridge")
        if (teaCoffeeMaker) add("Tea/Coffee Maker")
        addAll(other)
    }
}

data class RoomCategoryPricing(
    @Json(name = "basePrice") val basePrice: Double = 0.0,
    @Json(name = "weekendPrice") val weekendPrice: Double = 0.0,
    @Json(name = "holidayPrice") val holidayPrice: Double = 0.0,
    @Json(name = "currency") val currency: String = "INR",
    @Json(name = "taxInclusive") val taxInclusive: Boolean = true
)

data class RoomCategoryCapacity(
    @Json(name = "adults") val adults: Int = 2,
    @Json(name = "children") val children: Int = 0,
    @Json(name = "maxOccupancy") val maxOccupancy: Int = 2
)

data class RoomCategoryAmenities(
    @Json(name = "bedType") val bedType: String = "double",
    @Json(name = "bedCount") val bedCount: Int = 1,
    @Json(name = "attachedBathroom") val attachedBathroom: Boolean = true,
    @Json(name = "hotWater") val hotWater: Boolean = true,
    @Json(name = "tv") val tv: Boolean = false,
    @Json(name = "wifi") val wifi: Boolean = false,
    @Json(name = "ac") val ac: Boolean = false,
    @Json(name = "fan") val fan: Boolean = true,
    @Json(name = "wardrobe") val wardrobe: Boolean = true,
    @Json(name = "dressingTable") val dressingTable: Boolean = false,
    @Json(name = "balcony") val balcony: Boolean = false,
    @Json(name = "window") val window: Boolean = true,
    @Json(name = "intercom") val intercom: Boolean = false,
    @Json(name = "safe") val safe: Boolean = false,
    @Json(name = "miniFridge") val miniFridge: Boolean = false,
    @Json(name = "teaCoffeeMaker") val teaCoffeeMaker: Boolean = false,
    @Json(name = "other") val other: List<String> = emptyList()
)

data class RoomCategoryImage(
    @Json(name = "url") val url: String = "",
    @Json(name = "caption") val caption: String? = null,
    @Json(name = "isPrimary") val isPrimary: Boolean = false,
    @Json(name = "order") val order: Int = 0
)

data class RoomInventory(
    @Json(name = "_id") val id: String = "",
    @Json(name = "lodgeId") val lodgeId: String = "",
    @Json(name = "roomCategoryId") val roomCategoryId: String = "",
    @Json(name = "date") val date: String = "",
    @Json(name = "totalRooms") val totalRooms: Int = 0,
    @Json(name = "availableRooms") val availableRooms: Int = 0,
    @Json(name = "blockedRooms") val blockedRooms: Int = 0,
    @Json(name = "isClosed") val isClosed: Boolean = false,
    @Json(name = "priceSnapshot") val priceSnapshot: PriceSnapshot? = null
)

data class PriceSnapshot(
    @Json(name = "basePrice") val basePrice: Double = 0.0,
    @Json(name = "taxPercentage") val taxPercentage: Double = 0.0,
    @Json(name = "serviceChargePercentage") val serviceChargePercentage: Double = 0.0
)

data class AvailableRoomApi(
    @Json(name = "_id") val id: String = "",
    @Json(name = "number") val number: String = "",
    @Json(name = "floor") val floor: Int = 0,
    @Json(name = "isAvailable") val isAvailable: Boolean = true,
    @Json(name = "features") val features: List<String> = emptyList()
)

data class AvailableRoomApiResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "message") val message: String? = null,
    @Json(name = "data") val data: List<AvailableRoomApi>? = null
)

data class AvailabilityResponse(
    @Json(name = "available") val available: Boolean = false,
    @Json(name = "availableRooms") val availableRooms: Int = 0,
    @Json(name = "totalRooms") val totalRooms: Int = 0,
    @Json(name = "pricePerNight") val pricePerNight: Double = 0.0,
    @Json(name = "totalPrice") val totalPrice: Double = 0.0,
    @Json(name = "isAvailable") val isAvailable: Boolean? = null,
    @Json(name = "nights") val nights: Int = 0
) {
    val isBookable: Boolean get() = available || (isAvailable == true)
}

// ---------------------------------------------------------------------------
// Booking
// ---------------------------------------------------------------------------

data class Booking(
    @Json(name = "_id") val id: String = "",
    /** POST /bookings returns the identifier as `id` instead of Mongo's `_id`. */
    @Json(name = "id") val apiId: String? = null,
    @Json(name = "bookingId") val bookingNumber: String = "",
    @Json(name = "lodge") val lodge: Lodge? = null,
    @Json(name = "roomCategory") val roomCategory: RoomCategory? = null,
    @Json(name = "checkInDate") val checkInDate: String = "",
    @Json(name = "checkOutDate") val checkOutDate: String = "",
    @Json(name = "nights") val nights: Int = 1,
    @Json(name = "guests") val guests: BookingGuests? = null,
    @Json(name = "rooms") val rooms: Int = 1,
    @Json(name = "status") val status: String = "pending",
    @Json(name = "pricing") val pricing: BookingPricing = BookingPricing(),
    @Json(name = "payment") val payment: PaymentInfo? = null,
    @Json(name = "specialRequests") val specialRequests: String? = null,
    @Json(name = "contactPhone") val contactPhone: String? = null,
    @Json(name = "contactEmail") val contactEmail: String? = null,
    @Json(name = "cancellation") val cancellation: CancellationInfo? = null,
    @Json(name = "createdAt") val createdAt: String = "",
    @Json(name = "updatedAt") val updatedAt: String = "",
    @Json(name = "expiresAt") val expiresAt: String? = null
) {
    val lodgeId: String get() = lodge?.id ?: ""
    val lodgeName: String get() = lodge?.name ?: ""
    val lodgeAddress: String get() = lodge?.address?.fullAddress ?: ""
    val roomCategoryId: String get() = roomCategory?.id ?: ""
    val roomCategoryName: String get() = roomCategory?.name ?: ""
    val guestCount: Int get() = guests?.total ?: 0
    val cancellationReason: String? get() = cancellation?.reason

    val isUpcoming: Boolean
        get() = status in listOf("confirmed", "pending_payment", "pending_verification", "pending")

    val canCancel: Boolean
        get() = status in listOf("confirmed", "pending_payment", "pending_verification", "pending")
}

data class BookingGuests(
    @Json(name = "adults") val adults: Int = 0,
    @Json(name = "children") val children: Int = 0,
    @Json(name = "total") val total: Int = 0
)

data class CancellationInfo(
    @Json(name = "refundAmount") val refundAmount: Double = 0.0,
    @Json(name = "reason") val reason: String? = null,
    @Json(name = "cancelledAt") val cancelledAt: String? = null
)

data class BookingPricing(
    @Json(name = "basePrice") val basePrice: Double = 0.0,
    @Json(name = "totalRoomCharges") val totalRoomCharges: Double = 0.0,
    @Json(name = "taxAmount") val taxAmount: Double = 0.0,
    @Json(name = "serviceChargeAmount") val serviceChargeAmount: Double = 0.0,
    @Json(name = "discountAmount") val discountAmount: Double = 0.0,
    @Json(name = "advancePercentage") val advancePercentage: Int = 20,
    @Json(name = "advanceAmount") val advanceAmount: Double = 0.0,
    @Json(name = "remainingAmount") val remainingAmount: Double = 0.0,
    @Json(name = "totalAmount") val totalAmount: Double = 0.0,
    @Json(name = "currency") val currency: String = "INR"
)

data class PaymentInfo(
    @Json(name = "paymentId") val paymentId: String? = null,
    @Json(name = "amount") val amount: Double = 0.0,
    @Json(name = "paymentMethod") val paymentMethod: String? = null,
    @Json(name = "status") val status: String = "",
    @Json(name = "upi") val upi: UpiInfo? = null,
    @Json(name = "screenshot") val screenshot: ScreenshotInfo? = null,
    @Json(name = "transactionId") val transactionId: String? = null,
    @Json(name = "paidAt") val paidAt: String? = null,
    @Json(name = "verifiedAt") val verifiedAt: String? = null
) {
    val effectiveTransactionId: String? get() = transactionId ?: upi?.transactionRef
    val method: String get() = paymentMethod ?: "upi"
    val upiId: String? get() = upi?.vpa
    val screenshotUrl: String? get() = screenshot?.url
}

data class UpiInfo(
    @Json(name = "vpa") val vpa: String? = null,
    @Json(name = "transactionRef") val transactionRef: String? = null,
    @Json(name = "payerName") val payerName: String? = null,
    @Json(name = "qrCodeUrl") val qrCodeUrl: String? = null
)

data class ScreenshotInfo(
    @Json(name = "url") val url: String? = null,
    @Json(name = "uploadedAt") val uploadedAt: String? = null
)

data class CreateBookingRequest(
    @Json(name = "lodgeId") val lodgeId: String,
    @Json(name = "roomCategoryId") val roomCategoryId: String,
    @Json(name = "checkInDate") val checkInDate: String,
    @Json(name = "checkOutDate") val checkOutDate: String,
    @Json(name = "guests") val guests: GuestInfo,
    @Json(name = "rooms") val rooms: Int = 1,
    @Json(name = "customerName") val customerName: String,
    @Json(name = "customerPhone") val customerPhone: String,
    @Json(name = "customerEmail") val customerEmail: String? = null,
    @Json(name = "specialRequests") val specialRequests: String? = null,
    @Json(name = "paymentMethod") val paymentMethod: String = "upi"
)

data class GuestInfo(
    @Json(name = "adults") val adults: Int,
    @Json(name = "children") val children: Int = 0
)

data class CancelBookingRequest(
    @Json(name = "reason") val reason: String
)

data class VerifyPaymentRequest(
    @Json(name = "screenshot") val screenshot: String? = null,
    @Json(name = "transactionId") val transactionId: String? = null
)

// ---------------------------------------------------------------------------
// Payments
// ---------------------------------------------------------------------------

data class PaymentOptions(
    @Json(name = "totalAmount") val totalAmount: Int = 0,
    @Json(name = "advanceAmount") val advanceAmount: Int = 0,
    @Json(name = "upiId") val upiId: String = "",
    @Json(name = "qrCodeUrl") val qrCodeUrl: String = "",
    @Json(name = "upiApps") val upiApps: List<UpiApp> = emptyList()
)

data class UpiApp(
    @Json(name = "name") val name: String = "",
    @Json(name = "icon") val icon: String = ""
)

data class PaymentResponse(
    @Json(name = "paymentId") val paymentId: String = "",
    @Json(name = "status") val status: String = "",
    @Json(name = "message") val message: String = ""
)

/** POST /payments/booking/{bookingId}/gateway-order */
data class GatewayOrder(
    @Json(name = "provider") val provider: String = "",
    @Json(name = "keyId") val keyId: String = "",
    @Json(name = "orderId") val orderId: String = "",
    @Json(name = "amount") val amount: Int = 0,
    @Json(name = "advanceAmount") val advanceAmount: Int = 0,
    @Json(name = "currency") val currency: String = "INR",
    @Json(name = "bookingId") val bookingId: String = "",
    @Json(name = "prefill") val prefill: GatewayPrefill? = null
)

data class GatewayPrefill(
    @Json(name = "name") val name: String? = null,
    @Json(name = "contact") val contact: String? = null
)

/** POST /payments/gateway/verify */
data class GatewayVerifyRequest(
    @Json(name = "razorpay_order_id") val orderId: String,
    @Json(name = "razorpay_payment_id") val paymentId: String,
    @Json(name = "razorpay_signature") val signature: String
)

data class GatewayVerifyResult(
    @Json(name = "paymentStatus") val paymentStatus: String = "",
    @Json(name = "booking") val booking: GatewayBooking? = null
)

data class GatewayBooking(
    @Json(name = "bookingId") val bookingId: String = "",
    @Json(name = "status") val status: String = ""
)

/** GET /payments/booking/{bookingId}/status */
data class GatewayStatus(
    @Json(name = "paymentStatus") val paymentStatus: String = "",
    @Json(name = "gatewayStatus") val gatewayStatus: String? = null,
    @Json(name = "failureReason") val failureReason: String? = null,
    @Json(name = "advanceAmount") val advanceAmount: Int = 0,
    @Json(name = "bookingStatus") val bookingStatus: String = "",
    @Json(name = "paid") val paid: Boolean = false
)

// ---------------------------------------------------------------------------
// Reviews
// ---------------------------------------------------------------------------

data class Review(
    @Json(name = "_id") val id: String = "",
    @Json(name = "bookingId") val bookingId: String? = null,
    @Json(name = "booking") val booking: Any? = null,
    @Json(name = "customer") val customer: Any? = null,
    @Json(name = "customerName") val customerNameRaw: String? = null,
    @Json(name = "rating") val rating: Int = 0,
    @Json(name = "title") val title: String? = null,
    @Json(name = "comment") val comment: String = "",
    @Json(name = "images") val images: List<ReviewImage> = emptyList(),
    @Json(name = "createdAt") val createdAt: String = ""
) {
    val customerId: String
        get() = when (val c = customer) {
            is String -> c
            is Map<*, *> -> c["_id"]?.toString() ?: c["id"]?.toString() ?: ""
            else -> ""
        }

    val customerName: String
        get() = customerNameRaw
            ?: (customer as? Map<*, *>)?.get("fullName")?.toString()
            ?: "Guest"

    val imageUrls: List<String> get() = images.mapNotNull { it.url }
}

data class ReviewImage(
    @Json(name = "url") val url: String? = null
)

data class ReviewStats(
    @Json(name = "averageRating") val averageRating: Double = 0.0,
    @Json(name = "totalReviews") val totalReviews: Int = 0,
    @Json(name = "ratingDistribution") val ratingDistribution: Map<String, Int> = emptyMap(),
    @Json(name = "detailedAverages") val detailedAverages: Map<String, Double> = emptyMap()
)

data class CreateReviewRequest(
    @Json(name = "bookingId") val bookingId: String,
    @Json(name = "rating") val rating: Int,
    @Json(name = "comment") val comment: String,
    @Json(name = "images") val images: List<String> = emptyList()
)

// ---------------------------------------------------------------------------
// Notifications
// ---------------------------------------------------------------------------

data class Notification(
    @Json(name = "_id") val id: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "message") val message: String = "",
    @Json(name = "type") val type: String = "",
    @Json(name = "isRead") val isRead: Boolean = false,
    @Json(name = "readAt") val readAt: String? = null,
    @Json(name = "createdAt") val createdAt: String = ""
) {
    val read: Boolean get() = isRead || readAt != null
}

// ---------------------------------------------------------------------------
// Transport
// ---------------------------------------------------------------------------

data class TransportRequest(
    @Json(name = "_id") val id: String = "",
    @Json(name = "requestId") val requestId: String = "",
    @Json(name = "vehicleType") val vehicleType: String = "auto",
    @Json(name = "passengers") val passengers: Int = 1,
    @Json(name = "pickupLocation") val pickupLocation: String = "",
    @Json(name = "destination") val destination: String = "",
    @Json(name = "travelTime") val travelTime: String = "",
    @Json(name = "preferredDateTime") val preferredDateTime: String? = null,
    @Json(name = "contactPhone") val contactPhone: String = "",
    @Json(name = "status") val status: String = "pending",
    @Json(name = "createdAt") val createdAt: String = ""
)

data class CreateTransportRequest(
    @Json(name = "vehicleType") val vehicleType: String,
    @Json(name = "passengers") val passengers: Int,
    @Json(name = "pickupLocation") val pickupLocation: String,
    @Json(name = "destination") val destination: String,
    @Json(name = "travelTime") val travelTime: String,
    @Json(name = "contactPhone") val contactPhone: String,
    @Json(name = "specialInstructions") val specialInstructions: String? = null
)

data class TransportRequestResponseData(
    @Json(name = "requestId") val requestId: String = "",
    @Json(name = "status") val status: String = "",
    @Json(name = "message") val message: String = "",
    @Json(name = "estimatedCallbackTime") val estimatedCallbackTime: String = ""
)

data class TransportRequestResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "message") val message: String? = null,
    @Json(name = "data") val data: TransportRequestResponseData? = null
)

// ---------------------------------------------------------------------------
// Misc
// ---------------------------------------------------------------------------

data class UpdateProfileRequest(
    @Json(name = "fullName") val fullName: String? = null,
    @Json(name = "email") val email: String? = null,
    @Json(name = "avatar") val avatar: String? = null
)

/**
 * Envelope body for endpoints that only return `{ success, message }`.
 * Moshi cannot build a converter for `ApiResponse<Unit>`, which made every
 * such call fail before it left the device, so those endpoints use this type.
 */
data class SimpleResponse(
    @Json(name = "message") val message: String? = null
)

/** PUT /auth/change-password */
data class ChangePasswordRequest(
    @Json(name = "currentPassword") val currentPassword: String,
    @Json(name = "newPassword") val newPassword: String
)

data class UploadResponse(
    @Json(name = "url") val url: String = "",
    @Json(name = "fileName") val fileName: String = ""
)

/**
 * GET /settings/public only exposes the platform configuration sections that the
 * public apps need. Older fields are kept with defaults so the app never fails to
 * parse when the admin has not filled a section in.
 */
data class AppSettings(
    @Json(name = "platformName") val platformName: String = "Yadadri Stay",
    @Json(name = "platformTagline") val platformTagline: String = "Book your stay near Yadadri Temple",
    @Json(name = "supportEmail") val supportEmail: String = "support@yadadristay.com",
    @Json(name = "supportPhone") val supportPhone: String = "",
    @Json(name = "defaultCommissionRate") val defaultCommissionRate: Int = 10,
    @Json(name = "taxPercentage") val taxPercentage: Double = 18.0,
    @Json(name = "platformFeePercentage") val platformFeePercentage: Double = 0.0,
    @Json(name = "supportedLanguages") val supportedLanguages: List<String> = listOf("en", "hi", "te"),
    @Json(name = "defaultLanguage") val defaultLanguage: String = "en",
    @Json(name = "defaultCurrency") val defaultCurrency: String = "INR"
)

data class LodgeSearchRequest(
    @Json(name = "checkIn") val checkIn: String,
    @Json(name = "checkOut") val checkOut: String,
    @Json(name = "guests") val guests: Int = 1,
    @Json(name = "rooms") val rooms: Int = 1,
    @Json(name = "query") val query: String? = null,
    @Json(name = "city") val city: String? = null,
    @Json(name = "minPrice") val minPrice: Double? = null,
    @Json(name = "maxPrice") val maxPrice: Double? = null,
    @Json(name = "minRating") val minRating: Double? = null,
    @Json(name = "amenities") val amenities: List<String> = emptyList(),
    @Json(name = "roomType") val roomType: String? = null,
    @Json(name = "sortBy") val sortBy: String = "relevance",
    @Json(name = "page") val page: Int = 1,
    @Json(name = "limit") val limit: Int = 20
)
