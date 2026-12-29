package ui

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.deuna.maven.DeunaSDK
import com.deuna.maven.ElementsWidgetExperience
import com.deuna.maven.initNextAction
import com.deuna.maven.shared.ElementsCallbacks
import com.deuna.maven.shared.Environment
import com.deuna.maven.shared.domain.UserInfo
import com.deuna.maven.web_views.deuna.DeunaWidget
import com.deuna.maven.web_views.deuna.extensions.build
import com.deuna.maven.web_views.deuna.extensions.isValid
import com.deuna.maven.web_views.deuna.extensions.submit
import com.deuna.maven.widgets.configuration.ElementsWidgetConfiguration
import com.deuna.maven.widgets.configuration.PaymentWidgetConfiguration
import com.deuna.maven.widgets.elements_widget.ElementsEvent
import com.deuna.maven.widgets.next_action.NextActionCallbacks
import com.deuna.maven.widgets.payment_widget.PaymentWidgetCallbacks
import com.example.deuna_integration.BuildConfig

class DeunaEmbededPayPalActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        // Implement your embedded Deuna payment UI here
        val orderToken = intent.getStringExtra("ORDER_TOKEN").orEmpty()
        val userToken = intent.getStringExtra("USER_TOKEN").orEmpty()

        setContent {

            val deunaSDK = DeunaSDK(
                environment = Environment.SANDBOX,
                //env variable
                publicApiKey = BuildConfig.DEUNA_PUBLIC_API_KEY
            )

            DeunaPayPalScreen(
                deunaSDK = deunaSDK,
                orderToken = orderToken,
                userToken = userToken,
                orderPrice = "6784.0",
                currencyCode = "MXN",
                onFinish = { finish() }

            )
        }
    }
}

@Composable
fun DeunaPayPalScreen(
    deunaSDK: DeunaSDK,
    orderToken: String,
    userToken: String,
    orderPrice: String,
    currencyCode: String,
    onFinish: () -> Unit = {}
){

    val deunaWidget = remember { mutableStateOf<DeunaWidget?>(null) }



    Column(modifier = Modifier.padding(16.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(800.dp)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    DeunaWidget(context).apply {
                        this.widgetConfiguration = PaymentWidgetConfiguration(
                            sdkInstance = deunaSDK,
                            hidePayButton = true,
                            orderToken = orderToken,
                            userToken = null, // For authenticated users
                            language = "en",

                            paymentMethods = listOf(
                                mapOf(
                                    "paymentMethod" to "wallet",
                                    "processors" to listOf("paypal_wallet"),
                                    "configuration" to mapOf(
                                        "flowType" to mapOf(
                                            "type" to "singleStep"
                                        ),
                                        "express" to false
                                    )
                                )
                            ),
                            callbacks = PaymentWidgetCallbacks().apply {
                                onEventDispatch = { event, data ->
                                    Log.d(
                                        "DEUNA_EVENT",
                                        """
                                             Event: $event
                                             Data: $data
                                             ---
                                             
                                             """.trimIndent()
                                    )
                                }
                                onSuccess = { data ->
                                    Log.d("DeunaWidget", "Success: ${data["metadata"]}")
                                    deunaWidget.value?.destroy()
                                    deunaSDK.close()
                                    onFinish()

                                }
                                onError = { error ->
                                    Log.e("DeunaWidget", "Error: $error")
                                }
                                onInstallmentSelected = { installmentData ->
                                    Log.d("DeunaWidget", "Installment selected: $installmentData")
                                }


                            },
//                            widgetExperience = ElementsWidgetExperience( // optional
//                                userExperience = ElementsWidgetExperience.UserExperience(
//                                    showSavedCardFlow = false,
//                                    defaultCardFlow = false
//                                )
//                            ),
                            //behavior =   mapOf("paymentMethods" to mapOf("flowType" to "twoStep"))
                        )

                        build()
                        deunaWidget.value = this
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                deunaWidget.value!!.isValid { it ->

                    Log.d("DeunaWidget", "Is form valid? $it")
                    if(it){
                        deunaWidget.value?.submit { result ->
                            Log.d(
                                "DeunaWidget",
                                "Submit result: ${result.status} - ${result.message}"

                            )
                        }
                    }

                }

            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Complete Payment")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            deunaWidget.value?.destroy()
            Log.d("DeunaWidget", "WebView resources cleaned up")
        }
    }
}