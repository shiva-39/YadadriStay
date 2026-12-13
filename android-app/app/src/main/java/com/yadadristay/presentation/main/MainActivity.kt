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
        RazorpayCheckout.onError?.invoke(response ?: "The payment did not go through.")
    }
}
