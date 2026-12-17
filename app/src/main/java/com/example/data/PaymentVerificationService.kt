package com.example.data

import com.example.BuildConfig
import com.example.model.WalletProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class VerifiedPaymentResult(
    val provider: WalletProvider,
    val transactionRef: String,
    val gatewayReferenceId: String,
    val confirmedAmountRs: Double
)

interface PaymentVerifier {
    suspend fun verifyPayment(
        provider: WalletProvider,
        transactionRef: String,
        expectedAmountRs: Double,
        useSandbox: Boolean
    ): Result<VerifiedPaymentResult>
}

class GatewayPaymentVerificationService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) : PaymentVerifier {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun verifyPayment(
        provider: WalletProvider,
        transactionRef: String,
        expectedAmountRs: Double,
        useSandbox: Boolean
    ): Result<VerifiedPaymentResult> = withContext(Dispatchers.IO) {
        val cleanedRef = transactionRef.trim()
        if (cleanedRef.length < 3) {
            return@withContext Result.failure(
                BusinessValidationException("Enter a valid ${provider.displayName} transaction ID / reference.")
            )
        }
        if (expectedAmountRs < 1.0 || expectedAmountRs > 100_000.0) {
            return@withContext Result.failure(
                BusinessValidationException("Enter an amount between Rs 1 and Rs 100,000.")
            )
        }

        try {
            when (provider) {
                WalletProvider.ESEWA -> verifyEsewa(cleanedRef, expectedAmountRs, useSandbox)
                WalletProvider.KHALTI -> verifyKhalti(cleanedRef, expectedAmountRs, useSandbox)
                WalletProvider.MYPAY -> verifyMyPay(cleanedRef, expectedAmountRs, useSandbox)
            }
        } catch (e: BusinessValidationException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(
                BusinessValidationException(
                    "Unable to reach ${provider.displayName} verification server: ${e.localizedMessage ?: "Network error"}"
                )
            )
        } catch (e: Exception) {
            Result.failure(
                BusinessValidationException(
                    "${provider.displayName} verification failed: ${e.localizedMessage ?: "Unexpected response"}"
                )
            )
        }
    }

    private fun verifyEsewa(
        transactionUuid: String,
        expectedAmountRs: Double,
        useSandbox: Boolean
    ): Result<VerifiedPaymentResult> {
        val productCode = BuildConfig.ESEWA_PRODUCT_CODE.trim()
        if (productCode.isEmpty() || productCode.startsWith("YOUR_")) {
            return Result.failure(
                BusinessValidationException(
                    "ESEWA_PRODUCT_CODE is not configured. Set it in the AI Studio Secrets panel to verify eSewa transactions."
                )
            )
        }

        val amountParam = if (expectedAmountRs % 1.0 == 0.0) {
            "%.0f".format(expectedAmountRs)
        } else {
            "%.2f".format(expectedAmountRs)
        }

        val baseUrl = if (useSandbox || productCode.equals("EPAYTEST", ignoreCase = true)) {
            "https://rc-epay.esewa.com.np/api/epay/transaction/status/"
        } else {
            "https://epay.esewa.com.np/api/epay/transaction/status/"
        }

        val url = baseUrl.toHttpUrl().newBuilder()
            .addQueryParameter("product_code", productCode)
            .addQueryParameter("total_amount", amountParam)
            .addQueryParameter("transaction_uuid", transactionUuid)
            .build()

        val request = Request.Builder()
            .url(url)
            .get()
            .addHeader("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(rawBody) }.getOrNull()
            if (!response.isSuccessful) {
                val serverMsg = json?.optString("error_message").orEmpty()
                    .ifBlank { json?.optString("message").orEmpty() }
                    .ifBlank { "HTTP ${response.code}" }
                return Result.failure(
                    BusinessValidationException("eSewa verification rejected: $serverMsg")
                )
            }
            if (json == null) {
                return Result.failure(
                    BusinessValidationException("Invalid response from eSewa verification server.")
                )
            }
            val status = json.optString("status", "")
            if (!status.equals("COMPLETE", ignoreCase = true)) {
                val displayStatus = status.ifBlank { "UNVERIFIED" }
                return Result.failure(
                    BusinessValidationException("eSewa transaction not completed (status: $displayStatus).")
                )
            }
            val totalStr = json.optString("total_amount", "").replace(",", "").trim()
            val confirmedAmount = totalStr.toDoubleOrNull() ?: expectedAmountRs
            if (confirmedAmount + 0.01 < expectedAmountRs) {
                return Result.failure(
                    BusinessValidationException(
                        "eSewa confirmed Rs ${"%.2f".format(confirmedAmount)}, which is less than Rs ${"%.2f".format(expectedAmountRs)}."
                    )
                )
            }
            val refId = json.optString("ref_id", "").ifBlank { transactionUuid }
            return Result.success(
                VerifiedPaymentResult(
                    provider = WalletProvider.ESEWA,
                    transactionRef = transactionUuid,
                    gatewayReferenceId = refId,
                    confirmedAmountRs = expectedAmountRs
                )
            )
        }
    }

