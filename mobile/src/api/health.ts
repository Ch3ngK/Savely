export type HealthResponse = {
    status: string;
    service: string; 
};

export async function getHealth(): Promise<HealthResponse> {
    const apiUrl = process.env.EXPO_PUBLIC_API_URL;
    if (!apiUrl) {
        throw new Error("API URL is not configured.");
    }

    const response = await fetch(`${apiUrl}/api/health`);

    if (!response.ok) {
        throw new Error(`Health check failed: HTTP ${response.status}`);
    }

    return await response.json();
}