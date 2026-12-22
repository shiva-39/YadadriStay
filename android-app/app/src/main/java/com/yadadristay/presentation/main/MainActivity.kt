package com.yadadristay.presentation.main

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import dagger.hilt.android.AndroidEntryPoint
import com.yadadristay.ui.theme.YadadriStay
import com.yadadristay.presentation.navigation.AppNavHost
import com.yadadristay.presentation.booking.RazorpayCheckout
import com.yadadristay.presentation.booking.RazorpayResult
import com.yadadristay.util.SyncMonitor

/**
 * The Razorpay checkout returns its result to the Activity that opened it,
 * so this Activity forwards the result to the pay screen.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity(), PaymentResultWithDataListener {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Loads the checkout resources early so the payment page opens faster.
        runCatching { Checkout.preload(applicationContext) }

        setContent {
            YadadriStay {
                AppNavHost()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        SyncMonitor.onAppForeground()
    }

    override fun onStop() {
        super.onStop()
        SyncMonitor.onAppBackground()
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        RazorpayCheckout.onSuccess?.invoke(
            RazorpayResult(
                paymentId = razorpayPaymentId,
                orderId = paymentData?.orderId,
                signature = paymentData?.signature
            )
        )
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        // The checkout sends a JSON blob. Show a plain sentence, and let the app
        // use its own message when the checkout has nothing readable.
        val description = runCatching {
            org.json.JSONObject(response.orEmpty())
                .optJSONObject("error")
                ?.optString("description")
                ?.takeIf { it.isNotBlank() && it != "undefined" }
        }.getOrNull()
        RazorpayCheckout.onError?.invoke(description)
    }
}