    private fun verifyKhalti(
        pidx: String,
        expectedAmountRs: Double,
        useSandbox: Boolean
    ): Result<VerifiedPaymentResult> {
        val rawKey = BuildConfig.KHALTI_SECRET_KEY.trim()
        val secretKey = rawKey
            .removePrefix("Key ")
            .removePrefix("key ")
            .trim()
        if (secretKey.isEmpty() || secretKey.startsWith("YOUR_")) {
            return Result.failure(
                BusinessValidationException(
                    "KHALTI_SECRET_KEY is not configured. Set it in the AI Studio Secrets panel to verify Khalti transactions."
                )
            )
        }

        val url = if (useSandbox || secretKey.startsWith("test_", ignoreCase = true)) {
            "https://dev.khalti.com/api/v2/epayment/lookup/"
        } else {
            "https://khalti.com/api/v2/epayment/lookup/"
        }

        val payload = JSONObject().apply {
            put("pidx", pidx)
        }.toString()

        val request = Request.Builder()
            .url(url)
            .post(payload.toRequestBody(jsonMediaType))
            .addHeader("Authorization", "Key $secretKey")
            .addHeader("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(rawBody) }.getOrNull()
            if (!response.isSuccessful) {
                val serverMsg = json?.optString("detail").orEmpty()
                    .ifBlank { json?.optString("error_key").orEmpty() }
                    .ifBlank { "HTTP ${response.code}" }
                return Result.failure(
                    BusinessValidationException("Khalti verification rejected: $serverMsg")
                )
            }
            if (json == null) {
                return Result.failure(
                    BusinessValidationException("Invalid response from Khalti lookup server.")
                )
            }
            if (json.optBoolean("refunded", false)) {
                return Result.failure(
                    BusinessValidationException("Khalti transaction has been refunded and cannot be credited.")
                )
            }
            val returnedPidx = json.optString("pidx", "").trim()
            if (returnedPidx.isNotBlank() && !returnedPidx.equals(pidx, ignoreCase = true)) {
                return Result.failure(
                    BusinessValidationException("Khalti PIDX mismatch from server response.")
                )
            }
            val status = json.optString("status", "")
            if (!status.equals("Completed", ignoreCase = true)) {
                val displayStatus = status.ifBlank { "UNVERIFIED" }
                return Result.failure(
                    BusinessValidationException("Khalti transaction not completed (status: $displayStatus).")
                )
            }
            val paisa = json.optLong("total_amount", -1L)
            val confirmedRs = if (paisa > 0L) {
                val rs = paisa / 100.0
                if (rs + 0.01 < expectedAmountRs) {
                    return Result.failure(
                        BusinessValidationException(
                            "Khalti confirmed Rs ${"%.2f".format(rs)}, which is less than Rs ${"%.2f".format(expectedAmountRs)}."
                        )
                    )
                }
                rs
            } else {
                expectedAmountRs
            }
            val txId = json.optString("transaction_id", "").ifBlank { pidx }
            return Result.success(
                VerifiedPaymentResult(
                    provider = WalletProvider.KHALTI,
                    transactionRef = pidx,
                    gatewayReferenceId = txId,
                    confirmedAmountRs = confirmedRs
                )
            )
        }
    }

