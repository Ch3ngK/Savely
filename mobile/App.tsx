import { StatusBar } from 'expo-status-bar';
import { StyleSheet, Text, View, Button, TextInput } from 'react-native';
import { useState } from 'react';
import { getHealth } from './src/api/health';
import { createPaymentIntent } from './src/api/paymentIntents';

export default function App() {
  const [message, setMessage] = useState("Not checked yet");
  const [isChecking, setIsChecking] = useState(false);
  const [amountText, setAmountText] = useState("");
  const [isCreating, setIsCreating] = useState(false);
  const [paymentMessage, setPaymentMessage] = useState("");


  async function handleCheckHealth() {
    setIsChecking(true);
    setMessage("Checking...");

    try {
      const health = await getHealth();
      setMessage(`${health.service}: ${health.status}`);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to reach backend");
    } finally {
      setIsChecking(false);
    }
  }

  async function handleCreateIntent() {
    const amount = Number(amountText);
    if (
      amountText.trim() == "" ||
      !Number.isFinite(amount) || 
      amount <= 0
    ) {
      setPaymentMessage("Enter an amount greater than zero");
      return;
    }

    setIsCreating(true);
    setPaymentMessage("Creating intent...");
    try {
      const intent = await createPaymentIntent({
        amount,
        currency: "SGD",
      })
      setPaymentMessage(`Intent ${intent.id}: ${intent.status}`);
    } catch (error) {
      setPaymentMessage(
        error instanceof Error ? error.message : "Create payment intent failed"
      );
    } finally {
      setIsCreating(false);
    }
  }

  return (
    <View style={styles.container}>
      <Text>Savely demo</Text>
      <Text>{message}</Text>
      <Button
        title="Check backend"
        onPress={handleCheckHealth}
        disabled={isChecking}
      />
      <Text>Amount in SGD</Text>
      <TextInput
        value={amountText}
        onChangeText={setAmountText}
        keyboardType="decimal-pad"
        placeholder="20.00"
        editable={!isCreating}
        style={styles.input}
      />
      <Button
        title="Create mock PaymentIntent"
        onPress={handleCreateIntent}
        disabled={isCreating}
      />
      <Text>{paymentMessage}</Text>
      <StatusBar style="auto" />
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#fff',
    alignItems: 'center',
    justifyContent: 'center',
  },
  input: {
  width: 240,
  borderWidth: 1,
  padding: 12,
  marginVertical: 12,
  },
});
