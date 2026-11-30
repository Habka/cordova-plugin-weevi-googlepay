package com.weevi.googlepay;

import android.app.Activity;
import android.content.Intent;

import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.Status;
import com.google.android.gms.wallet.AutoResolveHelper;
import com.google.android.gms.wallet.IsReadyToPayRequest;
import com.google.android.gms.wallet.PaymentData;
import com.google.android.gms.wallet.PaymentDataRequest;
import com.google.android.gms.wallet.PaymentsClient;
import com.google.android.gms.wallet.Wallet;
import com.google.android.gms.wallet.WalletConstants;

import org.apache.cordova.CallbackContext;
import org.apache.cordova.CordovaPlugin;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * WO-5441: Google Pay API for Weevi apps. The JavaScript side builds the IsReadyToPayRequest /
 * PaymentDataRequest JSON (the same objects the website passes to pay.js) and the environment
 * ("TEST" / "PRODUCTION"); this class only runs them and returns the PaymentData JSON.
 */
public class WeeviGooglePay extends CordovaPlugin {

    private static final int LOAD_PAYMENT_DATA_REQUEST_CODE = 5441;

    private CallbackContext paymentCallback;

    @Override
    public boolean execute(String action, JSONArray args, CallbackContext callbackContext) throws JSONException {
        if ("isReadyToPay".equals(action)) {
            isReadyToPay(args.getString(0), args.optString(1, "TEST"), callbackContext);
            return true;
        }
        if ("loadPaymentData".equals(action)) {
            loadPaymentData(args.getString(0), args.optString(1, "TEST"), callbackContext);
            return true;
        }
        return false;
    }

    private PaymentsClient client(String environment) {
        int env = "PRODUCTION".equalsIgnoreCase(environment)
                ? WalletConstants.ENVIRONMENT_PRODUCTION
                : WalletConstants.ENVIRONMENT_TEST;
        Wallet.WalletOptions options = new Wallet.WalletOptions.Builder().setEnvironment(env).build();
        return Wallet.getPaymentsClient(cordova.getActivity(), options);
    }

    private void isReadyToPay(String requestJson, String environment, CallbackContext callbackContext) {
        try {
            IsReadyToPayRequest request = IsReadyToPayRequest.fromJson(requestJson);
            client(environment).isReadyToPay(request).addOnCompleteListener(cordova.getActivity(), task -> {
                if (task.isSuccessful()) {
                    callbackContext.success(Boolean.TRUE.equals(task.getResult()) ? "true" : "false");
                } else {
                    Exception e = task.getException();
                    callbackContext.error(error("ERROR", e == null ? "isReadyToPay failed" : e.getMessage()));
                }
            });
        } catch (Exception e) {
            callbackContext.error(error("ERROR", e.getMessage()));
        }
    }

    private void loadPaymentData(String requestJson, String environment, CallbackContext callbackContext) {
        try {
            PaymentDataRequest request = PaymentDataRequest.fromJson(requestJson);
            if (request == null) {
                callbackContext.error(error("ERROR", "Invalid PaymentDataRequest"));
                return;
            }
            if (paymentCallback != null) {
                paymentCallback.error(error("ERROR", "Replaced by a new Google Pay request"));
            }
            paymentCallback = callbackContext;
            cordova.setActivityResultCallback(this);
            Activity activity = cordova.getActivity();
            activity.runOnUiThread(() -> AutoResolveHelper.resolveTask(
                    client(environment).loadPaymentData(request), activity, LOAD_PAYMENT_DATA_REQUEST_CODE));
        } catch (Exception e) {
            paymentCallback = null;
            callbackContext.error(error("ERROR", e.getMessage()));
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != LOAD_PAYMENT_DATA_REQUEST_CODE || paymentCallback == null) {
            return;
        }
        CallbackContext callback = paymentCallback;
        paymentCallback = null;

        if (resultCode == Activity.RESULT_OK) {
            PaymentData paymentData = data == null ? null : PaymentData.getFromIntent(data);
            if (paymentData == null) {
                callback.error(error("ERROR", "No PaymentData returned"));
            } else {
                callback.success(paymentData.toJson());
            }
        } else if (resultCode == Activity.RESULT_CANCELED) {
            callback.error(error("CANCELED", "Payment cancelled"));
        } else {
            Status status = data == null ? null : AutoResolveHelper.getStatusFromIntent(data);
            callback.error(error("ERROR", status == null ? "Google Pay error " + resultCode
                    : status.getStatusCode() + " " + status.getStatusMessage()));
        }
    }

    private static JSONObject error(String statusCode, String message) {
        JSONObject json = new JSONObject();
        try {
            json.put("statusCode", statusCode);
            json.put("message", message == null ? "" : message);
        } catch (JSONException ignored) {
        }
        return json;
    }
}
