export type CreatePaymentIntentRequest = {
    amount: number;
    currency: "SGD";
};

export type PaymentIntent = {
    id: string; 
    amount: number;
    currency: "SGD";
    status: "CREATED";
    createdAt: string;
};

export async function createPaymentIntent(
    request: CreatePaymentIntentRequest
): Promise<PaymentIntent> {
    const apiUrl = process.env.EXPO_PUBLIC_API_URL;

    if (!apiUrl) {
        throw new Error("API URL is not configured.");
    }

    const response = await fetch(`${apiUrl}/api/payment-intents`, {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
        },
        body: JSON.stringify(request),
    }); 

    if (!response.ok) {
        throw new Error(`Failed to create payment intent: HTTP ${response.status}`);
    }

    return await response.json()
}