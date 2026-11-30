# cordova-plugin-weevi-googlepay

Google Pay API for Weevi Cordova apps (Android). The app's JavaScript builds the Google Pay request — the same
`IsReadyToPayRequest` / `PaymentDataRequest` JSON the website passes to `pay.js` — and this plugin runs it with
`play-services-wallet`.

## Install

```xml
<plugin name="cordova-plugin-weevi-googlepay" spec="https://github.com/Habka/cordova-plugin-weevi-googlepay.git" />
```

Optional: `--variable PLAY_SERVICES_WALLET_VERSION=19.4.0` (the default).

## API

`window.WeeviGooglePay`, environment `"TEST"` or `"PRODUCTION"`:

```js
WeeviGooglePay.isReadyToPay(isReadyToPayRequest, environment)   // Promise<boolean>
WeeviGooglePay.loadPaymentData(paymentDataRequest, environment) // Promise<PaymentData>
```

`loadPaymentData` rejects with `{ statusCode: "CANCELED" }` when the customer closes the sheet and
`{ statusCode: "ERROR", message }` otherwise, like `pay.js`.

The plugin adds `com.google.android.gms.wallet.api.enabled` to the manifest, as the Google Pay API requires.