    private fun verifyMyPay(
        merchantTransactionId: String,
        expectedAmountRs: Double,
        useSandbox: Boolean
    ): Result<VerifiedPaymentResult> {
        val apiKey = BuildConfig.MYPAY_API_KEY.trim()
        if (apiKey.isEmpty() || apiKey.startsWith("YOUR_")) {
            return Result.failure(
                BusinessValidationException(
                    "MYPAY_API_KEY is not configured. Set it in the AI Studio Secrets panel to verify MyPay transactions."
                )
            )
        }

        val url = if (useSandbox) {
            "https://stagingapi1.mypay.com.np/api/use-mypay-payments-status"
        } else {
            "https://smartcardapi.mypay.com.np/api/use-mypay-payments-status"
        }

        val payload = JSONObject().apply {
            put("MerchantTransactionId", merchantTransactionId)
        }.toString()

        val request = Request.Builder()
            .url(url)
            .post(payload.toRequestBody(jsonMediaType))
            .addHeader("API_KEY", apiKey)
            .addHeader("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(rawBody) }.getOrNull()
            if (!response.isSuccessful) {
                val serverMsg = json?.optString("Message").orEmpty()
                    .ifBlank { json?.optString("responseMessage").orEmpty() }
                    .ifBlank { "HTTP ${response.code}" }
                return Result.failure(
                    BusinessValidationException("MyPay verification rejected: $serverMsg")
                )
            }
            if (json == null) {
                return Result.failure(
                    BusinessValidationException("Invalid response from MyPay status server.")
                )
            }
            val returnedMerchantTx = json.optString("MerchantTransactionId", "").trim()
            if (returnedMerchantTx.isNotBlank() &&
                !returnedMerchantTx.equals(merchantTransactionId, ignoreCase = true)
            ) {
                return Result.failure(
                    BusinessValidationException("MyPay MerchantTransactionId mismatch from server response.")
                )
            }
            val apiStatusOk = json.optBoolean("status", false)
            val statusCode = json.optInt("Status", -1)
            if (!apiStatusOk || statusCode != 1) {
                val statusLabel = when (statusCode) {
                    2 -> "Failed"
                    3 -> "Cancelled"
                    5 -> "Awaiting Payment"
                    else -> "Status $statusCode"
                }
                val remarks = json.optString("Remarks", "").ifBlank {
                    json.optString("responseMessage", "").ifBlank {
                        json.optString("Message", statusLabel)
                    }
                }
                return Result.failure(
                    BusinessValidationException("MyPay transaction not completed ($statusLabel): $remarks")
                )
            }

            val parsedAmount = listOf("Amount", "TotalAmount", "TransactionAmount", "NetAmount")
                .firstNotNullOfOrNull { key ->
                    if (json.has(key) && !json.isNull(key)) {
                        json.optString(key, "").replace(",", "").trim().toDoubleOrNull()
                            ?: json.optDouble(key, -1.0).takeIf { !it.isNaN() && it > 0.0 }
                    } else null
                }
            val confirmedRs = if (parsedAmount != null && parsedAmount > 0.0) {
                if (parsedAmount + 0.01 < expectedAmountRs) {
                    return Result.failure(
                        BusinessValidationException(
                            "MyPay confirmed Rs ${"%.2f".format(parsedAmount)}, which is less than Rs ${"%.2f".format(expectedAmountRs)}."
                        )
                    )
                }
                parsedAmount
            } else {
                expectedAmountRs
            }

            val trackerId = json.optString("TrackerId", "").ifBlank { merchantTransactionId }
            return Result.success(
                VerifiedPaymentResult(
                    provider = WalletProvider.MYPAY,
                    transactionRef = merchantTransactionId,
                    gatewayReferenceId = trackerId,
                    confirmedAmountRs = confirmedRs
                )
            )
        }
    }
}
