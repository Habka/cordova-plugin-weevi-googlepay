var exec = require('cordova/exec');

// request: a Google Pay IsReadyToPayRequest / PaymentDataRequest object (the same JSON pay.js takes).
// environment: "TEST" or "PRODUCTION".
module.exports = {
    // Resolves true / false.
    isReadyToPay: function (request, environment) {
        return new Promise(function (resolve, reject) {
            exec(function (ready) { resolve(ready === true || ready === "true"); }, reject,
                "WeeviGooglePay", "isReadyToPay", [JSON.stringify(request), environment || "TEST"]);
        });
    },
    // Resolves the PaymentData object. Rejects with { statusCode: "CANCELED" } when the customer closes
    // the sheet, { statusCode: "ERROR", message } otherwise - same statusCode values as pay.js.
    loadPaymentData: function (request, environment) {
        return new Promise(function (resolve, reject) {
            exec(function (paymentData) {
                try {
                    resolve(typeof paymentData === "string" ? JSON.parse(paymentData) : paymentData);
                } catch (e) {
                    reject({ statusCode: "ERROR", message: "Invalid PaymentData: " + e.message });
                }
            }, function (error) {
                reject(typeof error === "object" && error != null ? error : { statusCode: "ERROR", message: String(error) });
            }, "WeeviGooglePay", "loadPaymentData", [JSON.stringify(request), environment || "TEST"]);
        });
    }
};
