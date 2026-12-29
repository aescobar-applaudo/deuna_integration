package ui

import android.content.Context
import android.util.Log
import com.deuna.maven.DeunaSDK
import com.deuna.maven.shared.ElementsCallbacks
import com.deuna.maven.shared.Json
import com.deuna.maven.shared.OnSuccess
import com.deuna.maven.shared.domain.UserInfo
import com.deuna.maven.widgets.configuration.ElementsWidgetConfiguration
import com.example.deuna_integration.BuildConfig

/**
 * Builder for ElementsWidgetConfiguration that handles conditional user authentication
 *
 * Usage:
 * - For authenticated users: DeunaWidgetConfigBuilder(deunaSDK, orderToken)
 *                              .withUserToken(userToken)
 *                              .withCallbacks(callbacks)
 *                              .build()
 *
 * - For anonymous users: DeunaWidgetConfigBuilder(deunaSDK, orderToken)
 *                          .withUserInfo(userInfo)
 *                          .withCallbacks(callbacks)
 *                          .build()
 */
class DeunaWidgetConfigBuilder(
    private val deunaSDK: DeunaSDK,
    private val orderToken: String
) {
    private var userToken: String? = null
    private var userInfo: UserInfo? = null
    private var callbacks: ElementsCallbacks? = null
    private var behavior: Map<String, Any> = emptyMap()

    /**
     * Set user token for authenticated users (mutually exclusive with userInfo)
     */
    fun withUserToken(token: String?): DeunaWidgetConfigBuilder {
        this.userToken = token?.takeIf { it.isNotEmpty() }
        return this
    }

    /**
     * Set user info for anonymous users (mutually exclusive with userToken)
     */
    fun withUserInfo(info: UserInfo?): DeunaWidgetConfigBuilder {
        this.userInfo = info
        return this
    }

    /**
     * Set callbacks for widget events
     */
    fun withCallbacks(callbacks: ElementsCallbacks?): DeunaWidgetConfigBuilder {
        this.callbacks = callbacks
        return this
    }

    /**
     * Set widget behavior configuration
     */
    fun withBehavior(behavior: Map<String, Any>): DeunaWidgetConfigBuilder {
        this.behavior = behavior
        return this
    }

    /**
     * Build the configuration with smart defaults
     */
    fun build(): ElementsWidgetConfiguration {
        // Ensure mutual exclusivity: only use userToken if userToken is provided and not empty
        // Otherwise use userInfo
        val finalUserToken = userToken?.takeIf { it.isNotEmpty() }
        val finalUserInfo = if (finalUserToken == null) userInfo else null

        return ElementsWidgetConfiguration(
            sdkInstance = deunaSDK,
            hidePayButton = true,
            orderToken = orderToken,
            domain = BuildConfig.DEUNA_DOMAIN,
            userToken = finalUserToken,
            userInfo = finalUserInfo,
            callbacks = callbacks ?: createDefaultCallbacks(),
            behavior = behavior.ifEmpty { getDefaultBehavior() }
        )
    }

    private fun createDefaultCallbacks(): ElementsCallbacks {
        return ElementsCallbacks().apply {
            onEventDispatch = { event, data ->
                Log.d("DeunaWidget", "Event: $event data: $data")
            }
            onSuccess = { data: Map<String, Any> ->
                Log.d("DeunaWidget", "Success: ${data["payment"]}")
            } as OnSuccess<Json>?
            onError = { error ->
                Log.e("DeunaWidget", "Error: $error")
            }
        }
    }

    private fun getDefaultBehavior(): Map<String, Any> {
        return mapOf(
            "paymentMethods" to mapOf(
                "creditCard" to mapOf(
                    "splitPayments" to mapOf("maxCards" to 2)
                )
            )
        )
    }
}

