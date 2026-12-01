package com.nyp.scaffoldingapp.data

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

// keep the money in cents so the discount does not have weird decimal values
fun moneyCents(price: Double): Int = (price * 100).roundToInt()
fun moneyText(cents: Int): String = "$" + String.format("%.2f", cents / 100.0)

fun isPromotionActive(promotion: ApiPromotion, today: LocalDate = LocalDate.now(ZoneId.of("Asia/Singapore"))): Boolean {
    return try {
        promotion.isActive && !today.isBefore(LocalDate.parse(promotion.startDate)) &&
            !today.isAfter(LocalDate.parse(promotion.endDate))
    } catch (e: java.time.format.DateTimeParseException) {
        false
    }
}

fun couponMatchesFood(coupon: ApiCoupon, food: ApiFood): Boolean {
    return (coupon.foodId == null || coupon.foodId == food.id) &&
        (coupon.categoryId == null || coupon.categoryId == food.categoryId)
}

fun couponMatchesOrder(coupon: ApiCoupon, restaurantId: Int?, mode: OrderMode?): Boolean {
    return (coupon.restaurantId == null || coupon.restaurantId == restaurantId) &&
        (coupon.orderType == "ALL" || coupon.orderType == mode?.name)
}

data class CouponResult(val discountCents: Int = 0, val message: String = "", val valid: Boolean = false)

// the old coupon discounted everything even when only one type of food was included
fun calculateCoupon(
    promotion: ApiPromotion?, cart: List<CartItem>, foods: List<ApiFood>,
    restaurantId: Int?, mode: OrderMode?,
    today: LocalDate = LocalDate.now(ZoneId.of("Asia/Singapore"))
): CouponResult {
    val coupon = promotion?.coupon ?: return CouponResult(message = "Coupon not found")
    if (!isPromotionActive(promotion, today)) return CouponResult(message = "This coupon is no longer available")
    if (restaurantId == null || mode == null) return CouponResult(message = "Choose an outlet and order method first")
    if (!couponMatchesOrder(coupon, restaurantId, mode)) return CouponResult(message = "Not valid for this outlet or order method")
    if (coupon.discountValue <= 0 || coupon.minimumSpendCents < 0 ||
        (coupon.maximumDiscountCents != null && coupon.maximumDiscountCents <= 0)) {
        return CouponResult(message = "Invalid coupon details")
    }
    val eligible = cart.filter { item -> foods.any { it.id == item.food.id && it.isActive && couponMatchesFood(coupon, it) } }
        .sumOf { moneyCents(it.food.price) * it.quantity }
    if (eligible <= 0) return CouponResult(message = "Add eligible food to use this coupon")
    if (eligible < coupon.minimumSpendCents) return CouponResult(message = "Add ${moneyText(coupon.minimumSpendCents - eligible)} more in eligible food")
    val discount = when (coupon.discountType) {
        "PERCENTAGE" -> (eligible.toLong() * coupon.discountValue / 100.0).roundToInt()
        "FIXED" -> coupon.discountValue
        else -> return CouponResult(message = "Unsupported discount type")
    }.coerceAtMost(eligible).coerceAtMost(coupon.maximumDiscountCents ?: eligible)
    if (discount <= 0) return CouponResult(message = "No discount available")
    return CouponResult(discount, "Coupon applied", true)
}
