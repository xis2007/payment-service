import {CryptoHelper} from './crypto-helper.js';

const API_URL = '/api/payments/authorization';

// Mock card data
const cardData = {
    VCARD: {
        cardNumber: "4111222233334444",
        expiryDate: "2029-12-31",
        cvv: "123",
        cardholderName: "CARDHOLDER VICKY"
    },

    MCARD: {
        cardNumber: "5555666677778888",
        expiryDate: "2025-12-31",
        cvv: "123",
        cardholderName: "CARDHOLDER MORRIS"
    }
};

// Mock transaction data
const transactionData = {
    currency: "USD",
    terminalId: "TERM000001",
    merchantId: "MERCHANT0001"
};

const backendPublicKey = `-----BEGIN PUBLIC KEY-----
MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAwM/57PVz0MQ7TgHbXip6
Tji0+Xes3m7V7GfXVj2F8X581L5ykEbGFvfGAgwoFdTjBQiVZ8rbb5gtZOUEiza7
GeyYWj+NDXemihyOk1b4cSXbnq/0wq8XDq7WLBCDoYmq7cLuSgPZNyw8jY1lxxj2
ee0z/uurerB7Z6T8+bG/isV9QdqiAUeXFhEL7x6I1SBy/lQA2FW+higoDhFzm+Uw
W+nnDNd3rh0S5IICcOtsCKjHHByTCwTBzrEeKJrva7aTbcCInisk4bankkPQpdvc
gKw7N3dFAFAKhxWIUPCagb/Ez0iNNIc8nfRR81GDlpGO1fuSVQa6Nk6qsfSah49J
LQIDAQAB
-----END PUBLIC KEY-----`;


async function processPayment(cardType) {

    const button = document.getElementById('pay' + cardType + 'Btn');
    const resultArea = document.getElementById('authResult');
    const amountInput = document.getElementById('amount');

    try {

        // Show loading UI and disable button while processing
        if (loadingOverlay) loadingOverlay.style.display = 'flex';
        if (button) button.disabled = true;

        resultArea.textContent = 'Processing payment...';

        // Get selected mock card
        const card = cardData[cardType];

        if (!card) {
            throw new Error('Invalid card type');
        }

        // Read and validate amount
        const amount = Number(amountInput.value);

        if (!Number.isFinite(amount) || amount <= 0) {
            throw new Error('Please enter a valid payment amount');
        }

        // Generate a new idempotency key for this payment attempt
        const idempotencyKey = crypto.randomUUID();

        // Construct payload matching Java PaymentRequest
        const paymentRequest = {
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

        // Convert payload to JSON
        const plainJson = JSON.stringify(paymentRequest);

        // Encrypt using backend RSA public key (JWE)
        const encryptedPayload = await CryptoHelper.encryptPayload(
            plainJson,
            backendPublicKey
        );

        // Send encrypted request to backend
        const response = await fetch(API_URL, {
            method: 'POST',
            headers: {
                'Content-Type': 'text/plain'
            },
            body: encryptedPayload
        });

        // Always parse the response body first
        const responseText = await response.text();

        let responseData;

        try {
            responseData = JSON.parse(responseText);
        } catch {
            throw new Error(
                `Invalid backend response (HTTP ${response.status})`
            );
        }

        // Handle unexpected HTTP errors
        if (!response.ok && !responseData.responseCode) {
            throw new Error(
                `HTTP error ${response.status}: ${responseText}`
            );
        }

        // Distinguish between PaymentResponse and ErrorResponse
        if (responseData.transactionId) {

            // PaymentResponse
            displayPaymentResult(responseData, 'PAYMENT');

        } else if (responseData.requestId) {

            // ErrorResponse
            displayPaymentResult(responseData, 'ERROR');

        } else {

            // Unexpected response structure
            throw new Error('Unknown backend response format');
        }

    } catch (error) {

        console.error('Payment error:', error);

        resultArea.textContent = `Payment failed: ${error.message}`;

    } finally {
        if (button) button.disabled = false;
        if (loadingOverlay) loadingOverlay.style.display = 'none';
    }
}


function displayPaymentResult(response, responseType) {
    const resultArea = document.getElementById('authResult');

    if (responseType === 'PAYMENT') {
        resultArea.textContent = `
            === AUTHORIZATION SUCCESS ===
            Transaction ID: ${response.transactionId ?? 'N/A'}
            Status: ${response.status ?? 'UNKNOWN'}
            Response Code: ${response.responseCode ?? 'N/A'}
            Auth Code: ${response.authCode ?? 'N/A'}
            Message: ${response.message ?? 'No message'}
            Amount: ${response.amount ?? 'N/A'} ${response.currency ?? ''}
            Card: ${response.maskedCardNumber ?? 'N/A'}
            Timestamp: ${response.timestamp ?? 'N/A'}`
            .trim();

    } else {

        resultArea.textContent =
            `=== AUTHORIZATION DECLINED ===
            Request ID: ${response.requestId ?? 'N/A'}
            Response Code: ${response.responseCode ?? 'N/A'}
            Message: ${response.message ?? 'No message'}
            Timestamp: ${response.timestamp ?? 'N/A'}`
            .trim();
    }
}


// Connect payment buttons
document.getElementById('payVCardBtn')
    ?.addEventListener('click', () => processPayment('VCARD'));

document.getElementById('payMCardBtn')
    ?.addEventListener('click', () => processPayment('MCARD'));
