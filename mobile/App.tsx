import { StatusBar } from 'expo-status-bar';
import { StyleSheet, Text, View, Button } from 'react-native';
import { useState } from 'react';
import { getHealth } from './src/api/health';

export default function App() {
  const [message, setMessage] = useState("Not checked yet");
  const [isChecking, setIsChecking] = useState(false);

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

  return (
    <View style={styles.container}>
      <Text>Savely demo</Text>
      <Text>{message}</Text>
      <Button
        title="Check backend"
        onPress={handleCheckHealth}
        disabled={isChecking}
      />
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
});
