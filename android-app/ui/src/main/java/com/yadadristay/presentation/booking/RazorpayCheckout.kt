package com.yadadristay.presentation.booking

import android.app.Activity
import com.razorpay.Checkout
import org.json.JSONObject

/** What the checkout returns to the app. */
data class RazorpayResult(
    val paymentId: String?,
    val orderId: String?,
    val signature: String?
)

/**
 * Small bridge around the Razorpay Android checkout.
 *
 * The checkout sends its result to the Activity that opened it, so MainActivity
 * forwards the result here and the pay screen picks it up.
 */
object RazorpayCheckout {

    var onSuccess: ((RazorpayResult) -> Unit)? = null
    var onError: ((String?) -> Unit)? = null

    /**
     * Opens the checkout for an order. Returns false when the checkout could not start.
     */
    fun start(activity: Activity, checkout: GatewayCheckoutUiModel): Boolean {
        return try {
            val razorpay = Checkout()
            razorpay.setKeyID(checkout.keyId)

            val options = JSONObject().apply {
                put("name", "Yadadri Stay")
                put("description", checkout.description)
                put("order_id", checkout.orderId)
                put("currency", checkout.currency)
                put("amount", checkout.amountPaise)
                put("theme", JSONObject().put("color", "#0B6B3A"))
                put(
                    "retry",
                    JSONObject().apply {
                        put("enabled", true)
                        put("max_count", 3)
                    }
                )
                put(
                    "prefill",
                    JSONObject().apply {
                        if (checkout.customerName.isNotBlank()) put("name", checkout.customerName)
                        if (checkout.customerContact.isNotBlank()) put("contact", checkout.customerContact)
                    }
                )
                // The customer pays by UPI or a wallet; cards and net banking stay off.
                put(
                    "method",
                    JSONObject().apply {
                        put("upi", true)
                        put("wallet", true)
                        put("card", false)
                        put("netbanking", false)
                        put("emi", false)
                        put("paylater", false)
                    }
                )
            }

            razorpay.open(activity, options)
            true
        } catch (e: Exception) {
            false
        }
    }
}
