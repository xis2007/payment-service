
import { CryptoHelper } from './crypto-helper.js';

const API_URL = '/api/payments/authorization';

// Mock card data
const cardData = {

    SUCCESS: {
        cardNumber: "4111111111111111",
        expiryDate: "12/29",
        cvv: "123",
        cardholderName: "CARDHOLDER VICKY"
    },

    INSUFFICIENT_FUNDS: {
        cardNumber: "4000000000000051",
        expiryDate: "12/29",
        cvv: "123",
        cardholderName: "CARDHOLDER INSUFFICIENT"
    }

};

// Mock transaction data
const transactionData = {
    currency: "USD",
    terminalId: "TERM000001",
    merchantId: "MER000001"
};


// DOM elements
const loadingOverlay = document.getElementById('loadingOverlay');
const resultArea = document.getElementById('authResult');
const amountInput = document.getElementById('amount');

const paymentButtons = [
    document.getElementById('paySuccessBtn'),
    document.getElementById('payInsufficientBtn'),
    document.getElementById('payDuplicateBtn')
];

let backendPublicKey = "";

// Clear previous results
function clearResultArea() {
    resultArea.textContent = '';
}


// Append result instead of replacing previous responses
function appendPaymentResult(message) {

    if (resultArea.textContent.trim() !== '') {
        resultArea.textContent += '\n\n----------------------------------------\n\n';
    }

    resultArea.textContent += message;

    // Automatically scroll to the latest response
    resultArea.scrollTop = resultArea.scrollHeight;
}


// Build payment request
function buildPaymentRequest(card, amount, idempotencyKey) {

    return {
        cardNumber: card.cardNumber,
        expiryDate: card.expiryDate,
        cvv: card.cvv,
        cardholderName: card.cardholderName,

        amount: amount,
        currency: transactionData.currency,
        terminalId: transactionData.terminalId,
        merchantId: transactionData.merchantId,

        idempotencyKey: idempotencyKey
    };

}


// Send one authorization request
async function sendAuthorizationRequest(encryptedPayload, requestNumber) {

    appendPaymentResult(
        `=== REQUEST ${requestNumber} ===\nSending authorization request...`
    );

    const response = await fetch(API_URL, {
        method: 'POST',
        headers: {
            'Content-Type': 'text/plain'
        },
        body: encryptedPayload
    });

    const responseText = await response.text();

    let responseData;

    try {
        responseData = JSON.parse(responseText);
    } catch {
        throw new Error(
            `Invalid backend response (HTTP ${response.status}): ${responseText}`
        );
    }

    if (!response.ok && !responseData.responseCode) {
        throw new Error(
            `HTTP error ${response.status}: ${responseText}`
        );
    }

    // PaymentResponse
    if (responseData.transactionId) {

        appendPaymentResult(
            formatPaymentResult(responseData, 'PAYMENT', requestNumber)
        );

    }

    // ErrorResponse
    else if (responseData.requestId) {

        appendPaymentResult(
            formatPaymentResult(responseData, 'ERROR', requestNumber)
        );

    }

    else {

        throw new Error('Unknown backend response format');

    }

}


// Format successful or declined response
function formatPaymentResult(response, responseType, requestNumber) {

    if (responseType === 'PAYMENT') {

        return `
=== AUTHORIZATION SUCCESS (REQUEST ${requestNumber}) ===
Transaction ID : ${response.transactionId ?? 'N/A'}
Status         : ${response.status ?? 'UNKNOWN'}
Response Code  : ${response.responseCode ?? 'N/A'}
Auth Code      : ${response.authCode ?? 'N/A'}
Message        : ${response.message ?? 'No message'}
Amount         : ${response.amount ?? 'N/A'} ${response.currency ?? ''}
Card           : ${response.maskedCardNumber ?? 'N/A'}
Timestamp      : ${response.timestamp ?? 'N/A'}
`.trim();

    }

    return `
=== AUTHORIZATION DECLINED (REQUEST ${requestNumber}) ===
Request ID     : ${response.requestId ?? 'N/A'}
Response Code  : ${response.responseCode ?? 'N/A'}
Message        : ${response.message ?? 'No message'}
Timestamp      : ${response.timestamp ?? 'N/A'}
`.trim();

}


// Main payment processing function
async function processPayment(scenario) {
    try {
        const response = await fetch("/api/v1/crypto/public-key");
        if (!response.ok) {
            throw new Error("Failed to fetch public key");
        }
        backendPublicKey = await response.text();
    } catch (error) {
        console.error("Error loading public key:", error);
    }

    // Clear results for every new button click
    clearResultArea();

    try {

        // Disable all buttons during processing
        paymentButtons.forEach(button => {
            button.disabled = true;
        });

        loadingOverlay.style.display = 'flex';

        const amount = Number(amountInput.value);

        if (!Number.isFinite(amount) || amount <= 0) {
            throw new Error('Please enter a valid payment amount');
        }

        // Determine card
        const card = scenario === 'DUPLICATE'
            ? cardData.SUCCESS
            : cardData[scenario];

        if (!card) {
            throw new Error('Invalid payment scenario');
        }

        // Generate idempotency key
        const idempotencyKey = crypto.randomUUID();

        // Construct payment request
        const paymentRequest = buildPaymentRequest(
            card,
            amount,
            idempotencyKey
        );

        // Convert payload to JSON
        const plainJson = JSON.stringify(paymentRequest);

        // Encrypt payload ONCE
        const encryptedPayload = await CryptoHelper.encryptPayload(
            plainJson,
            backendPublicKey
        );

        if (scenario === 'DUPLICATE') {

            // Send the exact same encrypted payload twice
            await sendAuthorizationRequest(encryptedPayload, 1);

            await sendAuthorizationRequest(encryptedPayload, 2);

        } else {

            await sendAuthorizationRequest(encryptedPayload, 1);

        }

    } catch (error) {

        console.error('Payment error:', error);

        appendPaymentResult(
            `=== PAYMENT ERROR ===\n${error.message}`
        );

    } finally {

        loadingOverlay.style.display = 'none';

        paymentButtons.forEach(button => {
            button.disabled = false;
        });

    }

}


// Connect payment buttons

document.getElementById('paySuccessBtn')
    ?.addEventListener('click', () => {
        processPayment('SUCCESS');
    });

document.getElementById('payInsufficientBtn')
    ?.addEventListener('click', () => {
        processPayment('INSUFFICIENT_FUNDS');
    });

document.getElementById('payDuplicateBtn')
    ?.addEventListener('click', () => {
        processPayment('DUPLICATE');
    });
