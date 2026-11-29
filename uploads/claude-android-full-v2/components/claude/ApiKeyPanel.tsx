import { Ionicons } from "@expo/vector-icons";
import { useEffect, useRef, useState } from "react";
import { ActivityIndicator, Pressable, ScrollView, StyleSheet, Text, TextInput, View } from "react-native";
import { C } from "@/components/claude/primitives";
import { removeKey, saveKey, setActiveProvider, setProviderModel, useKeyState } from "@/lib/key-store";
import { PROVIDERS, detectProvider, verifyKey, type Detection, type ProviderId } from "@/lib/providers";

export function ApiKeyPanel({ onToast }: { onToast: (message: string) => void }) {
  const { active, keys } = useKeyState();
  const [input, setInput] = useState("");
  const [show, setShow] = useState(false);
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState<Detection | null>(null);
  const [error, setError] = useState("");
  const [openModels, setOpenModels] = useState<{ id: ProviderId; models: string[] } | null>(null);
  const runId = useRef(0);

  // Deteksi otomatis begitu key selesai diketik/ditempel.
  useEffect(() => {
    const key = input.trim();
    setResult(null);
    setError("");
    if (key.length < 20) return;
    const id = ++runId.current;
    const timer = setTimeout(async () => {
      setBusy(true);
      const detection = await detectProvider(key);
      if (id !== runId.current) return;
      setBusy(false);
      if (!detection.providerId) { setError(detection.message ?? "Penyedia tidak dikenali"); return; }
      setResult(detection);
      if (detection.verified) {
        saveKey({ providerId: detection.providerId, key, model: detection.model });
        setInput("");
        setResult(null);
        onToast(`${PROVIDERS[detection.providerId].name} terdeteksi dan aktif`);
      }
    }, 700);
    return () => clearTimeout(timer);
  }, [input, onToast]);

  const saveUnverified = () => {
    if (!result?.providerId) return;
    saveKey({ providerId: result.providerId, key: input.trim(), model: result.model });
    setInput("");
    setResult(null);
    onToast("Key disimpan tanpa verifikasi");
  };

  const chooseModel = async (id: ProviderId) => {
    if (openModels?.id === id) { setOpenModels(null); return; }
    const entry = keys[id];
    if (!entry) return;
    const r = await verifyKey(id, entry.key);
    if (r.ok && r.models.length) setOpenModels({ id, models: r.models });
    else onToast(r.message ?? "Tidak bisa memuat daftar model");
  };

  const saved = Object.values(keys);

  return (
    <ScrollView contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
      <Text style={styles.title}>Kunci API</Text>
      <Text style={styles.intro}>Tempel key dari penyedia AI mana pun. Aplikasi mengenali penyedianya otomatis, memeriksa key ke server, lalu memakainya untuk chat.</Text>
      <View style={styles.inputBox}>
        <TextInput
          value={input}
          onChangeText={setInput}
          placeholder="Tempel key API di sini"
          placeholderTextColor={C.muted}
          secureTextEntry={!show}
          autoCapitalize="none"
          autoCorrect={false}
          style={styles.input}
        />
        <Pressable onPress={() => setShow((v) => !v)} hitSlop={8}>
          <Ionicons name={show ? "eye-off-outline" : "eye-outline"} size={20} color={C.secondary} />
        </Pressable>
      </View>
      {busy ? <View style={styles.status}><ActivityIndicator size="small" color={C.terracotta} /><Text style={styles.statusText}>Mendeteksi penyedia…</Text></View> : null}
      {error ? <View style={styles.status}><Ionicons name="alert-circle-outline" size={18} color="#B3261E" /><Text style={[styles.statusText, { color: "#B3261E" }]}>{error}</Text></View> : null}
      {result && !result.verified && result.providerId ? (
        <View style={styles.card}>
          <Text style={styles.rowTitle}>Kemungkinan {PROVIDERS[result.providerId].name}</Text>
          <Text style={styles.rowDetail}>{result.message ?? "Belum bisa diverifikasi."} Simpan tetap?</Text>
          <Pressable onPress={saveUnverified} style={styles.button}><Text style={styles.buttonText}>Simpan tanpa verifikasi</Text></Pressable>
        </View>
      ) : null}

      <Text style={styles.eyebrow}>KEY TERSIMPAN</Text>
      {saved.length === 0 ? <Text style={styles.rowDetail}>Belum ada key. Chat akan aktif setelah key pertama ditambahkan.</Text> : null}
      {saved.map((entry) => {
        const provider = PROVIDERS[entry.providerId];
        const isActive = active === entry.providerId;
        return (
          <View key={entry.providerId} style={styles.card}>
            <Pressable onPress={() => setActiveProvider(entry.providerId)} style={styles.cardTop}>
              <Ionicons name={isActive ? "radio-button-on" : "radio-button-off"} size={20} color={isActive ? C.terracotta : C.muted} />
              <View style={{ flex: 1 }}>
                <Text style={styles.rowTitle}>{provider.name}</Text>
                <Text style={styles.rowDetail}>{`••••${entry.key.slice(-4)} · ${entry.model}`}</Text>
              </View>
              <Pressable onPress={() => removeKey(entry.providerId)} hitSlop={8}><Ionicons name="trash-outline" size={19} color={C.secondary} /></Pressable>
            </Pressable>
            <Pressable onPress={() => chooseModel(entry.providerId)} style={styles.modelLink}>
              <Text style={styles.link}>Ganti model</Text>
            </Pressable>
            {openModels?.id === entry.providerId ? (
              <View style={styles.modelList}>
                {openModels.models.slice(0, 60).map((m) => (
                  <Pressable key={m} onPress={() => { setProviderModel(entry.providerId, m); setOpenModels(null); }} style={styles.modelRow}>
                    <Text style={[styles.rowDetail, m === entry.model && { color: C.terracotta, fontWeight: "600" }]} numberOfLines={1}>{m}</Text>
                  </Pressable>
                ))}
              </View>
            ) : null}
          </View>
        );
      })}
      <Text style={styles.rowDetail}>Key disimpan terenkripsi di perangkat dan hanya dikirim ke penyedia yang bersangkutan.</Text>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  content: { padding: 17, paddingBottom: 35, gap: 10 },
  title: { color: C.ink, fontSize: 22, fontWeight: "600" },
  intro: { color: C.secondary, fontSize: 13, lineHeight: 19 },
  inputBox: { flexDirection: "row", alignItems: "center", gap: 10, backgroundColor: C.white, borderWidth: 1, borderColor: C.line, borderRadius: 14, paddingHorizontal: 14, minHeight: 50 },
  input: { flex: 1, color: C.ink, fontSize: 14, paddingVertical: 12 },
  status: { flexDirection: "row", alignItems: "center", gap: 8 },
  statusText: { color: C.secondary, fontSize: 13, flex: 1 },
  eyebrow: { color: C.muted, fontSize: 11, fontWeight: "600", letterSpacing: 0.8, marginTop: 8 },
  card: { backgroundColor: C.white, borderWidth: 1, borderColor: C.line, borderRadius: 14, padding: 12, gap: 8 },
  cardTop: { flexDirection: "row", alignItems: "center", gap: 10 },
  rowTitle: { color: C.ink, fontSize: 14, fontWeight: "600" },
  rowDetail: { color: C.secondary, fontSize: 12, lineHeight: 17 },
  button: { backgroundColor: C.ink, borderRadius: 12, paddingVertical: 10, alignItems: "center" },
  buttonText: { color: C.white, fontSize: 13, fontWeight: "600" },
  modelLink: { alignSelf: "flex-start" },
  link: { color: C.terracotta, fontSize: 12, fontWeight: "600" },
  modelList: { borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: C.line, maxHeight: 220 },
  modelRow: { paddingVertical: 8 },
});
