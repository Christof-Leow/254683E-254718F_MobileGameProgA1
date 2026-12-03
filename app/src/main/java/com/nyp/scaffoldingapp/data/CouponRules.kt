package com.nyp.scaffoldingapp.data

import java.time.LocalDate
import java.time.ZoneId // for sg timezone
import kotlin.math.roundToInt

// convert money in cents so the discount does not have weird decimal values like .0000000004 (idk why)
fun moneyCents(price: Double): Int = (price * 100).roundToInt()
fun moneyText(cents: Int): String = "$" + String.format("%.2f", cents / 100.0) // convert cents into displayable price text

// check whether a promotion is active and within its dates
// if enabled promotion, today not before starting date, today not after end date, become true
fun isPromotionActive(promotion: ApiPromotion, today: LocalDate = LocalDate.now(ZoneId.of("Asia/Singapore"))): Boolean {
    return try {
        promotion.isActive && !today.isBefore(LocalDate.parse(promotion.startDate)) &&
            !today.isAfter(LocalDate.parse(promotion.endDate))
    } catch (e: java.time.format.DateTimeParseException) {
        false
    }
}

// check if food is eligible for a coupon
fun couponMatchesFood(coupon: ApiCoupon, food: ApiFood): Boolean {
    // either the coupon has no food restriction OR the food id matches
    return (coupon.foodId == null || coupon.foodId == food.id) &&
        (coupon.categoryId == null || coupon.categoryId == food.categoryId)
}

// check whether an outlet and order method qualify
fun couponMatchesOrder(coupon: ApiCoupon, restaurantId: Int?, mode: OrderMode?): Boolean {
    return (coupon.restaurantId == null || coupon.restaurantId == restaurantId) &&
        (coupon.orderType == "ALL" || coupon.orderType == mode?.name) // mode?.name? prevent from accessing .name if mode is null
}

// data class containing the result
data class CouponResult(val discountCents: Int = 0, val message: String = "", val valid: Boolean = false)

// the old coupon discounted everything even when only one type of food was included
// validate and calculate the discount
fun calculateCoupon(
    promotion: ApiPromotion?, cart: List<CartItem>, foods: List<ApiFood>,
    restaurantId: Int?, mode: OrderMode?,
    today: LocalDate = LocalDate.now(ZoneId.of("Asia/Singapore"))
): CouponResult {
    val coupon = promotion?.coupon ?: return CouponResult(message = "Coupon not found")
    if (!isPromotionActive(promotion, today)) return CouponResult(message = "This coupon is no longer available")
    if (restaurantId == null || mode == null) return CouponResult(message = "Choose an outlet and order method first")
    if (!couponMatchesOrder(coupon, restaurantId, mode)) return CouponResult(message = "Not valid for this outlet or order method")

    // if some stuff happen and SOMEHOW have negative discount or negative minimum spending
    if (coupon.discountValue <= 0 || coupon.minimumSpendCents < 0 ||
        (coupon.maximumDiscountCents != null && coupon.maximumDiscountCents <= 0)) {
        return CouponResult(message = "Invalid coupon details")
    }

    // filter = keep cart item eligble for the coupon, any() = check whether at least one matching food exist (return true if 1 item satisfy the condition)
    // sumOf = calculate the total amount of prices of those items
    val eligible = cart.filter { item -> foods.any { it.id == item.food.id && it.isActive && couponMatchesFood(coupon, it) } }
        .sumOf { moneyCents(it.food.price) * it.quantity }
    if (eligible <= 0) return CouponResult(message = "Add eligible food to use this coupon")
    if (eligible < coupon.minimumSpendCents) return CouponResult(message = "Add ${moneyText(coupon.minimumSpendCents - eligible)} more in eligible food")

    // coerceAtMost = limits a number to the maximum value
    val discount = when (coupon.discountType) {
        "PERCENTAGE" -> (eligible.toLong() * coupon.discountValue / 100.0).roundToInt()
        "FIXED" -> coupon.discountValue
        else -> return CouponResult(message = "Unsupported discount type")
    }.coerceAtMost(eligible).coerceAtMost(coupon.maximumDiscountCents ?: eligible)
    if (discount <= 0) return CouponResult(message = "No discount available") // might not need this anymore
    return CouponResult(discount, "Coupon applied", true)
}
